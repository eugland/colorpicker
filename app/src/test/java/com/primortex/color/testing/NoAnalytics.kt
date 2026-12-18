package com.primortex.color.testing

import com.primortex.color.analytics.AnalyticsClient
import com.primortex.color.app.Palette
import com.primortex.color.app.PickedColor

/** An analytics client that records nothing, for tests that do not check events. */
object NoAnalytics : AnalyticsClient {
    override fun logColorPicked(pick: PickedColor, source: String) = Unit
    override fun logColorSaved(pick: PickedColor, action: String) = Unit
    override fun logPaletteCreated(palette: Palette, source: String) = Unit
    override fun logPaletteUpdated(palette: Palette) = Unit
    override fun logPaletteDeleted(paletteId: String) = Unit
    override fun logRecentsCleared() = Unit
    override fun logSavedCleared() = Unit
    override fun logFirstColorPick(pick: PickedColor) = Unit
    override fun logFirstColorSaved(pick: PickedColor) = Unit
    override fun logFirstPaletteCreated(palette: Palette) = Unit
    override fun logFirstUse() = Unit
    override fun logScreenView(screenName: String, screenClass: String) = Unit
}
