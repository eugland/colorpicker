package com.primortex.color.features.themeselection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.primortex.color.R
import com.primortex.color.data.enums.ThemeMode
import com.primortex.color.i18n.stringResource
import com.primortex.color.ui.components.CozyChoiceRow
import com.primortex.color.ui.components.IconBadge
import com.primortex.color.ui.components.ScreenScaffold
import com.primortex.color.ui.theme.PastelButter
import com.primortex.color.ui.theme.PastelLilac
import com.primortex.color.ui.theme.PastelSky

@Composable
fun ThemeSelectionScreen(
    selectedTheme: ThemeMode,
    innerPadding: PaddingValues,
    onBack: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit
) {
    val listState = rememberLazyListState()

    ScreenScaffold(
        titleRes = R.string.choose_theme,
        innerPadding = innerPadding,
        onBack = onBack
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            state = listState
        ) {
            item {
                Text(
                    stringResource(R.string.choose_theme_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
                )
            }

            items(ThemeMode.entries) { mode ->
                ThemeOption(
                    mode = mode,
                    selected = mode == selectedTheme,
                    onSelect = {
                        onSelectTheme(mode)
                    }
                )
            }
        }
    }
}

@Composable
private fun ThemeOption(
    mode: ThemeMode,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val (icon, badge) = when (mode) {
        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto to PastelSky
        ThemeMode.LIGHT -> Icons.Outlined.LightMode to PastelButter
        ThemeMode.DARK -> Icons.Outlined.DarkMode to PastelLilac
    }
    CozyChoiceRow(
        title = stringResource(mode.labelRes),
        subtitle = if (mode == ThemeMode.SYSTEM) {
            stringResource(R.string.follows_your_system_theme)
        } else null,
        selected = selected,
        onClick = onSelect,
        leading = { IconBadge(badge) { Icon(imageVector = icon, contentDescription = null) } }
    )
}
