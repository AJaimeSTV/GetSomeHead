package com.ajaimestv.getsomehead.ui.screens

import androidx.compose.ui.platform.LocalConfiguration
import com.ajaimestv.getsomehead.ui.components.Icons
import com.ajaimestv.getsomehead.ui.components.RoundIconButton
import com.ajaimestv.getsomehead.ui.components.Logo
import com.ajaimestv.getsomehead.ui.components.SnowField
import com.ajaimestv.getsomehead.ui.theme.ThemeStyles
import com.ajaimestv.getsomehead.ui.theme.LocalThemeStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajaimestv.getsomehead.data.AppTheme
import com.ajaimestv.getsomehead.data.DailyWord
import com.ajaimestv.getsomehead.data.WordRarity
import com.ajaimestv.getsomehead.data.WordOfTheDay
import com.ajaimestv.getsomehead.ui.components.AccentButton
import com.ajaimestv.getsomehead.ui.components.CalendarCardData
import com.ajaimestv.getsomehead.ui.components.CalendarPage
import com.ajaimestv.getsomehead.ui.components.MonthBand
import com.ajaimestv.getsomehead.ui.components.MonthText
import com.ajaimestv.getsomehead.ui.components.RevealCelebration
import com.ajaimestv.getsomehead.ui.components.RevealPhase
import com.ajaimestv.getsomehead.ui.components.ScreenHeader
import com.ajaimestv.getsomehead.ui.components.TearOffCover
import com.ajaimestv.getsomehead.ui.components.rememberRevealState
import com.ajaimestv.getsomehead.ui.theme.Inter
import com.ajaimestv.getsomehead.ui.theme.Palette

/**
 * Vista previa de un tema: la hoja de hoy tapada, como se ve antes de revelar. Al pulsarla se ve el
 * revelado con una palabra al azar del cabezario elegido (no cambia la palabra del día).
 */
@Composable
fun ThemePreviewScreen(
    theme: AppTheme,
    sample: DailyWord?,
    rarity: WordRarity?,
    selected: Boolean,
    onBack: () -> Unit,
    onAnotherWord: () -> Unit,
    onUse: () -> Unit,
    initialPhase: RevealPhase = RevealPhase.HIDDEN,
) {
    if (theme.ready) {
        CompositionLocalProvider(LocalThemeStyle provides ThemeStyles.of(theme.id)) {
            ThemedPreview(theme, sample, rarity, selected, onBack, onAnotherWord, onUse, initialPhase)
        }
        return
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Fondo)
            .safeDrawingPadding()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
    ) {
        ScreenHeader(onBack)
        Spacer(Modifier.height(14.dp))
        Text(theme.name, color = Palette.Papel, fontFamily = Inter, fontSize = 22.sp, lineHeight = 26.sp)
        Spacer(Modifier.height(12.dp))
        run {
            // Aún sin programar: se enseña el boceto.
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Image(
                    painterResource(theme.preview),
                    contentDescription = "Boceto del tema ${theme.name}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Este tema aún se está diseñando. Cuando esté listo podrás probar aquí su revelado.",
                color = Palette.TextoSuave, fontFamily = Inter, fontSize = 15.sp, lineHeight = 20.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ThemedPreview(
    theme: AppTheme,
    sample: DailyWord?,
    rarity: WordRarity?,
    selected: Boolean,
    onBack: () -> Unit,
    onAnotherWord: () -> Unit,
    onUse: () -> Unit,
    initialPhase: RevealPhase,
) {
    val style = LocalThemeStyle.current
    val reveal = rememberRevealState(sample, initialPhase)
    val today = sample?.date?.let(java.time.LocalDate::parse) ?: WordOfTheDay.todayInMadrid()
    val data = CalendarCardData.from(sample, today).copy(rarity = rarity)
    val revealed = reveal.phase == RevealPhase.REVEALED
    Box(Modifier.fillMaxSize().background(style.background)) {
        if (style.christmas) SnowField()
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton("Volver", onBack) { Icons.Back() }
                Text("Probando: ${theme.name}", color = Palette.Papel, fontFamily = Inter, fontSize = 17.sp, maxLines = 1)
            }
            Spacer(Modifier.height(16.dp))
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                Logo(width = minOf(maxWidth, LocalConfiguration.current.screenHeightDp.dp * 0.42f))
            }
            Spacer(Modifier.height(20.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(style.paper)) {
                    MonthBand { MonthText(data.month) }
                    CalendarPage(
                        data,
                        Modifier.weight(1f),
                        cover = { TearOffCover(reveal, rarity?.tier) },
                        justRevealed = revealed,
                    )
                }
                if (revealed) RevealCelebration(rarity?.tier)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AccentButton("Otra palabra", onAnotherWord, Modifier.weight(1f))
                AccentButton(if (selected) "En uso" else "Usar tema", onUse, Modifier.weight(1f), enabled = !selected)
            }
        }
    }
}
