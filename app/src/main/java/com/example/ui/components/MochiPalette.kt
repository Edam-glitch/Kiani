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
        "v2_skin_01" -> Color(0xFFF4E9D8)
        "v2_skin_02" -> Color(0xFFA7B8E8)
        "v2_skin_03" -> Color(0xFFF5D7E3)
        "v2_skin_04" -> Color(0xFFB6DCEB)
        "v2_skin_05" -> Color(0xFFF6B184)
        "v2_skin_06" -> Color(0xFFBDE9FA)
        "v2_skin_07" -> Color(0xFFE6F1F5)
        "v2_skin_08" -> Color(0xFF91C6A2)
        "v2_skin_09" -> Color(0xFFE7D9F8)
        "v2_skin_10" -> Color(0xFF7773B8)
        "v2_skin_11" -> Color(0xFFA1E3C9)
        "v2_skin_12" -> Color(0xFFF5D18B)
        "v2_skin_13" -> Color(0xFFB4A3E6)
        "v2_skin_14" -> Color(0xFFB9E5D9)
        "v2_skin_15" -> Color(0xFFB9B7E4)
        "skin_especial" -> Color(0xFFBCEED9)
        "skin_epica" -> Color(0xFFFFD59E)
        "skin_legendaria" -> Color(0xFFD9C8FF)
        else -> Color(0xFFFFF4E8)
    }
    fun light(base: Color) = lerp(base, Color.White, .65f)
    fun shade(base: Color) = lerp(base, Color(0xFF634A79), .30f)
}
