package com.primortex.color.features.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.primortex.color.R
import com.primortex.color.i18n.stringResource
import com.primortex.color.ui.components.BuddyMood
import com.primortex.color.ui.components.ColorBuddy
import com.primortex.color.ui.components.CozyCard
import com.primortex.color.ui.components.CozyRow
import com.primortex.color.ui.components.CozyRowDivider
import com.primortex.color.ui.components.CozySectionTitle
import com.primortex.color.ui.components.CrosshairIndicator
import com.primortex.color.ui.components.IconBadge
import com.primortex.color.ui.components.ScreenScaffold
import com.primortex.color.ui.theme.PastelButter
import com.primortex.color.ui.theme.PastelLilac
import com.primortex.color.ui.theme.PastelPink
import com.primortex.color.ui.theme.PastelSage
import com.primortex.color.ui.theme.PastelSky

@Composable
fun ExploreScreen(
    uiState: ExploreUiState,
    innerPadding: PaddingValues,
    onBack: (() -> Unit)? = null,
    onAction: (ExploreUiAction) -> Unit
) {
    ScreenScaffold(R.string.settings_title, innerPadding, onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsBanner()

            CozySectionTitle(stringResource(R.string.app_preferences))
            CozyCard {
                SettingsRow(
                    title = stringResource(R.string.theme),
                    subtitle = stringResource(uiState.themeMode.labelRes),
                    icon = Icons.Outlined.DarkMode,
                    badge = PastelLilac,
                    onClick = { onAction(ExploreUiAction.OpenThemeSettings) }
                )
                CozyRowDivider()
                SettingsRow(
                    title = stringResource(R.string.language),
                    subtitle = stringResource(uiState.appLanguage.labelRes),
                    icon = Icons.Outlined.Language,
                    badge = PastelSky,
                    onClick = { onAction(ExploreUiAction.OpenLanguageSettings) }
                )
            }

            CozySectionTitle(stringResource(R.string.live_picking))
            CozyCard {
                CozyRow(
                    title = stringResource(R.string.picker_crosshair),
                    subtitle = stringResource(
                        R.string.picker_crosshair_summary,
                        stringResource(uiState.crosshairSize.labelRes),
                        stringResource(uiState.crosshairShape.labelRes),
                        stringResource(uiState.crosshairSensitivity.labelRes)
                    ),
                    onClick = { onAction(ExploreUiAction.OpenCrosshairSettings) }
                ) {
                    IconBadge(PastelButter) {
                        CrosshairIndicator(
                            argb = LocalContentColor.current.toArgb(),
                            size = uiState.crosshairSize,
                            shape = uiState.crosshairShape,
                            displaySize = 22.dp
                        )
                    }
                }
            }

            CozySectionTitle(stringResource(R.string.information))
            CozyCard {
                SettingsRow(
                    title = stringResource(R.string.copyright_notice),
                    subtitle = stringResource(R.string.copyright_notice_description),
                    icon = Icons.Outlined.Gavel,
                    badge = PastelSage,
                    onClick = { onAction(ExploreUiAction.OpenCopyright) }
                )
                CozyRowDivider()
                SettingsRow(
                    title = stringResource(R.string.privacy_statement),
                    subtitle = stringResource(R.string.privacy_statement_description),
                    icon = Icons.Outlined.Description,
                    badge = PastelSage,
                    onClick = { onAction(ExploreUiAction.OpenPrivacy) }
                )
                CozyRowDivider()
                SettingsRow(
                    title = stringResource(R.string.terms_of_service),
                    subtitle = stringResource(R.string.terms_of_service_description),
                    icon = Icons.Outlined.Description,
                    badge = PastelSage,
                    onClick = { onAction(ExploreUiAction.OpenTerms) }
                )
                CozyRowDivider()
                SettingsRow(
                    title = stringResource(R.string.usage_guide),
                    subtitle = stringResource(R.string.usage_guide_description),
                    icon = Icons.Outlined.Description,
                    badge = PastelSage,
                    onClick = { onAction(ExploreUiAction.OpenUsage) }
                )
            }

            CozySectionTitle(stringResource(R.string.feedback))
            CozyCard {
                SettingsRow(
                    title = stringResource(R.string.send_feedback),
                    subtitle = stringResource(R.string.send_feedback_description),
                    icon = Icons.Outlined.Feedback,
                    badge = PastelPink,
                    onClick = { onAction(ExploreUiAction.OpenFeedbackForm) }
                )
                CozyRowDivider()
                SettingsRow(
                    title = stringResource(R.string.rate_us),
                    subtitle = stringResource(R.string.rate_us_description),
                    icon = Icons.Outlined.StarRate,
                    badge = PastelPink,
                    onClick = { onAction(ExploreUiAction.OpenRateUs) }
                )
                CozyRowDivider()
                SettingsRow(
                    title = stringResource(R.string.share_app),
                    subtitle = stringResource(R.string.share_app_description),
                    icon = Icons.Outlined.Share,
                    badge = PastelPink,
                    onClick = { onAction(ExploreUiAction.ShareApp) }
                )
            }
        }
    }
}

/** Same peach card as the "Live picking" hero, so settings opens in the app's own voice. */
@Composable
private fun SettingsBanner() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ColorBuddy(argb = PastelButter.toArgb(), size = 64.dp, mood = BuddyMood.Wink)
            Text(
                text = stringResource(R.string.settings_description),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badge: Color,
    onClick: () -> Unit
) {
    CozyRow(title = title, subtitle = subtitle, onClick = onClick) {
        IconBadge(badge) { Icon(imageVector = icon, contentDescription = null) }
    }
}
