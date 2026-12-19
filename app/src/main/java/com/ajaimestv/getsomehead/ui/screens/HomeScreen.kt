package com.ajaimestv.getsomehead.ui.screens

import androidx.compose.foundation.clickable
import com.ajaimestv.getsomehead.data.Tier
import androidx.compose.foundation.layout.Box
import com.ajaimestv.getsomehead.ui.components.CandyButton
import com.ajaimestv.getsomehead.ui.components.SnowField
import com.ajaimestv.getsomehead.ui.theme.LocalThemeStyle
import com.ajaimestv.getsomehead.data.DailyWord
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.ajaimestv.getsomehead.data.AppState
import com.ajaimestv.getsomehead.data.WordRarity
import com.ajaimestv.getsomehead.data.WordOfTheDay
import com.ajaimestv.getsomehead.ui.components.AccentButton
import com.ajaimestv.getsomehead.ui.components.FlippingCalendar
import com.ajaimestv.getsomehead.ui.components.Icons
import com.ajaimestv.getsomehead.ui.components.Logo
import com.ajaimestv.getsomehead.ui.theme.Palette
import java.time.LocalDate

/** Pantalla principal: título, hoja de calendario con la palabra del día y botón Librerías. */
@Composable
fun HomeScreen(
    state: AppState,
    onOpenLibraries: () -> Unit,
    onOpenThemes: () -> Unit = {},
    onRevealed: (String) -> Unit = {},
    onCover: (String) -> Unit = {},
    onReplaceWord: (String, Tier) -> Unit = { _, _ -> },
    onFillPastDays: () -> Unit = {},
    onClearHistory: () -> Unit = {},
    rarity: Map<String, WordRarity> = emptyMap(),
    onInfo: ((String) -> Unit)? = null,
) {
    // Opción escondida para pruebas: mantener pulsado el título.
    var askFill by remember { mutableStateOf(false) }
    var askClear by remember { mutableStateOf(false) }
    var askTier by remember { mutableStateOf(false) }
    var shownDate by remember { mutableStateOf(state.today?.date ?: "") }
    val style = LocalThemeStyle.current
    Box(Modifier.fillMaxSize().background(style.background)) {
    if (style.christmas) SnowField()
    Column(
        Modifier
            .fillMaxSize()
            // Sin contar el teclado: así la tarjeta no se encoge al escribir en una ventana.
            .windowInsetsPadding(WindowInsets.safeDrawing.exclude(WindowInsets.ime))
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures(onLongPress = { askFill = true }) },
        ) {
            // En pantallas bajitas el título se hace un poco más pequeño para dejar sitio a la hoja.
            Logo(width = minOf(maxWidth, LocalConfiguration.current.screenHeightDp.dp * 0.5f))
        }
        Spacer(Modifier.height(if (LocalConfiguration.current.screenHeightDp < 700) 16.dp else 28.dp))
        FlippingCalendar(
            state = state,
            today = state.today?.date?.let(LocalDate::parse) ?: WordOfTheDay.todayInMadrid(),
            modifier = Modifier.fillMaxWidth().weight(1f),
            rarityOf = { WordRarity.of(it, rarity) },
            hideToday = state.todayHidden,
            onRevealed = { onRevealed(it.toString()) },
            onShownChange = { shownDate = it.toString() },
            onInfo = onInfo,
        )
        Spacer(Modifier.height(14.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // En móviles estrechos los botones van sin icono para que "Cabezarios" quepa en una línea.
            val icons = maxWidth >= 340.dp
            HomeButtons(onOpenLibraries, onOpenThemes, icons)
        }
    }
    }

    if (askFill) {
        AlertDialog(
            onDismissRequest = { askFill = false },
            title = { Text("Opciones de prueba") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TestOption("Volver a tapar", "La palabra del día que estás mirando se vuelve a tapar, sin cambiarla.") {
                        askFill = false; onCover(shownDate)
                    }
                    TestOption("Cambiar por una rareza", "Cambia la palabra del día que estás mirando por otra al azar de la rareza que elijas.") {
                        askFill = false; askTier = true
                    }
                    TestOption("Rellenar el año", "Elige una palabra para cada día de este año que aún no la tenga, del cabezario seleccionado.") {
                        askFill = false; onFillPastDays()
                    }
                    TestOption("Borrar historial", "Quita las palabras de todos los días, en el móvil y en tu cuenta, para empezar de cero.") {
                        askFill = false; askClear = true
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { askFill = false }) { Text("Cerrar", color = Palette.Papel) }
            },
            containerColor = Palette.Superficie,
            titleContentColor = Palette.Papel,
            textContentColor = Palette.TextoSuave,
        )
    }
    if (askTier) {
        AlertDialog(
            onDismissRequest = { askTier = false },
            title = { Text("¿Qué rareza quieres?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Tier.entries.forEach { tier ->
                        TextButton(onClick = { askTier = false; onReplaceWord(shownDate, tier) }) {
                            Text(tier.label, color = androidx.compose.ui.graphics.Color(tier.color), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { askTier = false }) { Text("Cancelar", color = Palette.Papel) }
            },
            containerColor = Palette.Superficie,
            titleContentColor = Palette.Papel,
            textContentColor = Palette.TextoSuave,
        )
    }
    if (askClear) {
        AlertDialog(
            onDismissRequest = { askClear = false },
            title = { Text("¿Borrar todo el historial?") },
            text = { Text("Se borran las palabras de todos los días, también la de hoy, en el móvil y en tu cuenta de Google. Las palabras vuelven a poder salir. No se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { askClear = false; onClearHistory() }) { Text("Borrar", color = Palette.Acento) }
            },
            dismissButton = {
                TextButton(onClick = { askClear = false }) { Text("Cancelar", color = Palette.Papel) }
            },
            containerColor = Palette.Superficie,
            titleContentColor = Palette.Papel,
            textContentColor = Palette.TextoSuave,
        )
    }
}

/** Cabezarios y Temas en la misma fila (de bastón de caramelo en Blanca Navidad). */
@Composable
fun HomeButtons(onOpenLibraries: () -> Unit, onOpenThemes: () -> Unit, icons: Boolean = true) {
    val christmas = LocalThemeStyle.current.christmas
    Row(horizontalArrangement = Arrangement.spacedBy(if (christmas) 10.dp else 12.dp)) {
        if (christmas) {
            CandyButton("Cabezarios", onOpenLibraries, Modifier.weight(1f), leading = if (icons) ({ Icons.Books() }) else null)
            CandyButton("Temas", onOpenThemes, Modifier.weight(1f), leading = if (icons) ({ Icons.Sparkle() }) else null)
        } else {
            AccentButton("Cabezarios", onOpenLibraries, Modifier.weight(1f), leading = if (icons) ({ Icons.Books() }) else null)
            AccentButton("Temas", onOpenThemes, Modifier.weight(1f), leading = if (icons) ({ Icons.Sparkle() }) else null)
        }
    }
}

@Composable
private fun TestOption(title: String, detail: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Text(title, color = Palette.Acento, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Text(detail, color = Palette.TextoSuave)
    }
}
