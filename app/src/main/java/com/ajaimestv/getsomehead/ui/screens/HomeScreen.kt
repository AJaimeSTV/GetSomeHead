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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ajaimestv.getsomehead.data.AppState
import com.ajaimestv.getsomehead.data.WordOfTheDay
import com.ajaimestv.getsomehead.ui.components.AccentButton
import com.ajaimestv.getsomehead.ui.components.FlippingCalendar
import com.ajaimestv.getsomehead.ui.components.Icons
import com.ajaimestv.getsomehead.ui.components.Logo
import com.ajaimestv.getsomehead.ui.theme.Palette
import java.time.LocalDate

/** Pantalla principal: título, hoja de calendario con la palabra del día y botón Librerías. */
@Composable
fun HomeScreen(state: AppState, onOpenLibraries: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Fondo)
            .safeDrawingPadding()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            Logo(width = maxWidth)
        }
        Spacer(Modifier.height(28.dp))
        FlippingCalendar(
            state = state,
            today = state.today?.date?.let(LocalDate::parse) ?: WordOfTheDay.todayInMadrid(),
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
        Spacer(Modifier.height(14.dp))
        AccentButton("Librerías", onOpenLibraries, leading = { Icons.Books() })
    }
}
