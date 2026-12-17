package com.primortex.color.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.primortex.color.R
import com.primortex.color.app.PickedColor
import com.primortex.color.i18n.stringResource
import com.primortex.color.service.argbToHex
import com.primortex.color.ui.theme.swatchMat
import kotlinx.coroutines.launch
import com.primortex.color.ui.util.ltr

private val BouncySpring = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMedium
)

/**
 * Fixed card at the bottom of a picking screen. Nothing to drag: it always shows the color
 * under the picker and the keep button. The row of kept colors appears once there is one.
 */
@Composable
fun PickDock(
    picked: PickedColor,
    palette: List<PickedColor>,
    onOpenDetail: () -> Unit,
    onAddColor: () -> Unit,
    onSavePalette: () -> Unit,
    modifier: Modifier = Modifier,
    onClearPalette: (() -> Unit)? = null
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val keepScale = remember { Animatable(1f) }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.large)
                        .clickable(onClick = onOpenDetail)
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ColorBuddy(argb = picked.argb, size = 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            picked.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            ltr(argbToHex(picked.argb)),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            keepScale.snapTo(0.8f)
                            keepScale.animateTo(1f, BouncySpring)
                        }
                        onAddColor()
                    },
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = keepScale.value
                            scaleY = keepScale.value
                        }
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.palette_bar_add_color),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = palette.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StackedColorsPreview(
                        colors = palette,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                    if (onClearPalette != null) {
                        IconButton(onClick = onClearPalette) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.palette_bar_clear)
                            )
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }
                    Button(onClick = onSavePalette) {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }
    }
}

/** Overlapping "sticker" swatches. Each one pops in when it is added. */
@Composable
fun StackedColorsPreview(
    colors: List<PickedColor>,
    modifier: Modifier = Modifier,
    circleSize: Dp = 32.dp
) {
    val mat = MaterialTheme.colorScheme.swatchMat
    BoxWithConstraints(modifier.height(circleSize)) {
        val width = maxWidth
        val count = colors.size

        val spacing = if (count <= 1) 0.dp
        else ((width - circleSize) / (count - 1))
            .coerceAtMost(circleSize * 1.15f)

        Box(Modifier.fillMaxWidth()) {
            colors.forEachIndexed { i, c ->
                key(i, c.argb) {
                    val pop = remember { Animatable(0f) }
                    LaunchedEffect(Unit) { pop.animateTo(1f, BouncySpring) }
                    Box(
                        Modifier
                            .offset(x = spacing * i)
                            .size(circleSize)
                            .graphicsLayer {
                                scaleX = pop.value
                                scaleY = pop.value
                            }
                            .shadow(3.dp, CircleShape)
                            .background(Color(c.argb), CircleShape)
                            .border(3.dp, mat, CircleShape)
                    )
                }
            }
        }
    }
}
