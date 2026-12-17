package com.primortex.color.features.colordetails

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import com.primortex.color.R
import com.primortex.color.i18n.stringResource
import com.primortex.color.ui.util.ContentMaxWidth
import com.primortex.color.ui.util.WidthClass
import com.primortex.color.ui.util.widthClassOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorDetailsScreen(uiState: ColorDetailsUiState, onBack: () -> Unit, onAction: (ColorDetailsUiAction) -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBackIosNew, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { inner ->
        ColorDetailsLayout(uiState, onAction, Modifier.fillMaxSize().padding(inner))
    }
}

/**
 * The details, laid out for the space they get: one column, centered and no wider than
 * [ContentMaxWidth]; from the expanded width on, the color and its values on the left and the
 * colors that go with it on the right. Each column scrolls on its own.
 */
@Composable
internal fun ColorDetailsLayout(
    uiState: ColorDetailsUiState,
    onAction: (ColorDetailsUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    // Ctrl+C copies the HEX: Chromebooks and tablets with a keyboard. The box takes focus so
    // that the keys reach it when nothing else has focus.
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    BoxWithConstraints(
        modifier
            .focusRequester(focus)
            .onKeyEvent { event ->
                val copy = event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.C
                if (copy) onAction(ColorDetailsUiAction.CopyHexClicked)
                copy
            }
            .focusable()
    ) {
        if (widthClassOf(maxWidth) == WidthClass.Expanded) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 18.dp)) {
                    ColorDetailsSummary(uiState, onAction)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 18.dp)) {
                    ColorDetailsRelated(uiState, onAction)
                }
            }
        } else {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                ColorDetailsContent(uiState = uiState, onAction = onAction)
            }
        }
    }
}
