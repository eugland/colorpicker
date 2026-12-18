package com.primortex.color.features.palettedetail

import com.primortex.color.app.PickedColor
import com.primortex.color.service.argbToHex
import com.primortex.color.service.argbToRgb

/** The texts that Copy HEX, Copy CSS and Copy CSV put on the clipboard for a palette. */
internal object PaletteExport {
    /** "#AA0000, #00BB00" */
    fun hexList(colors: List<PickedColor>): String = colors.joinToString(", ") { argbToHex(it.argb) }

    /** CSS custom properties --color-1 to --color-n inside :root. */
    fun css(colors: List<PickedColor>): String = buildString {
        appendLine(":root {")
        colors.forEachIndexed { index, color ->
            append("    --color-${index + 1}: ${argbToHex(color.argb)};")
            append('\n')
        }
        append("}")
    }

    /** A header line, then one line per color: "name",#RRGGBB,r,g,b. Quotes in names are doubled. */
    fun csv(colors: List<PickedColor>): String = buildString {
        append("name,hex,r,g,b")
        colors.forEach { color ->
            val rgb = argbToRgb(color.argb)
            val name = color.name.replace("\"", "\"\"")
            append('\n')
            append("\"$name\",${argbToHex(color.argb)},${rgb.r},${rgb.g},${rgb.b}")
        }
    }
}
