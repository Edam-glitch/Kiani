package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Visual palette only. Ownership and equipment remain server-controlled. */
internal object MochiPalette {
    private val colors = mapOf(
        "v2_color_01" to Color(0xFFFFF4E8),
        "v2_color_02" to Color(0xFFBCEED9),
        "v2_color_03" to Color(0xFFD9C8FF),
        "v2_color_04" to Color(0xFFF8BBD0),
        "v2_color_05" to Color(0xFFBCE5FA),
        "v2_color_06" to Color(0xFFFFD1B5),
        "v2_color_07" to Color(0xFFF8E58D),
        "v2_color_08" to Color(0xFFF59C91),
        "v2_color_09" to Color(0xFF8ADDD7),
        "v2_color_10" to Color(0xFFC9A9E9),
        "v2_color_11" to Color(0xFFB68B73),
        "v2_color_12" to Color(0xFFC5CBD5),
        "v2_color_13" to Color(0xFF699C7D),
        "v2_color_14" to Color(0xFF34466D),
        "v2_color_15" to Color(0xFFC94C67),
        "v2_color_16" to Color(0xFFF2E8E0),
        "v2_color_17" to Color(0xFFD9C3A2),
        "v2_color_18" to Color(0xFF9670C8),
        "v2_color_19" to Color(0xFFB97850),
        "v2_color_20" to Color(0xFFFAFAFF)
    )
    fun body(id: String?): Color = colors[id] ?: when(id) {
        "skin_especial" -> Color(0xFFBCEED9)
        "skin_epica" -> Color(0xFFFFD59E)
        "skin_legendaria" -> Color(0xFFD9C8FF)
        else -> Color(0xFFFFF4E8)
    }
    fun light(base: Color) = lerp(base, Color.White, .65f)
    fun shade(base: Color) = lerp(base, Color(0xFF634A79), .30f)
}
