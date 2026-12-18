package com.primortex.color.features.colordetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.primortex.color.R
import com.primortex.color.app.PickedColor
import com.primortex.color.i18n.AppStrings
import com.primortex.color.service.ColorDetails
import com.primortex.color.service.ColorDetailsService
import com.primortex.color.service.RecentPicksService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ColorDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val colorDetailsService: ColorDetailsService,
    private val recentPicksService: RecentPicksService
) : ViewModel() {
    /** The color on show, with its name. */
    private class Shown(val details: ColorDetails, val displayName: String) {
        val pickedColor = PickedColor(details.argb, displayName)
    }

    private var shown = shownFor(
        argb = savedStateHandle.get<Int>("argb") ?: 0,
        nameHint = savedStateHandle.get<String>("name")
            ?.let { encoded -> runCatching { java.net.URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(encoded) }
    )
    private val _uiState = MutableStateFlow(buildUiState(savedColors = recentPicksService.saved.value))
    val uiState: StateFlow<ColorDetailsUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<ColorDetailsEffect>(extraBufferCapacity = 1)
    val effects: SharedFlow<ColorDetailsEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            recentPicksService.saved.collect { savedColors ->
                _uiState.value = buildUiState(savedColors)
            }
        }
    }

    /** Shows another color: the details pane next to a list changes color without a new screen. */
    fun show(argb: Int, nameHint: String?) {
        if (argb == shown.details.argb) return
        shown = shownFor(argb, nameHint)
        _uiState.value = buildUiState(recentPicksService.saved.value)
    }

    private fun shownFor(argb: Int, nameHint: String?): Shown {
        val details = colorDetailsService.details(argb, similarLimit = 10)
        val name = details.name.ifBlank { nameHint?.takeIf { it.isNotBlank() } ?: AppStrings.get(R.string.color_label) }
        return Shown(details, name)
    }

    fun onAction(action: ColorDetailsUiAction) {
        when (action) {
            ColorDetailsUiAction.CopyHexClicked -> viewModelScope.launch {
                _effects.emit(
                    ColorDetailsEffect.CopyText(shown.details.hex, AppStrings.get(R.string.hex_copied))
                )
            }

            is ColorDetailsUiAction.CopyValueClicked -> viewModelScope.launch {
                // No localized "copied" string exists for arbitrary values, so echo the value itself.
                _effects.emit(ColorDetailsEffect.CopyText(action.value, "\u2713 ${action.value}"))
            }

            ColorDetailsUiAction.ToggleSavedClicked -> {
                val wasSaved = _uiState.value.isSaved
                recentPicksService.toggleSaved(pick = shown.pickedColor, isCurrentlySaved = wasSaved)
                // At once, not when the write shows: a quick second tap then undoes the first
                // instead of saving again. The saved list sets the state again after the write.
                _uiState.value = _uiState.value.copy(isSaved = !wasSaved)
                val message = if (wasSaved) AppStrings.get(R.string.removed_from_my_colors)
                else AppStrings.get(R.string.saved_to_my_colors)
                viewModelScope.launch { _effects.emit(ColorDetailsEffect.ShowMessage(message)) }
            }
        }
    }

    private fun buildUiState(savedColors: List<PickedColor>): ColorDetailsUiState {
        val isSaved = savedColors.any { it.argb == shown.details.argb }
        return ColorDetailsUiState(
            details = shown.details,
            displayName = shown.displayName,
            pickedColor = shown.pickedColor,
            isSaved = isSaved
        )
    }
}

