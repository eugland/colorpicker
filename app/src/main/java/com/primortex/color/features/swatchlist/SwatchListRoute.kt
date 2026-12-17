package com.primortex.color.features.swatchlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.primortex.color.app.PickedColor
import com.primortex.color.data.enums.SwatchListType
import com.primortex.color.features.colordetails.ColorDetailsPane
import com.primortex.color.ui.util.WidthClass
import com.primortex.color.ui.util.windowWidthClass
import kotlinx.coroutines.flow.collectLatest

@Composable
fun SwatchListRoute(
    innerPadding: PaddingValues,
    type: SwatchListType,
    onBack: () -> Unit,
    onOpenColorDetail: (PickedColor) -> Unit
) {
    val viewModel: SwatchListViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Wide windows show the details of the chosen color beside the list, not on a screen of their own.
    val twoPane = windowWidthClass() == WidthClass.Expanded
    var chosenArgb by rememberSaveable { mutableStateOf<Int?>(null) }
    val chosen = uiState.filtered.firstOrNull { it.argb == chosenArgb } ?: uiState.filtered.firstOrNull()

    LaunchedEffect(type) {
        viewModel.onAction(SwatchListUiAction.BindType(type))
    }

    LaunchedEffect(viewModel, onOpenColorDetail, twoPane) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is SwatchListEffect.OpenColorDetail ->
                    if (twoPane) chosenArgb = effect.pick.argb else onOpenColorDetail(effect.pick)
            }
        }
    }

    if (twoPane) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(2f)) {
                SwatchListScreen(
                    uiState = uiState,
                    innerPadding = innerPadding,
                    onBack = onBack,
                    onAction = viewModel::onAction,
                    selectedArgb = chosen?.argb
                )
            }
            val paneModifier = Modifier
                .weight(3f)
                .fillMaxHeight()
                .padding(top = innerPadding.calculateTopPadding() + 8.dp)
            if (chosen != null) ColorDetailsPane(chosen, paneModifier) else Spacer(paneModifier)
        }
    } else {
        SwatchListScreen(
            uiState = uiState,
            innerPadding = innerPadding,
            onBack = onBack,
            onAction = viewModel::onAction
        )
    }
}
