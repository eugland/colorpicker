package com.primortex.color.features.camera

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.primortex.color.R
import com.primortex.color.i18n.stringResource
import com.primortex.color.ui.TestTags
import com.primortex.color.ui.components.BuddyMood
import com.primortex.color.ui.components.ColorBuddy
import com.primortex.color.ui.components.ScreenScaffold

private val CardGap = 12.dp
private val MinHeroHeight = 220.dp
private val MinWideHeight = 112.dp
private val MinTileHeight = 170.dp

// Mascot colors for the card illustrations.
private const val BUDDY_SKY = 0xFF8ECAE6.toInt()
private const val BUDDY_BUTTER = 0xFFFFD166.toInt()
private const val BUDDY_SAGE = 0xFFB8D8B8.toInt()
private const val BUDDY_PINK = 0xFFFFB3AB.toInt()
private const val BUDDY_LILAC = 0xFFC3B1E1.toInt()
private const val BUDDY_TERRACOTTA = 0xFFE76F51.toInt()
private const val BUDDY_OLIVE = 0xFF9C9A5E.toInt()

/**
 * Pick tab: the action page. Nothing heavy starts here; the camera opens only after the
 * user chooses a card. Live picking is the main action, so it gets the large card. Picking
 * from a photo is the wide card under it, and the two tools share the last row.
 */
@Composable
fun CameraScreen(
    innerPadding: PaddingValues = PaddingValues(),
    onOpenLiveCameraPicker: () -> Unit,
    onOpenColorSlider: () -> Unit,
    onOpenColorBlindEnhancer: () -> Unit,
    onPickFromAlbum: (String) -> Unit
) {
    val isColorBlindEnhancerSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onPickFromAlbum(uri.toString())
    }

    // This page sizes its cards to the height it gets, so the title bar stays put.
    ScreenScaffold(R.string.camera_title, innerPadding, collapsingHeader = false) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Fill the screen when it is tall enough; scroll when it is not.
            val heroHeight = (maxHeight * 0.42f).coerceAtLeast(MinHeroHeight)
            val wideHeight = (maxHeight * 0.17f).coerceAtLeast(MinWideHeight)
            val tileHeight = (maxHeight - heroHeight - wideHeight - CardGap * 2)
                .coerceAtLeast(MinTileHeight)

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(CardGap)
            ) {
                LivePickingHero(
                    onClick = onOpenLiveCameraPicker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .testTag(TestTags.CAMERA_START_PICKING_CARD)
                )
                GalleryCard(
                    onClick = { pickPhotoLauncher.launch("image/*") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(wideHeight)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(tileHeight),
                    horizontalArrangement = Arrangement.spacedBy(CardGap)
                ) {
                    ActionTile(
                        illustration = { SliderArt() },
                        title = stringResource(R.string.color_slider),
                        subtitle = stringResource(R.string.color_slider_description),
                        onClick = onOpenColorSlider,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag(TestTags.CAMERA_COLOR_SLIDER_CARD)
                    )
                    ActionTile(
                        illustration = { EnhancerArt() },
                        title = stringResource(R.string.color_blind_enhancer),
                        subtitle = stringResource(R.string.color_blind_enhancer_description),
                        onClick = onOpenColorBlindEnhancer,
                        enabled = isColorBlindEnhancerSupported,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag(TestTags.CAMERA_COLOR_BLIND_ENHANCER_CARD)
                    )
                }
            }
        }
    }
}

@Composable
private fun LivePickingHero(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shadowElevation = 2.dp
    ) {
        Column(Modifier.padding(20.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                ColorBuddy(
                    argb = BUDDY_SKY,
                    size = 84.dp,
                    mood = BuddyMood.Wink,
                    modifier = Modifier.offset(x = (-88).dp, y = 14.dp)
                )
                ColorBuddy(
                    argb = BUDDY_SAGE,
                    size = 68.dp,
                    mood = BuddyMood.Blush,
                    modifier = Modifier.offset(x = 92.dp, y = 22.dp)
                )
                ColorBuddy(argb = BUDDY_BUTTER, size = 124.dp, mood = BuddyMood.Grin)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.live_picking),
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        stringResource(R.string.pick_color_here_description),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                // Decorative: the whole card is the button.
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GalleryArt()
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.from_gallery),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    stringResource(R.string.from_album_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ActionTile(
    illustration: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.alpha(if (enabled) 1f else 0.5f),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp
    ) {
        Column(Modifier.padding(18.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                illustration()
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** A mascot in a tilted photo frame. */
@Composable
private fun GalleryArt() {
    val frame = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .size(width = 84.dp, height = 74.dp)
            .rotate(-6f)
            .background(MaterialTheme.colorScheme.primaryContainer, frame)
            .border(3.dp, MaterialTheme.colorScheme.onSurface, frame),
        contentAlignment = Alignment.Center
    ) {
        ColorBuddy(argb = BUDDY_PINK, size = 46.dp, mood = BuddyMood.Wow)
    }
}

/** A slider whose thumb is the mascot. */
@Composable
private fun SliderArt() {
    Box(
        modifier = Modifier.width(128.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(16.dp)
                .background(
                    Brush.horizontalGradient(listOf(Color(BUDDY_SKY), Color(BUDDY_PINK))),
                    CircleShape
                )
                .border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
        )
        ColorBuddy(
            argb = BUDDY_LILAC,
            size = 56.dp,
            mood = BuddyMood.Smile,
            modifier = Modifier.offset(x = 46.dp)
        )
    }
}

/** The same mascot twice: as it is, and as its color may look with a color-vision deficiency. */
@Composable
private fun EnhancerArt() {
    Box(contentAlignment = Alignment.Center) {
        ColorBuddy(
            argb = BUDDY_OLIVE,
            size = 66.dp,
            mood = BuddyMood.Sleepy,
            modifier = Modifier.offset(x = 26.dp)
        )
        ColorBuddy(
            argb = BUDDY_TERRACOTTA,
            size = 66.dp,
            mood = BuddyMood.Grin,
            modifier = Modifier.offset(x = (-26).dp)
        )
    }
}

