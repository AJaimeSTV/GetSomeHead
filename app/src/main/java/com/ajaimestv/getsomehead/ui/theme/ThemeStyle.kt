package com.ajaimestv.getsomehead.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * El aspecto de un tema. Los componentes lo leen de [LocalThemeStyle]. [christmas] activa los adornos
 * de Blanca Navidad: nieve, gorro en la A, espumillón con bombillas, cuenta atrás, botones de bastón de
 * caramelo, hoja de papel de regalo y cascabeles.
 */
data class ThemeStyle(
    val id: String,
    val background: Color,
    val head: Color,
    val band: Color,
    val paper: Color,
    /** Botón "?" y nombre del cabezario. */
    val accent: Color,
    val christmas: Boolean = false,
)

object ThemeStyles {
    val Clasico = ThemeStyle(
        id = "clasico",
        background = Palette.Fondo,
        head = Palette.Acento,
        band = Palette.Acento,
        paper = Palette.Papel,
        accent = Palette.Tinta,
    )

    val BlancaNavidad = ThemeStyle(
        id = "navidad-blanca",
        background = Color(0xFF0E1A14),
        head = Color(0xFFC8102E),
        band = Color(0xFF1E5B3A),
        paper = Color(0xFFF5F1E8),
        accent = Color(0xFF1E5B3A),
        christmas = true,
    )

    fun of(id: String?): ThemeStyle = when (id) {
        BlancaNavidad.id -> BlancaNavidad
        else -> Clasico
    }
}

val LocalThemeStyle = staticCompositionLocalOf { ThemeStyles.Clasico }

/** Las animaciones que no acaban nunca (nieve, bombillas). Las pruebas de capturas las apagan. */
object Decor {
    @Volatile var animate: Boolean = android.os.Build.FINGERPRINT != "robolectric"
}

/** Colores de Blanca Navidad. */
object Xmas {
    val Bulbs = listOf(Color(0xFFFF4D4D), Color(0xFFFFD23F), Color(0xFF3DDC97), Color(0xFF4DA3FF), Color(0xFFFF8A3D))
    val Golds = listOf(Color(0xFFD4A017), Color(0xFFF2C94C), Color(0xFFB8860B), Color(0xFFFFE08A), Color(0xFFC0C6CC))
    val Gift = Color(0xFFB30E26)
    val Ribbon = listOf(Color(0xFFB8860B), Color(0xFFF2C94C), Color(0xFFFFE89A), Color(0xFFF2C94C), Color(0xFFB8860B))
    val CountdownBg = Color(0xFFFBE7C2)
    val CountdownText = Color(0xFF6E4300)
    val Star = Color(0xFFD4A017)
    val Cane = Color(0xFFC8102E)
    val CaneLight = Color(0xFFE9E2D6)
    val HatRed = Color(0xFFC8102E)
    val HatDark = Color(0xFF8E0B20)
    val HatWhite = Color(0xFFF7F4EE)
}
