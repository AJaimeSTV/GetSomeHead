package com.ajaimestv.getsomehead.ui.screens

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
    onRevealed: () -> Unit = {},
    onFillPastDays: () -> Unit = {},
    onClearHistory: () -> Unit = {},
    rarity: Map<String, WordRarity> = emptyMap(),
    onInfo: ((String) -> Unit)? = null,
) {
    // Opción escondida para pruebas: mantener pulsado el título.
    var askFill by remember { mutableStateOf(false) }
    var askClear by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Fondo)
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
            onRevealed = onRevealed,
            onInfo = onInfo,
        )
        Spacer(Modifier.height(14.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // En móviles estrechos los botones van sin icono para que "Cabezarios" quepa en una línea.
            val icons = maxWidth >= 340.dp
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AccentButton("Cabezarios", onOpenLibraries, Modifier.weight(1f), leading = if (icons) ({ Icons.Books() }) else null)
                AccentButton("Temas", onOpenThemes, Modifier.weight(1f), leading = if (icons) ({ Icons.Sparkle() }) else null)
            }
        }
    }

    if (askFill) {
        AlertDialog(
            onDismissRequest = { askFill = false },
            title = { Text("Opciones de prueba") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Rellenar: elige una palabra para cada día de este año que aún no la tenga, del cabezario seleccionado.")
                    Text("Borrar: quita las palabras de todos los días, en el móvil y en tu cuenta, para empezar de cero.")
                }
            },
            confirmButton = {
                TextButton(onClick = { askFill = false; onFillPastDays() }) { Text("Rellenar", color = Palette.Acento) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { askFill = false; askClear = true }) { Text("Borrar", color = Palette.Papel) }
                    TextButton(onClick = { askFill = false }) { Text("Cancelar", color = Palette.Papel) }
                }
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
