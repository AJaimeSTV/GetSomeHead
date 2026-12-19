package com.ajaimestv.getsomehead.ui.components

import androidx.compose.foundation.layout.BoxScope
import com.ajaimestv.getsomehead.data.ChristmasCountdown
import com.ajaimestv.getsomehead.ui.theme.LocalThemeStyle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.remember
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
    /** Texto en lugar de "del cabezario X" (días futuros o sin palabra). */
    val note: String? = null,
    /** Tier, percentil y frecuencia (solo palabras de las que sabemos su uso). */
    val rarity: WordRarity? = null,
    /** La palabra de hoy aún sin revelar: la tapa la hoja que se arranca. */
    val hidden: Boolean = false,
    /** Fecha de la hoja (para la cuenta atrás de Navidad). */
    val date: LocalDate? = null,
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
                date = date,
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
            .background(LocalThemeStyle.current.paper),
    ) {
        MonthBand { MonthText(data.month) }
        CalendarPage(data, Modifier.weight(1f))
    }
}

/** Franja roja de arriba. El contenido es el nombre del mes (se anima aparte al cambiar de mes). */
@Composable
fun MonthBand(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val style = LocalThemeStyle.current
    if (!style.christmas) {
        Box(
            modifier
                .fillMaxWidth()
                .background(style.band)
                // Mismo alto que la franja navideña (36 + texto + 14), con el mes centrado.
                .padding(vertical = 25.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) { content() }
        return
    }
    // Blanca Navidad: espumillón con bombillas arriba y nieve acumulada abajo.
    Box(modifier.fillMaxWidth().background(style.band)) {
        Tinsel(Modifier.fillMaxWidth().height(40.dp))
        Box(
            Modifier.fillMaxWidth().padding(top = 36.dp, bottom = 14.dp, start = 20.dp, end = 20.dp),
            contentAlignment = Alignment.Center,
        ) { content() }
        androidx.compose.foundation.Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(10.dp)) { snowEdge() }
    }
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
fun CalendarPage(
    data: CalendarCardData,
    modifier: Modifier = Modifier,
    onInfo: (() -> Unit)? = null,
    /** La hoja que tapa la palabra (con su animación). Si no se da y [CalendarCardData.hidden], se pinta quieta. */
    cover: (@Composable () -> Unit)? = null,
    /** Acaba de revelarse: la etiqueta del tier aparece con un "pop" y CR7 lleva su sello. */
    justRevealed: Boolean = false,
) {
    val style = LocalThemeStyle.current
    val countdown = if (style.christmas) data.date?.let(ChristmasCountdown::textFor) else null
    BoxWithConstraints(modifier.fillMaxWidth().background(style.paper)) {
        // En hojas bajitas (móviles pequeños o letra grande del sistema) todo se reduce a la vez,
        // para que quepa; la palabra se queda con el hueco que sobre. 520 dp = hoja de un móvil normal.
        val fontScale = LocalDensity.current.fontScale
        val k = (maxHeight / (520.dp * fontScale)).coerceIn(0.62f, 1f)
        val showInfo = onInfo != null && data.hasWord
        // Abajo se deja hueco para el botón "?" cuando lo hay.
        val bottomGap = if (showInfo) 46.dp * k else 8.dp * k
        Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, bottom = bottomGap)) {
            // Número del día y día de la semana (y la cuenta atrás en Navidad)
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp * k, Alignment.CenterVertically),
            ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp * k, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(data.day.toString(), color = Palette.Tinta, fontFamily = Anton, fontSize = 56.sp * k, lineHeight = 56.sp * k)
                Text(
                    data.weekday.uppercase(),
                    color = Palette.Tinta,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 38.sp * k,
                    lineHeight = 38.sp * k,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                )
            }
            if (countdown != null) CountdownPill(countdown, k)
            }
            // "cabeza de" + la palabra + librería y tier
            Box(Modifier.fillMaxWidth().weight(2f)) {
            Column(
                Modifier.fillMaxSize().padding(top = 6.dp * k),
                horizontalAlignment = Alignment.CenterHorizontally,
                // "cabeza de" arriba y rareza/cabezario abajo, siempre en el mismo sitio y tamaño;
                // solo la palabra cambia de tamaño en el hueco de en medio (Alberto, 19/12).
                verticalArrangement = Arrangement.Top,
            ) {
                Text("cabeza de", color = Color4A, fontFamily = Inter, fontSize = 32.sp * k, lineHeight = 35.sp * k, maxLines = 1)
                // La palabra ocupa solo el hueco que dejan los demás textos, así nunca los echa fuera.
                WordText(
                    data.word,
                    // El tier Común va sin borde (decisión de Alberto).
                    data.rarity?.takeIf { data.note == null && it.tier != Tier.COMUN },
                    Modifier.weight(1f),
                )
                // Debajo de la palabra: tier y percentil, y después "del cabezario X" (Alberto, 19/12).
                if (data.note == null && data.rarity != null) {
                    Spacer(Modifier.height(8.dp * k))
                    RarityLine(data.rarity, k, justRevealed)
                }
                if (data.note != null) {
                    Spacer(Modifier.height(12.dp * k))
                    Text(
                        data.note,
                        color = Palette.TextoSuaveSobrePapel,
                        fontFamily = Inter,
                        fontSize = 18.sp * k,
                        lineHeight = 22.sp * k,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                } else if (data.libraryName.isNotEmpty()) {
                    Spacer(Modifier.height(if (data.rarity != null) 8.dp * k else 12.dp * k))
                    Text(
                        buildAnnotatedString {
                            append("del cabezario ")
                            withStyle(SpanStyle(color = style.accent, fontWeight = FontWeight.Bold)) {
                                append(data.libraryName)
                            }
                        },
                        color = Palette.TextoSuaveSobrePapel,
                        fontFamily = Inter,
                        fontSize = 18.sp * k,
                        lineHeight = 22.sp * k,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            }
        }
        if (showInfo) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp * k)
                    .size(38.dp * k)
                    .clip(CircleShape)
                    .background(style.accent)
                    .clickable(role = Role.Button, onClickLabel = "Ver qué significa") { onInfo?.invoke() }
                    .semantics { contentDescription = "Qué significa ${data.word}" },
                contentAlignment = Alignment.Center,
            ) {
                Text("?", color = style.paper, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 22.sp * k, lineHeight = 22.sp * k)
            }
        }
        // La hoja que tapa la palabra: desde la línea de puntos hasta abajo, todo el ancho (incluido el "?").
        if (cover != null || data.hidden) {
            Box(Modifier.fillMaxSize().padding(top = (maxHeight - bottomGap) / 3)) {
                if (cover != null) cover() else if (style.christmas) GiftSheet() else CoverSheet()
            }
        }
        // La línea de puntos es de la tarjeta (no de la hoja): siempre visible, por encima de la hoja,
        // y es la única separación entre la fecha y la palabra.
        val lineY = (maxHeight - bottomGap) / 3
        Canvas(Modifier.fillMaxSize()) {
            val y = lineY.toPx() - 3.dp.toPx()
            drawLine(
                Palette.Separador,
                Offset(20.dp.toPx(), y),
                Offset(size.width - 20.dp.toPx(), y),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())),
            )
        }
    }
}

