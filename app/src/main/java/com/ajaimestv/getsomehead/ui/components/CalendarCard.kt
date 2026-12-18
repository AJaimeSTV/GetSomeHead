package com.ajaimestv.getsomehead.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajaimestv.getsomehead.data.DailyWord
import com.ajaimestv.getsomehead.ui.theme.Anton
import com.ajaimestv.getsomehead.ui.theme.Inter
import com.ajaimestv.getsomehead.ui.theme.Palette
import java.time.LocalDate
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

/**
 * Lo que muestra la hoja de calendario. Es independiente de la pantalla para poder
 * reutilizarlo tal cual en el widget de Android más adelante.
 */
data class CalendarCardData(
    val month: String,
    val day: Int,
    val weekday: String,
    val word: String,
    val libraryName: String,
    /** Texto en lugar de "de la librería X" (días futuros o sin palabra). */
    val note: String? = null,
) {
    companion object {
        private val SPANISH: Locale = Locale.forLanguageTag("es-ES")

        fun from(daily: DailyWord?, fallbackDate: LocalDate): CalendarCardData {
            val date = daily?.date?.let(LocalDate::parse) ?: fallbackDate
            return CalendarCardData(
                month = date.month.getDisplayName(DateTextStyle.FULL_STANDALONE, SPANISH),
                day = date.dayOfMonth,
                weekday = date.dayOfWeek.getDisplayName(DateTextStyle.FULL_STANDALONE, SPANISH),
                word = daily?.word ?: "…",
                libraryName = daily?.libraryName ?: "",
            )
        }

        /** La hoja de un día cualquiera al pasar hojas: pasado, hoy o futuro. */
        fun forDate(date: LocalDate, daily: DailyWord?, today: LocalDate): CalendarCardData {
            val base = from(null, date)
            return when {
                daily != null -> base.copy(word = daily.word, libraryName = daily.libraryName)
                date.isAfter(today) -> base.copy(word = "?", note = "Se descubre ese día a medianoche")
                date == today -> base
                else -> base.copy(word = "—", note = "Ese día no había palabra")
            }
        }

        fun monthName(date: LocalDate): String = date.month.getDisplayName(DateTextStyle.FULL_STANDALONE, SPANISH)
    }
}

/** La hoja de calendario con la palabra del día. */
@Composable
fun CalendarCard(data: CalendarCardData, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Palette.Papel),
    ) {
        MonthBand { MonthText(data.month) }
        CalendarPage(data, Modifier.weight(1f))
    }
}

/** Franja roja de arriba. El contenido es el nombre del mes (se anima aparte al cambiar de mes). */
@Composable
fun MonthBand(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .background(Palette.Acento)
            .padding(vertical = 14.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun MonthText(month: String) {
    Text(
        month.uppercase(),
        color = Palette.Blanco,
        fontFamily = Inter,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        letterSpacing = 3.sp,
        lineHeight = 26.sp,
        maxLines = 1,
    )
}

/** La hoja de un día (todo lo que hay debajo de la franja del mes). Fondo opaco para poder pasarla. */
@Composable
fun CalendarPage(data: CalendarCardData, modifier: Modifier = Modifier) {
        Column(modifier.fillMaxWidth().background(Palette.Papel).padding(horizontal = 20.dp)) {
            // Número del día y día de la semana, con línea discontinua debajo
            Row(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .drawBehind {
                        val y = size.height - 1.dp.toPx()
                        drawLine(
                            Palette.Separador,
                            Offset(0f, y),
                            Offset(size.width, y),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())),
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(data.day.toString(), color = Palette.Tinta, fontFamily = Anton, fontSize = 56.sp, lineHeight = 56.sp)
                Text(
                    data.weekday.uppercase(),
                    color = Palette.Tinta,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 38.sp,
                    lineHeight = 38.sp,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                )
            }
            // "cabeza de" + la palabra
            Column(
                Modifier.fillMaxWidth().weight(2f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("cabeza de", color = Color4A, fontFamily = Inter, fontSize = 32.sp, lineHeight = 35.sp)
                BasicText(
                    data.word.uppercase(),
                    modifier = Modifier.fillMaxWidth(),
                    style = TextStyle(
                        color = Palette.Tinta,
                        fontFamily = Anton,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 140.sp, stepSize = 2.sp),
                )
                if (data.note != null) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        data.note,
                        color = Palette.TextoSuaveSobrePapel,
                        fontFamily = Inter,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                    )
                } else if (data.libraryName.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        buildAnnotatedString {
                            append("de la librería ")
                            withStyle(SpanStyle(color = Palette.Tinta, fontWeight = FontWeight.Bold)) {
                                append(data.libraryName)
                            }
                        },
                        color = Palette.TextoSuaveSobrePapel,
                        fontFamily = Inter,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            }
        }
}

private val Color4A = androidx.compose.ui.graphics.Color(0xFF4A4A4A)

@Preview(widthDp = 350, heightDp = 560)
@Composable
private fun CalendarCardPreview() {
    CalendarCard(CalendarCardData("diciembre", 18, "viernes", "pepino", "General"))
}
