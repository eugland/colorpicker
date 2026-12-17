package com.primortex.color.features.colordetails

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.primortex.color.R
import com.primortex.color.app.PickedColor
import com.primortex.color.i18n.stringResource
import com.primortex.color.service.ColorDetails
import com.primortex.color.service.argbToHex
import com.primortex.color.ui.theme.readableInkOn
import com.primortex.color.ui.theme.swatchMat
import java.util.Locale
import com.primortex.color.ui.util.ltr

/** WCAG AA contrast ratio for normal-size text. */
private const val READABLE_CONTRAST = 4.5

@Composable
internal fun ColorDetailsContent(
    uiState: ColorDetailsUiState,
    onAction: (ColorDetailsUiAction) -> Unit
) {
    ColorDetailsSummary(uiState, onAction)
    ColorDetailsRelated(uiState, onAction)
}

/** The color and its values: the hero card, HEX/RGB/HSV/HSL and contrast. */
@Composable
internal fun ColorDetailsSummary(
    uiState: ColorDetailsUiState,
    onAction: (ColorDetailsUiAction) -> Unit
) {
    val d = uiState.details
    val copy: (String) -> Unit = { onAction(ColorDetailsUiAction.CopyValueClicked(it)) }

    ColorHeroCard(
        argb = d.argb,
        displayName = uiState.displayName,
        matchPercent = d.matchPercent,
        hex = d.hex,
        isSaved = uiState.isSaved,
        onAction = onAction
    )
    Spacer(Modifier.height(14.dp))
    SectionCard {
        metricsFor(d).forEachIndexed { i, (label, value) ->
            if (i > 0) {
                HorizontalDivider(
                    Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
            CopyRow(label = label, value = value, onClick = { copy(value) })
        }
    }
    Spacer(Modifier.height(14.dp))
    ContrastCard(details = d)
}

/** Colors that go with it: harmonies, tints, shades, tones and similar colors. */
@Composable
internal fun ColorDetailsRelated(
    uiState: ColorDetailsUiState,
    onAction: (ColorDetailsUiAction) -> Unit
) {
    val d = uiState.details
    val copy: (String) -> Unit = { onAction(ColorDetailsUiAction.CopyValueClicked(it)) }

    SectionTitle(stringResource(R.string.harmonies))
    SectionCard {
        SwatchStrip(stringResource(R.string.harmony_complement), d.complements, copy)
        SwatchStrip(stringResource(R.string.harmony_triad), d.triads, copy)
        SwatchStrip(stringResource(R.string.harmony_analogous), d.analogous, copy)
    }

    SectionTitle(stringResource(R.string.color_shades_tints_tones_title, uiState.displayName))
    SectionCard {
        SwatchStrip(stringResource(R.string.tints_label), d.tints, copy)
        SwatchStrip(stringResource(R.string.shades_label), d.shades, copy)
        SwatchStrip(stringResource(R.string.tones_label), d.tones, copy)
    }

    SectionTitle(stringResource(R.string.similar_colors))
    SectionCard {
        SimilarColorsSection(similarColors = d.similarColors, onCopy = copy)
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun metricsFor(d: ColorDetails): List<Pair<String, String>> = listOf(
    "HEX" to d.hex,
    stringResource(R.string.rgb_label) to "${d.rgb.r}, ${d.rgb.g}, ${d.rgb.b}",
    stringResource(R.string.hsv_label) to "${d.hsv.h.toInt()}°, ${(d.hsv.s * 100).toInt()}%, ${(d.hsv.v * 100).toInt()}%",
    stringResource(R.string.hsl_label) to "${d.hsl.h.toInt()}°, ${(d.hsl.s * 100).toInt()}%, ${(d.hsl.l * 100).toInt()}%"
)

/** The color itself, large, with its name on it. Tap copies HEX; the heart keeps it. */
@Composable
private fun ColorHeroCard(
    argb: Int,
    displayName: String,
    matchPercent: Int,
    hex: String,
    isSaved: Boolean,
    onAction: (ColorDetailsUiAction) -> Unit
) {
    val baseColor = Color(argb)
    val ink = readableInkOn(baseColor)
    val shape = MaterialTheme.shapes.extraLarge
    val haptics = LocalHapticFeedback.current

    val baseHsl = remember(argb) { FloatArray(3).apply { ColorUtils.colorToHSL(argb, this) } }
    val transition = rememberInfiniteTransition(label = "breathingTint")
    val shift by transition.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lightnessShift"
    )
    fun shifted(delta: Float) = Color(
        ColorUtils.HSLToColor(
            floatArrayOf(baseHsl[0], baseHsl[1], (baseHsl[2] + delta).coerceIn(0f, 1f))
        )
    )

    val heartScale = remember { Animatable(1f) }
    LaunchedEffect(isSaved) {
        if (isSaved) {
            heartScale.snapTo(0.6f)
            heartScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(Brush.linearGradient(listOf(shifted(shift), baseColor, shifted(-shift))))
            .border(4.dp, MaterialTheme.colorScheme.swatchMat, shape)
            .clickable(onClickLabel = stringResource(R.string.copy_hex)) {
                onAction(ColorDetailsUiAction.CopyHexClicked)
            }
    ) {
        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onAction(ColorDetailsUiAction.ToggleSavedClicked)
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .graphicsLayer {
                    scaleX = heartScale.value
                    scaleY = heartScale.value
                }
        ) {
            Icon(
                imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(if (isSaved) R.string.saved else R.string.save),
                tint = ink,
                modifier = Modifier.size(28.dp)
            )
        }

        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(22.dp)
        ) {
            Text(
                displayName,
                style = MaterialTheme.typography.headlineMedium,
                color = ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    ltr(hex),
                    style = MaterialTheme.typography.titleMedium,
                    color = ink.copy(alpha = 0.85f)
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = ink.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(R.string.color_match_percent, matchPercent),
                style = MaterialTheme.typography.labelLarge,
                color = ink.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

/** One value per row; the whole row is the copy target. */
@Composable
private fun CopyRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.copy), onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp)
        )
        Text(ltr(value), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(
            Icons.Outlined.ContentCopy,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Shows white and black text on the color, each with its contrast ratio and a pass or fail mark. */
@Composable
private fun ContrastCard(details: ColorDetails) {
    val textColor = stringResource(
        if (details.recommendedOnColor == AndroidColor.WHITE) R.string.white_label else R.string.black_label
    )
    SectionCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.text_recommendation, textColor),
                style = MaterialTheme.typography.titleMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ContrastSample(details.argb, AndroidColor.WHITE, Modifier.weight(1f))
                ContrastSample(details.argb, AndroidColor.BLACK, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoTag(stringResource(R.string.luma_label, (details.luminance * 100).toInt()))
                InfoTag(stringResource(if (details.isDark) R.string.dark_label else R.string.light_label))
            }
        }
    }
}

@Composable
private fun ContrastSample(backgroundArgb: Int, textArgb: Int, modifier: Modifier = Modifier) {
    // calculateContrast rejects a translucent background, so force it opaque.
    val opaqueBackground = backgroundArgb or 0xFF000000.toInt()
    val ratio = remember(opaqueBackground, textArgb) {
        ColorUtils.calculateContrast(textArgb, opaqueBackground)
    }
    val text = Color(textArgb)
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier
            // Mat drawn as an outer fill, not a border, so no color fringe shows at the edge.
            .background(MaterialTheme.colorScheme.swatchMat, shape)
            .padding(3.dp)
            .background(Color(opaqueBackground), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Aa", style = MaterialTheme.typography.headlineSmall, color = text)
        Spacer(Modifier.weight(1f))
        Text(
            String.format(Locale.US, "%.1f:1", ratio),
            style = MaterialTheme.typography.labelLarge,
            color = text
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            if (ratio >= READABLE_CONTRAST) Icons.Filled.Check else Icons.Filled.Close,
            contentDescription = null,
            tint = text,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun InfoTag(label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun StickerSwatch(argb: Int, size: Dp) {
    Box(
        Modifier
            .size(size)
            .shadow(2.dp, CircleShape)
            .background(MaterialTheme.colorScheme.swatchMat, CircleShape)
            .padding(3.dp)
            .background(Color(argb), CircleShape)
    )
}

/** A labelled row of swatches. Tapping a swatch copies its HEX. */
@Composable
private fun SwatchStrip(label: String, argbs: List<Int>, onCopy: (String) -> Unit) {
    Column(Modifier.padding(vertical = 10.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(6.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(argbs) { a ->
                val hex = argbToHex(a)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClickLabel = stringResource(R.string.copy)) { onCopy(hex) }
                        .padding(4.dp)
                ) {
                    StickerSwatch(a, 44.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        ltr(hex),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SimilarColorsSection(similarColors: List<PickedColor>, onCopy: (String) -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        similarColors.forEach { s ->
            val hex = argbToHex(s.argb)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(92.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClickLabel = stringResource(R.string.copy)) { onCopy(hex) }
                    .padding(4.dp)
            ) {
                StickerSwatch(s.argb, 44.dp)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = s.name,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = ltr(hex),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
