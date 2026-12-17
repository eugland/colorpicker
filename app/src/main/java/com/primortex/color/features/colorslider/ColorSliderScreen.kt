package com.primortex.color.features.colorslider

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import com.primortex.color.i18n.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.primortex.color.R
import com.primortex.color.app.PickedColor
import com.primortex.color.service.ColorDetailsService
import com.primortex.color.service.ColorService
import com.primortex.color.service.RecentPicksService
import com.primortex.color.service.argbToHex
import com.primortex.color.ui.components.ColorBuddy
import com.primortex.color.ui.components.ColorDetailsBottomSheet
import com.primortex.color.ui.components.ScreenScaffold
import com.primortex.color.ui.theme.swatchMat
import com.primortex.color.ui.util.ContentMaxWidth
import com.primortex.color.ui.util.WideContentMaxWidth
import com.primortex.color.ui.util.WidthClass
import com.primortex.color.ui.util.windowWidthClass
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import android.graphics.Color as AndroidColor
import com.primortex.color.ui.util.ltr

private enum class SliderMode { RGB, HSL, HSV, CMYK }

@Composable
fun ColorSliderRoute(
    innerPadding: PaddingValues,
    onBack: (() -> Unit)? = null,
    onOpenColorDetail: (PickedColor) -> Unit
) {
    ColorSliderScreen(
        innerPadding = innerPadding,
        onBack = onBack,
        onOpenColorDetail = onOpenColorDetail
    )
}

