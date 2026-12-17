package com.primortex.color.ui.util

/**
 * For showing a color code such as #DB9B4F or 219, 155, 79. In Arabic, Hebrew and Urdu the screen
 * runs right to left, and without the leading left-to-right mark the # shows at the end.
 * Only for display: copied text must stay without the mark.
 */
fun ltr(text: String): String = "‎$text"