/**
 * La palabra del día, lo más grande posible sin pasarse del ancho ni del alto disponibles.
 * El tamaño se recalcula cada vez que cambia el hueco (pantalla, teclado, tamaño de letra).
 * Si sabemos su tier, lleva un borde fino de su color.
 */
@Composable
fun WordText(word: String, rarity: WordRarity?, modifier: Modifier = Modifier) {
    val text = word.uppercase()
    val base = TextStyle(fontFamily = Anton, textAlign = TextAlign.Center)
    val density = LocalDensity.current
    val strokePx = with(density) { 5.dp.toPx() }
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // Con borde se deja un poco de margen para que no se corte.
        val margin = if (rarity != null) strokePx else 0f
        val maxW = constraints.maxWidth - margin
        val maxH = if (constraints.hasBoundedHeight) constraints.maxHeight - margin else Float.MAX_VALUE
        val fontSize = remember(text, maxW, maxH, density.density, density.fontScale) {
            fitFontSize(text, maxW.toFloat(), maxH.toFloat()) { size ->
                measurer.measure(text, base.copy(fontSize = size.sp, lineHeight = (size * 1.1f).sp), maxLines = 1, softWrap = false).size
            }
        }
        val style = base.copy(fontSize = fontSize.sp, lineHeight = (fontSize * 1.1f).sp)
        if (rarity != null) {
            Text(
                text,
                style = style.copy(color = Color(rarity.tier.color), drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round)),
                maxLines = 1,
                softWrap = false,
            )
        }
        Text(text, style = style.copy(color = Palette.Tinta), maxLines = 1, softWrap = false)
    }
}

/** Busca el tamaño de letra más grande (entre 18 y 140) con el que [text] cabe en el hueco. */
internal fun fitFontSize(text: String, maxW: Float, maxH: Float, measure: (Float) -> IntSize): Float {
    var lo = 18f
    var hi = 140f
    fun fits(size: Float) = measure(size).let { it.width <= maxW && it.height <= maxH }
    if (fits(hi)) return hi
    if (!fits(lo)) return lo
    repeat(10) {
        val mid = (lo + hi) / 2
        if (fits(mid)) lo = mid else hi = mid
    }
    return lo
}

/** "ÉPICA · percentil 82 · 3,4 por millón", con el color del tier (y brillo en los más altos). */
@Composable
fun RarityLine(rarity: WordRarity, k: Float = 1f, justRevealed: Boolean = false) {
    val color = Color(rarity.tier.color)
    val textOnPill = if (color.luminance() > 0.45f) Palette.Tinta else Palette.Blanco
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp * k)) {
        // Al revelar, la etiqueta aparece con un pequeño "pop".
        val pop = remember(justRevealed) { Animatable(if (justRevealed) 0f else 1f) }
        LaunchedEffect(justRevealed) {
            if (justRevealed) pop.animateTo(1f, tween(400, easing = CubicBezierEasing(0.2f, 1.6f, 0.4f, 1f)))
        }
        Box {
            Text(
                rarity.displayLabel.uppercase(),
                color = textOnPill,
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp * k,
                lineHeight = 16.sp * k,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                    .clip(RoundedCornerShape(10.dp))
                    .background(color)
                    .padding(horizontal = 8.dp * k, vertical = 3.dp * k),
            )
            // CR7: sello ¡SIUUU! pegado a la derecha de la etiqueta, sin moverla del centro.
            if (justRevealed && rarity.tier == Tier.CR7) {
                SiuStamp(
                    k,
                    Modifier
                        .align(Alignment.CenterEnd)
                        .layout { measurable, _ ->
                            val placeable = measurable.measure(Constraints())
                            layout(0, 0) { placeable.place(8.dp.roundToPx(), -placeable.height / 2) }
                        },
                )
            }
        }
        if (rarity.percentile != null && rarity.perMillion != null) {
            Text(
                "percentil ${rarity.percentile} · ${formatPerMillion(rarity.perMillion)} por millón",
                color = Palette.TextoSuaveSobrePapel,
                fontFamily = Inter,
                fontSize = 14.sp * k,
                lineHeight = 17.sp * k,
                maxLines = 1,
            )
        }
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
