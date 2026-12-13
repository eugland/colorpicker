package com.primortex.color.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.primortex.color.R
import com.primortex.color.i18n.stringResource

@Composable
fun AnimatedSplashHost(showContent: Boolean, content: @Composable () -> Unit) {
    Crossfade(targetState = showContent, label = "splash-crossfade") { ready ->
        if (ready) {
            content()
        } else {
            SplashScreen()
        }
    }
}

/**
 * Loading screen: the three mascots of the launcher icon, hopping one after another.
 * Same trio and arrangement as the icon, so the system splash hands over without a jump.
 */
@Composable
private fun SplashScreen() {
    val transition = rememberInfiniteTransition(label = "splash-loop")
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                HoppingBuddy(
                    transition, delayMillis = 140, argb = BUDDY_SKY, size = 84.dp,
                    mood = BuddyMood.Wink, modifier = Modifier.offset(x = (-88).dp, y = 14.dp)
                )
                HoppingBuddy(
                    transition, delayMillis = 280, argb = BUDDY_SAGE, size = 68.dp,
                    mood = BuddyMood.Blush, modifier = Modifier.offset(x = 92.dp, y = 22.dp)
                )
                HoppingBuddy(
                    transition, delayMillis = 0, argb = BUDDY_BUTTER, size = 124.dp,
                    mood = BuddyMood.Grin
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            Text(
                text = stringResource(id = R.string.splash_loading_message),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun HoppingBuddy(
    transition: InfiniteTransition,
    delayMillis: Int,
    argb: Int,
    size: Dp,
    mood: BuddyMood,
    modifier: Modifier = Modifier
) {
    val hop by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(delayMillis)
        ),
        label = "hop"
    )
    ColorBuddy(
        argb = argb,
        size = size,
        mood = mood,
        modifier = modifier.graphicsLayer { translationY = -hop * 16.dp.toPx() }
    )
}

private const val BUDDY_SKY = 0xFF8ECAE6.toInt()
private const val BUDDY_BUTTER = 0xFFFFD166.toInt()
private const val BUDDY_SAGE = 0xFFB8D8B8.toInt()
