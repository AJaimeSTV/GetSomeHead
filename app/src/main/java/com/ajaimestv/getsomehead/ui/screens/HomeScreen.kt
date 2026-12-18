package com.ajaimestv.getsomehead.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
    onFillPastDays: () -> Unit = {},
    rarity: Map<String, WordRarity> = emptyMap(),
    onInfo: ((String) -> Unit)? = null,
) {
    // Opción escondida para pruebas: mantener pulsado el título.
    var askFill by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Fondo)
            .safeDrawingPadding()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures(onLongPress = { askFill = true }) },
        ) {
            Logo(width = maxWidth)
        }
        Spacer(Modifier.height(28.dp))
        FlippingCalendar(
            state = state,
            today = state.today?.date?.let(LocalDate::parse) ?: WordOfTheDay.todayInMadrid(),
            modifier = Modifier.fillMaxWidth().weight(1f),
            rarityOf = { rarity[it.lowercase()] },
            onInfo = onInfo,
        )
        Spacer(Modifier.height(14.dp))
        AccentButton("Librerías", onOpenLibraries, leading = { Icons.Books() })
    }

    if (askFill) {
        AlertDialog(
            onDismissRequest = { askFill = false },
            title = { Text("Rellenar días de prueba") },
            text = { Text("Se elegirá una palabra para cada día de este año que aún no la tenga, desde el 1 de enero. Es solo para probar el calendario.") },
            confirmButton = {
                TextButton(onClick = { askFill = false; onFillPastDays() }) { Text("Rellenar", color = Palette.Acento) }
            },
            dismissButton = {
                TextButton(onClick = { askFill = false }) { Text("Cancelar", color = Palette.Papel) }
            },
            containerColor = Palette.Superficie,
            titleContentColor = Palette.Papel,
            textContentColor = Palette.TextoSuave,
        )
    }
}
