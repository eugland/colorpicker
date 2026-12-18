package com.primortex.color.features.palette

import android.util.Log
import androidx.lifecycle.ViewModel
import com.primortex.color.app.Palette
import com.primortex.color.app.PickedColor
import com.primortex.color.service.ColorDetailsService
import com.primortex.color.service.ColorService
import com.primortex.color.service.PaletteSelectionStore
import com.primortex.color.service.PaletteService
import com.primortex.color.service.RecentPicksService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

private const val TAG = "PaletteFlow"

object ColorQueryResolver {

    fun search(
        query: String,
        limit: Int = 10,
        nearestName: (Int) -> String,
        searchByName: (String, Int) -> List<PickedColor>
    ): List<PickedColor> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()

        val argb = parseCode(q) ?: return searchByName(q, limit)
        val nearest = nearestName(argb)
        Log.d("ColorSearch", "HEX pressed, top=${nearest} #${argb.toString(16)}")
        val code = PickedColor(argb = argb, name = nearest)

        // A word of the letters a to f, such as "decade", is also a name: names first.
        if (!q.startsWith("#") && q.none { it.isDigit() } && limit > 1) {
            return searchByName(q, limit - 1).take(limit - 1) + code
        }
        return listOf(code)
    }

    /**
     * The opaque color of a code of 3, 6 or 8 hex digits, with or without "#", else null.
     * 3 digits are doubled as in CSS (#abc is #aabbcc); 8 digits are #AARRGGBB, and the alpha
     * is dropped.
     */
    private fun parseCode(input: String): Int? {
        val s = input.removePrefix("#")
        if (s.length !in setOf(3, 6, 8) || !s.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
            return null
        }
        val digits = if (s.length == 3) s.map { "$it$it" }.joinToString("") else s
        val rgb = digits.toLong(16).toInt() and 0x00FFFFFF
        return (0xFF shl 24) or rgb
    }
}

@HiltViewModel
class PaletteViewModel @Inject constructor(
    private val colorService: ColorService,
    private val paletteService: PaletteService,
    private val recentPicksService: RecentPicksService,
    val colorDetailsService: ColorDetailsService,
    private val paletteSelectionStore: PaletteSelectionStore
) : ViewModel() {
    val recents: StateFlow<List<PickedColor>> = recentPicksService.history
    val savedColors: StateFlow<List<PickedColor>> = recentPicksService.saved
    val savedPalettes: StateFlow<List<Palette>> = paletteService.palettes

    fun selectPalette(palette: Palette) {
        Log.d(TAG, "selectPalette source=palette_tab id=${palette.id} name=${palette.name}")
        paletteSelectionStore.select(palette)
    }

    suspend fun searchSuggestions(query: String, limit: Int = 10): List<PickedColor> {
        return withContext(Dispatchers.Default) {
            ColorQueryResolver.search(
                query = query,
                limit = limit,
                nearestName = colorService::localNameFromArgb,
                searchByName = colorService::search
            )
        }
    }

    fun addSearchPick(pick: PickedColor) {
        recentPicksService.addPick(pick, source = "palette_search")
    }

    fun detailsFor(argb: Int) = colorDetailsService.details(argb, similarLimit = 10)

    fun clearPalettes() {
        paletteService.clear()
    }
}
