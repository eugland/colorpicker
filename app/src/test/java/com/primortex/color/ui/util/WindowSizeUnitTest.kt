package com.primortex.color.ui.util

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class WindowSizeUnitTest {

    @Test
    fun phones_areCompact() {
        assertEquals(WidthClass.Compact, widthClassOf(360.dp))
        assertEquals(WidthClass.Compact, widthClassOf(599.dp))
    }

    @Test
    fun smallTabletsAndTabletsInPortrait_areMedium() {
        assertEquals(WidthClass.Medium, widthClassOf(600.dp))
        assertEquals(WidthClass.Medium, widthClassOf(800.dp))
        assertEquals(WidthClass.Medium, widthClassOf(839.dp))
    }

    @Test
    fun tabletsInLandscapeAndChromebooks_areExpanded() {
        assertEquals(WidthClass.Expanded, widthClassOf(840.dp))
        assertEquals(WidthClass.Expanded, widthClassOf(1280.dp))
    }
}
