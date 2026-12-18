package com.ajaimestv.getsomehead.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.ajaimestv.getsomehead.R

/** Colores del diseño B (hoja de calendario sobre fondo oscuro). */
object Palette {
    val Fondo = Color(0xFF15171C)
    val Superficie = Color(0xFF1F2229)
    val Borde = Color(0xFF3A3F4A)
    val Papel = Color(0xFFF4F1EA)
    val Tinta = Color(0xFF15171C)
    val TextoSuave = Color(0xFFB8B4AA)
    val TextoSuaveSobrePapel = Color(0xFF5A5A5A)
    val Separador = Color(0xFFC9C3B6)
    val Acento = Color(0xFFC8102E)
    val Blanco = Color.White
}

val Anton = FontFamily(Font(R.font.anton))
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

@Composable
fun GetSomeHeadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Acento,
            onPrimary = Palette.Blanco,
            background = Palette.Fondo,
            onBackground = Palette.Papel,
            surface = Palette.Superficie,
            onSurface = Palette.Papel,
            error = Palette.Acento,
        ),
        content = content,
    )
}
