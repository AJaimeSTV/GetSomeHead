package com.ajaimestv.getsomehead.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.ajaimestv.getsomehead.data.Tier
import com.ajaimestv.getsomehead.data.WordRarity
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
    /** Tier, percentil y frecuencia (solo palabras de las que sabemos su uso). */
    val rarity: WordRarity? = null,
) {
    /** ¿Es una palabra de verdad (no un día futuro o vacío)? */
    val hasWord: Boolean get() = note == null && word != "…" && word.isNotBlank()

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
fun CalendarPage(data: CalendarCardData, modifier: Modifier = Modifier, onInfo: (() -> Unit)? = null) {
    Box(modifier.fillMaxWidth().background(Palette.Papel)) {
        // Abajo se deja hueco para el botón "?" cuando lo hay.
        val bottomGap = if (onInfo != null && data.hasWord) 44.dp else 0.dp
        Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, bottom = bottomGap)) {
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
                WordText(data.word, data.rarity.takeIf { data.note == null })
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
                if (data.note == null && data.rarity != null) {
                    Spacer(Modifier.height(10.dp))
                    RarityLine(data.rarity)
                }
            }
        }
        if (onInfo != null && data.hasWord) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Palette.Tinta)
                    .clickable(role = Role.Button, onClickLabel = "Ver qué significa") { onInfo() }
                    .semantics { contentDescription = "Qué significa ${data.word}" },
                contentAlignment = Alignment.Center,
            ) {
                Text("?", color = Palette.Papel, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 22.sp)
            }
        }
    }
}

/**
 * La palabra del día, ajustada al ancho. Si sabemos su tier, lleva un borde de su color
 * y un brillo alrededor (más fuerte cuanto más rara; animado en Legendario y CR7 EL BICHO).
 */
@Composable
fun WordText(word: String, rarity: WordRarity?) {
    val autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 140.sp, stepSize = 2.sp)
    val base = TextStyle(fontFamily = Anton, textAlign = TextAlign.Center)
    val text = word.uppercase()
    // Hueco a los lados para que quepan el borde y el brillo.
    val side = if (rarity != null) 6.dp else 0.dp
    Box(Modifier.fillMaxWidth().padding(horizontal = side), contentAlignment = Alignment.Center) {
        if (rarity != null) {
            val color = Color(rarity.tier.color)
            val strength = glowStrength(rarity)
            val stroke = with(LocalDensity.current) { 7.dp.toPx() }
            val blur = with(LocalDensity.current) { 18.dp.toPx() }
            BasicText(
                text,
                modifier = Modifier.fillMaxWidth(),
                style = base.copy(
                    color = color,
                    drawStyle = Stroke(width = stroke, join = StrokeJoin.Round),
                    shadow = Shadow(color.copy(alpha = strength), Offset.Zero, blur * strength.coerceAtLeast(0.3f)),
                ),
                maxLines = 1,
                softWrap = false,
                autoSize = autoSize,
            )
        }
        BasicText(
            text,
            modifier = Modifier.fillMaxWidth(),
            style = base.copy(color = Palette.Tinta),
            maxLines = 1,
            softWrap = false,
            autoSize = autoSize,
        )
    }
}

/** Intensidad del brillo según el tier: de nada (Común) a máximo (CR7 EL BICHO), con latido en los dos últimos. */
@Composable
private fun glowStrength(rarity: WordRarity): Float {
    val base = when (rarity.tier) {
        Tier.COMUN -> 0f
        Tier.POCO_COMUN -> 0.35f
        Tier.RARA -> 0.5f
        Tier.EPICA -> 0.65f
        Tier.MITICO -> 0.85f
        Tier.LEGENDARIO, Tier.CR7 -> 1f
    }
    if (!rarity.tier.animated) return base
    val t = rememberInfiniteTransition(label = "latido")
    return t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "latido").value
}

/** "ÉPICA · percentil 82 · 3,4 por millón", con el color del tier (y brillo en los más altos). */
@Composable
fun RarityLine(rarity: WordRarity) {
    val color = Color(rarity.tier.color)
    val glow = if (rarity.tier.animated) {
        val t = rememberInfiniteTransition(label = "brillo")
        t.animateFloat(0.35f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "brillo").value
    } else if (rarity.tier.shines) 0.7f else 0f
    val textOnPill = if (color.luminance() > 0.45f) Palette.Tinta else Palette.Blanco
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            rarity.tier.label.uppercase(),
            color = textOnPill,
            fontFamily = Inter,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 1.sp,
            modifier = Modifier
                .then(
                    if (glow > 0f) Modifier.shadow(10.dp * glow, RoundedCornerShape(10.dp), ambientColor = color, spotColor = color)
                    else Modifier,
                )
                .clip(RoundedCornerShape(10.dp))
                .background(color)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
        Text(
            "percentil ${rarity.percentile} · ${formatPerMillion(rarity.perMillion)} por millón",
            color = Palette.TextoSuaveSobrePapel,
            fontFamily = Inter,
            fontSize = 14.sp,
            maxLines = 1,
        )
    }
}

fun formatPerMillion(v: Double): String {
    val es = java.util.Locale.forLanguageTag("es-ES")
    return when {
        v >= 10 -> String.format(es, "%,.0f", v)
        v >= 0.1 -> String.format(es, "%.1f", v)
        else -> String.format(es, "%.2f", v)
    }
}

private val Color4A = androidx.compose.ui.graphics.Color(0xFF4A4A4A)

@Preview(widthDp = 350, heightDp = 560)
@Composable
private fun CalendarCardPreview() {
    CalendarCard(CalendarCardData("diciembre", 18, "viernes", "pepino", "General"))
}
