package com.primortex.color.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.primortex.color.ui.theme.readableInkOn

enum class BuddyMood { Smile, Grin, Wink, Sleepy, Wow, Blush }

/** The face a color "feels" like, so the mascot changes expression as the color changes. */
fun buddyMoodFor(argb: Int): BuddyMood {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(argb, hsv)
    val (hue, saturation, value) = hsv
    val luminance = Color(argb).luminance()
    return when {
        luminance < 0.05f -> BuddyMood.Sleepy
        luminance > 0.9f -> BuddyMood.Wow
        saturation > 0.65f && value > 0.7f -> BuddyMood.Grin
        (hue >= 320f || hue <= 15f) && saturation > 0.15f && value > 0.7f -> BuddyMood.Blush
        else -> BuddyMood.Smile
    }
}

/**
 * The app mascot: a round blob that wears whatever color it is given.
 * Decorative only, so it carries no semantics.
 * [mood] defaults to the face that matches the color; pass one to fix the expression.
 */
@Composable
fun ColorBuddy(
    argb: Int,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    mood: BuddyMood = buddyMoodFor(argb)
) {
    val body by animateColorAsState(Color(argb), tween(300), label = "buddyBody")
    val outline = MaterialTheme.colorScheme.onSurface
    val face = readableInkOn(body)

    val idle = rememberInfiniteTransition(label = "buddyIdle")
    val bob by idle.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "buddyBob"
    )

    Canvas(
        modifier
            .size(size)
            .graphicsLayer {
                translationY = bob * 2.dp.toPx()
                rotationZ = bob * 3f
            }
    ) {
        // Drawn on an 84-unit grid, same as the design mockup.
        val u = this.size.minDimension / 84f
        val blob = Path().apply {
            moveTo(42 * u, 6 * u)
            cubicTo(61 * u, 6 * u, 76 * u, 19 * u, 76 * u, 40 * u)
            cubicTo(76 * u, 62 * u, 63 * u, 78 * u, 42 * u, 78 * u)
            cubicTo(21 * u, 78 * u, 8 * u, 62 * u, 8 * u, 40 * u)
            cubicTo(8 * u, 19 * u, 23 * u, 6 * u, 42 * u, 6 * u)
            close()
        }
        drawPath(blob, body)
        drawPath(blob, outline, style = Stroke(width = 3 * u))

        val line = Stroke(width = 3 * u, cap = StrokeCap.Round)
        fun openEye(x: Float, radius: Float = 4.5f) =
            drawCircle(face, radius = radius * u, center = Offset(x * u, 40 * u))
        // Closed eye: an arc, bulging up (happy) or down (asleep).
        fun closedEye(x: Float, bulge: Float) = drawPath(
            Path().apply {
                moveTo((x - 4.5f) * u, 40 * u)
                cubicTo(
                    (x - 2) * u, (40 + bulge) * u,
                    (x + 2) * u, (40 + bulge) * u,
                    (x + 4.5f) * u, 40 * u
                )
            },
            face,
            style = line
        )
        fun smile(halfWidth: Float = 8f) = drawPath(
            Path().apply {
                moveTo((42 - halfWidth) * u, 52 * u)
                cubicTo(
                    (42 - halfWidth / 2) * u, 57 * u,
                    (42 + halfWidth / 2) * u, 57 * u,
                    (42 + halfWidth) * u, 52 * u
                )
            },
            face,
            style = line
        )

        when (mood) {
            BuddyMood.Smile -> {
                openEye(31f); openEye(53f)
                smile()
            }
            BuddyMood.Grin -> {
                openEye(31f); openEye(53f)
                // Open mouth: flat on top, round below.
                drawPath(
                    Path().apply {
                        moveTo(32 * u, 50 * u)
                        lineTo(52 * u, 50 * u)
                        cubicTo(52 * u, 62 * u, 32 * u, 62 * u, 32 * u, 50 * u)
                        close()
                    },
                    face
                )
            }
            BuddyMood.Wink -> {
                openEye(31f); closedEye(53f, bulge = -4f)
                smile(halfWidth = 9f)
            }
            BuddyMood.Sleepy -> {
                closedEye(31f, bulge = 4f); closedEye(53f, bulge = 4f)
                smile(halfWidth = 4f)
            }
            BuddyMood.Wow -> {
                openEye(31f); openEye(53f)
                // Tall "o" mouth, clearly larger than the eyes so it does not read as a third dot.
                drawOval(
                    face,
                    topLeft = Offset(36.5f * u, 49 * u),
                    size = Size(11 * u, 15 * u)
                )
            }
            BuddyMood.Blush -> {
                openEye(31f); openEye(53f)
                smile()
                val cheek = face.copy(alpha = 0.22f)
                drawCircle(cheek, radius = 5f * u, center = Offset(23 * u, 49 * u))
                drawCircle(cheek, radius = 5f * u, center = Offset(61 * u, 49 * u))
            }
        }
    }
}
