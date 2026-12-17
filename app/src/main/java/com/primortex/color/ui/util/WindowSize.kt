package com.primortex.color.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Width of the app window, in the size classes of Android's large screen guidance.
 * Layouts follow the window, not the device: a tablet in split screen can be compact.
 */
enum class WidthClass { Compact, Medium, Expanded }

/** Compact below 600 dp (phones), medium below 840 dp (small tablets, tablets in portrait), else expanded. */
fun widthClassOf(width: Dp): WidthClass = when {
    width < 600.dp -> WidthClass.Compact
    width < 840.dp -> WidthClass.Medium
    else -> WidthClass.Expanded
}

/** Width class of the window now. It changes when the window is resized, so read it in composition. */
@Composable
fun windowWidthClass(): WidthClass = widthClassOf(LocalConfiguration.current.screenWidthDp.dp)

/** Widest that one column of text and cards gets; wider windows center it. */
val ContentMaxWidth = 640.dp

/** Widest for screens that fill wide windows with more columns, such as the lists. */
val WideContentMaxWidth = 1200.dp

/** Narrowest column of a list grid: one column on phones, two or three on tablets. */
val ListCellMinWidth = 320.dp