@HiltViewModel
class ColorSliderViewModel @Inject constructor(
    val recentPicksService: RecentPicksService,
    val colorService: ColorService,
    val colorDetailsService: ColorDetailsService
) : ViewModel() {
    fun detailsFor(argb: Int) = colorDetailsService.details(argb, similarLimit = 10)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSliderScreen(
    innerPadding: PaddingValues,
    onBack: (() -> Unit)? = null,
    onOpenColorDetail: (PickedColor) -> Unit
) {
    val viewModel: ColorSliderViewModel = hiltViewModel()
    val recentPicksService = viewModel.recentPicksService
    val colorService = viewModel.colorService
    val clipboard = LocalClipboardManager.current

    var argb by remember { mutableIntStateOf(0xFF7C3AED.toInt()) }
    var showColorDetails by remember { mutableStateOf(false) }
    var sliderMode by remember { mutableStateOf(SliderMode.RGB) }

    val nearestName = remember(argb) { colorService.localNameFromArgb(argb) }
    val picked = remember(argb, nearestName) { PickedColor(argb = argb, name = nearestName) }
    val hex = remember(argb) { argbToHex(argb) }
    val rgb = remember(argb) {
        Triple(AndroidColor.red(argb), AndroidColor.green(argb), AndroidColor.blue(argb))
    }
    val hsv = remember(argb) {
        FloatArray(3).also { AndroidColor.RGBToHSV(rgb.first, rgb.second, rgb.third, it) }
    }
    val hsl = remember(argb) {
        FloatArray(3).also { ColorUtils.colorToHSL(argb, it) }
    }
    val cmyk = remember(argb) { rgbToCmyk(rgb.first, rgb.second, rgb.third) }

    // Wide windows: the color on the left, the sliders on the right.
    val twoColumns = windowWidthClass() == WidthClass.Expanded
    val previewPart: @Composable ColumnScope.() -> Unit = {
        ColorPreviewCard(
            name = nearestName,
            hex = hex,
            argb = argb,
            onClick = { showColorDetails = true }
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val rgbText = "RGB ${rgb.first}, ${rgb.second}, ${rgb.third}"
            val hslText =
                "HSL ${hsl[0].toInt()}°, ${(hsl[1] * 100).toInt()}%, ${(hsl[2] * 100).toInt()}%"
            val hsvText =
                "HSV ${hsv[0].toInt()}°, ${(hsv[1] * 100).toInt()}%, ${(hsv[2] * 100).toInt()}%"
            val cmykText = "CMYK ${cmyk.c}%, ${cmyk.m}%, ${cmyk.y}%, ${cmyk.k}%"

            AssistChip(
                onClick = {
                    clipboard.setText(AnnotatedString(rgbText))
                    recentPicksService.addPick(picked, source = "color_slider_copy")
                },
                label = { Text(rgbText) }
            )
            AssistChip(
                onClick = {
                    clipboard.setText(AnnotatedString(cmykText))
                    recentPicksService.addPick(picked, source = "color_slider_copy")
                },
                label = { Text(cmykText) }
            )
            AssistChip(
                onClick = {
                    clipboard.setText(AnnotatedString(hslText))
                    recentPicksService.addPick(picked, source = "color_slider_copy")
                },
                label = { Text(hslText) }
            )
            AssistChip(
                onClick = {
                    clipboard.setText(AnnotatedString(hsvText))
                    recentPicksService.addPick(picked, source = "color_slider_copy")
                },
                label = { Text(hsvText) }
            )

        }
    }
    val sliderPart: @Composable ColumnScope.() -> Unit = {
        Text(
            stringResource(R.string.sliders_label),
            style = MaterialTheme.typography.titleMedium
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SliderMode.entries.forEach { mode ->
                FilterChip(
                    selected = sliderMode == mode,
                    onClick = { sliderMode = mode },
                    label = { Text(mode.name) }
                )
            }
        }

        when (sliderMode) {
            SliderMode.RGB -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.rgb_label),
                    style = MaterialTheme.typography.titleMedium
                )
                LabeledSlider(
                    label = stringResource(R.string.red_label),
                    value = rgb.first.toFloat(),
                    valueRange = 0f..255f,
                    track = listOf(toArgb(0, rgb.second, rgb.third), toArgb(255, rgb.second, rgb.third)),
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb = toArgb(value.toInt(), rgb.second, rgb.third)
                    }
                )
                LabeledSlider(
                    label = stringResource(R.string.green_label),
                    value = rgb.second.toFloat(),
                    valueRange = 0f..255f,
                    track = listOf(toArgb(rgb.first, 0, rgb.third), toArgb(rgb.first, 255, rgb.third)),
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb = toArgb(rgb.first, value.toInt(), rgb.third)
                    }
                )
                LabeledSlider(
                    label = stringResource(R.string.blue_label),
                    value = rgb.third.toFloat(),
                    valueRange = 0f..255f,
                    track = listOf(toArgb(rgb.first, rgb.second, 0), toArgb(rgb.first, rgb.second, 255)),
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb = toArgb(rgb.first, rgb.second, value.toInt())
                    }
                )
            }

            SliderMode.HSL -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.hsl_label),
                    style = MaterialTheme.typography.titleMedium
                )
                LabeledSlider(
                    label = stringResource(R.string.hue_label),
                    value = hsl[0],
                    valueRange = 0f..360f,
                    steps = 0,
                    track = hueStops { h -> ColorUtils.HSLToColor(floatArrayOf(h, hsl[1], hsl[2])) },
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb = ColorUtils.HSLToColor(floatArrayOf(value, hsl[1], hsl[2]))
                    }
                )
                LabeledSlider(
                    label = stringResource(R.string.saturation_label),
                    value = hsl[1] * 100f,
                    valueRange = 0f..100f,
                    track = listOf(0f, 1f).map { ColorUtils.HSLToColor(floatArrayOf(hsl[0], it, hsl[2])) },
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb = ColorUtils.HSLToColor(floatArrayOf(hsl[0], value / 100f, hsl[2]))
                    },
                    valueFormatter = { v -> "${v.toInt()}%" }
                )
                LabeledSlider(
                    label = stringResource(R.string.lightness_label),
                    value = hsl[2] * 100f,
                    valueRange = 0f..100f,
                    track = listOf(0f, 0.5f, 1f).map { ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1], it)) },
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb = ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1], value / 100f))
                    },
                    valueFormatter = { v -> "${v.toInt()}%" }
                )
            }

            SliderMode.HSV -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.hsv_label),
                    style = MaterialTheme.typography.titleMedium
                )
                LabeledSlider(
                    label = stringResource(R.string.hue_label),
                    value = hsv[0],
                    valueRange = 0f..360f,
                    steps = 0,
                    track = hueStops { h -> AndroidColor.HSVToColor(floatArrayOf(h, hsv[1], hsv[2])) },
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb = AndroidColor.HSVToColor(floatArrayOf(value, hsv[1], hsv[2]))
                    }
                )
                LabeledSlider(
                    label = stringResource(R.string.saturation_label),
                    value = hsv[1] * 100f,
                    valueRange = 0f..100f,
                    track = listOf(0f, 1f).map { AndroidColor.HSVToColor(floatArrayOf(hsv[0], it, hsv[2])) },
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb =
                            AndroidColor.HSVToColor(floatArrayOf(hsv[0], value / 100f, hsv[2]))
                    },
                    valueFormatter = { v -> "${v.toInt()}%" }
                )
                LabeledSlider(
                    label = stringResource(R.string.value_label),
                    value = hsv[2] * 100f,
                    valueRange = 0f..100f,
                    track = listOf(0f, 1f).map { AndroidColor.HSVToColor(floatArrayOf(hsv[0], hsv[1], it)) },
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb =
                            AndroidColor.HSVToColor(floatArrayOf(hsv[0], hsv[1], value / 100f))
                    },
                    valueFormatter = { v -> "${v.toInt()}%" }
                )
            }

            SliderMode.CMYK -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.cmyk_label),
                    style = MaterialTheme.typography.titleMedium
                )
                LabeledSlider(
                    label = stringResource(R.string.cyan_label),
                    value = cmyk.c.toFloat(),
                    valueRange = 0f..100f,
                    track = listOf(cmykToArgb(0, cmyk.m, cmyk.y, cmyk.k), cmykToArgb(100, cmyk.m, cmyk.y, cmyk.k)),
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb = cmykToArgb(value.toInt(), cmyk.m, cmyk.y, cmyk.k)
                    },
                    valueFormatter = { v -> "${v.toInt()}%" }
                )
                LabeledSlider(
                    label = stringResource(R.string.magenta_label),
                    value = cmyk.m.toFloat(),
                    valueRange = 0f..100f,
                    track = listOf(cmykToArgb(cmyk.c, 0, cmyk.y, cmyk.k), cmykToArgb(cmyk.c, 100, cmyk.y, cmyk.k)),
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb = cmykToArgb(cmyk.c, value.toInt(), cmyk.y, cmyk.k)
                    },
                    valueFormatter = { v -> "${v.toInt()}%" }
                )
                LabeledSlider(
                    label = stringResource(R.string.yellow_label),
                    value = cmyk.y.toFloat(),
                    valueRange = 0f..100f,
                    track = listOf(cmykToArgb(cmyk.c, cmyk.m, 0, cmyk.k), cmykToArgb(cmyk.c, cmyk.m, 100, cmyk.k)),
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb = cmykToArgb(cmyk.c, cmyk.m, value.toInt(), cmyk.k)
                    },
                    valueFormatter = { v -> "${v.toInt()}%" }
                )
                LabeledSlider(
                    label = stringResource(R.string.black_label),
                    value = cmyk.k.toFloat(),
                    valueRange = 0f..100f,
                    track = listOf(cmykToArgb(cmyk.c, cmyk.m, cmyk.y, 0), cmykToArgb(cmyk.c, cmyk.m, cmyk.y, 100)),
                    thumbArgb = argb,
                    onValueChange = { value ->
                        argb = cmykToArgb(cmyk.c, cmyk.m, cmyk.y, value.toInt())
                    },
                    valueFormatter = { v -> "${v.toInt()}%" }
                )
            }
        }
    }

    ScreenScaffold(
        titleRes = R.string.color_slider,
        innerPadding = innerPadding,
        onBack = onBack,
        contentMaxWidth = if (twoColumns) WideContentMaxWidth else ContentMaxWidth
    ) {
        // Scrolls when the window is short: a phone or tablet in landscape.
        val column = Modifier.verticalScroll(rememberScrollState())
        val spacing = Arrangement.spacedBy(18.dp)
        if (twoColumns) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(column.weight(1f), verticalArrangement = spacing) { previewPart() }
                Column(column.weight(1f), verticalArrangement = spacing) { sliderPart() }
            }
        } else {
            Column(column.fillMaxWidth(), verticalArrangement = spacing) {
                previewPart()
                sliderPart()
            }
        }
    }

    if (showColorDetails) {
        ColorDetailsBottomSheet(
            detailsFor = viewModel::detailsFor,
            picked = picked,
            onDismiss = { showColorDetails = false },
            onOpenColorDetail = onOpenColorDetail
        )
    }
}

