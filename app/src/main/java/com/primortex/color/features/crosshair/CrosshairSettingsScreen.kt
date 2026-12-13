package com.primortex.color.features.crosshair

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.primortex.color.i18n.stringResource
import androidx.compose.ui.unit.dp
import com.primortex.color.R
import com.primortex.color.data.enums.CrosshairShape
import com.primortex.color.data.enums.CrosshairSize
import com.primortex.color.data.enums.PickerSensitivity
import com.primortex.color.service.SettingsService
import com.primortex.color.ui.components.CozyCard
import com.primortex.color.ui.components.CozySectionTitle
import com.primortex.color.ui.components.CrosshairIndicator
import com.primortex.color.ui.components.ScreenScaffold
import com.primortex.color.ui.theme.PastelSky

@Composable
fun CrosshairSettingsRoute(
    innerPadding: PaddingValues,
    settingsService: SettingsService,
    onBack: () -> Unit
) {
    CrosshairSettingsScreen(
        innerPadding = innerPadding,
        settingsService = settingsService,
        onBack = onBack
    )
}

@Composable
fun CrosshairSettingsScreen(
    innerPadding: PaddingValues,
    settingsService: SettingsService,
    onBack: () -> Unit
) {
    val crosshairSize by settingsService.crosshairSize.collectAsStateWithLifecycle()
    val crosshairShape by settingsService.crosshairShape.collectAsStateWithLifecycle()
    val pickerSensitivity by settingsService.pickerSensitivity.collectAsStateWithLifecycle()

    ScreenScaffold(
        titleRes = R.string.picker_crosshair,
        innerPadding = innerPadding,
        onBack = onBack
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Peach, not paper: the crosshair has a white rim that paper would hide.
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    // Filled with a color, as when it sits on a sampled one. The theme's
                    // primary is cream in dark, which hides the rim.
                    CrosshairIndicator(
                        argb = PastelSky.toArgb(),
                        size = crosshairSize,
                        shape = crosshairShape
                    )
                }
            }

            Text(
                stringResource(R.string.picker_crosshair_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            CozySectionTitle(stringResource(R.string.size))
            ChipCard {
                CrosshairSize.values().forEach { size ->
                    FilterChip(
                        selected = crosshairSize == size,
                        onClick = { settingsService.setCrosshairSize(size) },
                        label = { Text(stringResource(size.labelRes)) }
                    )
                }
            }

            CozySectionTitle(stringResource(R.string.shape))
            ChipCard {
                CrosshairShape.values().forEach { shape ->
                    FilterChip(
                        selected = crosshairShape == shape,
                        onClick = { settingsService.setCrosshairShape(shape) },
                        label = { Text(stringResource(shape.labelRes)) },
                        leadingIcon = {
                            CrosshairIndicator(
                                argb = MaterialTheme.colorScheme.primary.toArgb(),
                                size = CrosshairSize.Small,
                                shape = shape,
                                displaySize = 22.dp
                            )
                        }
                    )
                }
            }

            CozySectionTitle(stringResource(R.string.sensitivity))
            ChipCard(description = stringResource(R.string.sensitivity_description)) {
                PickerSensitivity.values().forEach { sensitivity ->
                    FilterChip(
                        selected = pickerSensitivity == sensitivity,
                        onClick = { settingsService.setPickerSensitivity(sensitivity) },
                        label = { Text(stringResource(sensitivity.labelRes)) }
                    )
                }
            }
        }
    }
}

/** Paper card that holds one group of chips. Chips wrap when a translation runs long. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipCard(description: String? = null, chips: @Composable () -> Unit) {
    CozyCard {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            if (description != null) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
        }
    }
}
