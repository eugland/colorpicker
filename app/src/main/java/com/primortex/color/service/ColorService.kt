package com.primortex.color.service

import android.util.LruCache
import com.primortex.color.app.PickedColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
data class ColorSeed(
    val name: String = "",
    val hex: String = ""
)

class ColorService(
    colors: List<ColorSeed> = emptyList(),
    english: List<ColorSeed> = emptyList()
) {
    @Volatile
    private var snapshot: ColorSnapshot = buildSnapshot(colors)

    // The English catalog. A search finds English names in every language.
    @Volatile
    private var english: ColorSnapshot = buildSnapshot(english)
    private val nearestCache = LruCache<Int, ColorRecord>(512)
    private val englishNearestCache = LruCache<Int, ColorRecord>(512)

    private val _catalogVersion = MutableStateFlow(0)

    /** Changes each time the catalog is replaced, for example after a language change. */
    val catalogVersion: StateFlow<Int> = _catalogVersion

    fun setColors(colors: List<ColorSeed>, english: List<ColorSeed> = emptyList()) {
        snapshot = buildSnapshot(colors)
        this.english = buildSnapshot(english)
        nearestCache.evictAll()
        englishNearestCache.evictAll()
        _catalogVersion.update { it + 1 }
    }

    fun nameFromArgb(argb: Int): String = nearestRecord(argb, snapshot, nearestCache).name

    fun localNameFromArgb(argb: Int): String = nameFromArgb(argb)

    fun englishNameFromArgb(argb: Int): String = nearestRecord(argb, english, englishNearestCache).name

    /**
     * The color with its name in the current language. A saved color keeps only its value;
     * the stored name is used only while the catalog is not loaded.
     */
    fun localized(pick: PickedColor): PickedColor =
        pick.copy(name = localNameFromArgb(pick.argb).ifBlank { pick.name })

    /** How close the catalog name is to the color, from 0 to 100. 100 is an exact match. */
    fun matchPercentFromArgb(argb: Int): Int {
        val normalized = normalizeArgb(argb)
        val difference = deltaE2000(argbToLab(normalized), nearestRecord(normalized, snapshot, nearestCache).lab)
        return (100f - difference).roundToInt().coerceIn(0, 100)
    }

    fun hexFromName(name: String): String? = snapshot.lookup[normalizeName(name)]?.hex

    fun search(query: String, limit: Int = 10): List<PickedColor> {
        val normalized = normalizeName(query)
        if (normalized.isBlank()) return emptyList()

        // Names in the current language first, then English names.
        val entries = snapshot.entries + english.entries
        val startsWith = entries.filter { it.normalizedName.startsWith(normalized) }
        val contains = entries.filter {
            !it.normalizedName.startsWith(normalized) && it.normalizedName.contains(normalized)
        }

        return (startsWith + contains)
            .distinctBy { it.argb }
            .take(limit)
            .map { PickedColor(it.argb, it.name) }
    }

    fun allColors(): List<PickedColor> = snapshot.entries.map { PickedColor(it.argb, it.name) }

    private fun nearestRecord(
        argb: Int,
        snapshot: ColorSnapshot,
        nearestCache: LruCache<Int, ColorRecord>
    ): ColorRecord {
        val normalized = normalizeArgb(argb)
        nearestCache[normalized]?.let { return it }
        val targetLab = argbToLab(normalized)
        val result = snapshot.entries.minByOrNull { deltaE2000(targetLab, it.lab) } ?: ColorRecord(
            name = "",
            normalizedName = "",
            hex = "#000000",
            argb = normalized,
            lab = targetLab
        )
        nearestCache.put(normalized, result)
        return result
    }

    private fun buildSnapshot(colors: List<ColorSeed>): ColorSnapshot {
        val seen = mutableSetOf<String>()
        val records = buildList {
            colors.forEach { seed ->
                val normalizedName = normalizeName(seed.name)
                val argb = runCatching { hexToArgb(seed.hex) }.getOrNull() ?: return@forEach
                if (normalizedName.isBlank()) return@forEach
                val normalizedArgb = normalizeArgb(argb)
                val key = "$normalizedName|$normalizedArgb"
                if (!seen.add(key)) return@forEach
                add(
                    ColorRecord(
                        name = seed.name.trim().ifBlank { normalizedName },
                        normalizedName = normalizedName,
                        hex = argbToHex(normalizedArgb),
                        argb = normalizedArgb,
                        lab = argbToLab(normalizedArgb)
                    )
                )
            }
        }

        return ColorSnapshot(
            entries = records,
            lookup = records.associateBy { it.normalizedName }
        )
    }
}

private data class ColorSnapshot(
    val entries: List<ColorRecord>,
    val lookup: Map<String, ColorRecord>
)

private data class ColorRecord(
    val name: String,
    val normalizedName: String,
    val hex: String,
    val argb: Int,
    val lab: Lab
)