@Composable
private fun ColorPreviewCard(
    name: String,
    hex: String,
    argb: Int,
    onClick: () -> Unit,
) {
    Card(shape = MaterialTheme.shapes.extraLarge) {
        val rgb = remember(argb) {
            Triple(AndroidColor.red(argb), AndroidColor.green(argb), AndroidColor.blue(argb))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT: color + texts
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ColorBuddy(argb = argb, size = 64.dp)

                    Spacer(Modifier.width(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(name, style = MaterialTheme.typography.titleLarge)
                        Text(ltr(hex), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // RIGHT: "more info" hint
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.more_details),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** Track stops for a hue slider: one per 60 degrees, colored by [colorAt]. */
private fun hueStops(colorAt: (Float) -> Int): List<Int> = (0..6).map { colorAt(it * 60f) }

/**
 * Slider whose track previews the result: [track] is the list of ARGB stops from the
 * lowest to the highest value, and the thumb is filled with [thumbArgb].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    track: List<Int>,
    thumbArgb: Int,
    onValueChange: (Float) -> Unit,
    valueFormatter: (Float) -> String = { v -> v.toInt().toString() },
    steps: Int = 0,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f))
            Text(valueFormatter(value), style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            modifier = Modifier.height(32.dp),
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            thumb = {
                Box(
                    Modifier
                        .size(28.dp)
                        .shadow(3.dp, CircleShape)
                        .background(Color(thumbArgb), CircleShape)
                        .border(3.dp, MaterialTheme.colorScheme.swatchMat, CircleShape)
                )
            },
            track = {
                // The slider runs right to left in Arabic, Hebrew and Urdu; the colors must too.
                val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                val stops = remember(track, rtl) { track.map { Color(it) }.let { if (rtl) it.reversed() else it } }
                // Drawn as two-stop segments. One gradient with all 7 hue stops crashes the
                // Android emulator GL renderer (emulator 36.3.10 segfaults on first frame).
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                ) {
                    val segment = size.width / (stops.size - 1)
                    for (i in 0 until stops.size - 1) {
                        val start = segment * i
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(stops[i], stops[i + 1]),
                                startX = start,
                                endX = start + segment
                            ),
                            topLeft = Offset(start, 0f),
                            // 1px overlap hides seams between segments
                            size = Size(segment + 1f, size.height)
                        )
                    }
                }
            }
        )
    }
}

private fun toArgb(r: Int, g: Int, b: Int): Int {
    val rr = r.coerceIn(0, 255)
    val gg = g.coerceIn(0, 255)
    val bb = b.coerceIn(0, 255)
    return (0xFF shl 24) or (rr shl 16) or (gg shl 8) or bb
}

private data class Cmyk(val c: Int, val m: Int, val y: Int, val k: Int)

private fun rgbToCmyk(r: Int, g: Int, b: Int): Cmyk {
    val rf = r / 255f
    val gf = g / 255f
    val bf = b / 255f
    val k = 1f - maxOf(rf, gf, bf)
    if (k >= 1f) {
        return Cmyk(0, 0, 0, 100)
    }
    val c = ((1f - rf - k) / (1f - k) * 100f).coerceIn(0f, 100f)
    val m = ((1f - gf - k) / (1f - k) * 100f).coerceIn(0f, 100f)
    val y = ((1f - bf - k) / (1f - k) * 100f).coerceIn(0f, 100f)
    return Cmyk(c.toInt(), m.toInt(), y.toInt(), (k * 100f).toInt())
}

private fun cmykToArgb(c: Int, m: Int, y: Int, k: Int): Int {
    val cf = c.coerceIn(0, 100) / 100f
    val mf = m.coerceIn(0, 100) / 100f
    val yf = y.coerceIn(0, 100) / 100f
    val kf = k.coerceIn(0, 100) / 100f
    val r = (255f * (1f - cf) * (1f - kf)).toInt()
    val g = (255f * (1f - mf) * (1f - kf)).toInt()
    val b = (255f * (1f - yf) * (1f - kf)).toInt()
    return toArgb(r, g, b)
}




