package com.ajaimestv.getsomehead.ui.components

import com.ajaimestv.getsomehead.data.Tier
import androidx.compose.runtime.LaunchedEffect
import com.ajaimestv.getsomehead.data.DailyWord
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajaimestv.getsomehead.data.AppState
import com.ajaimestv.getsomehead.data.CalendarNav
import com.ajaimestv.getsomehead.data.WordRarity
import com.ajaimestv.getsomehead.ui.theme.Inter
import com.ajaimestv.getsomehead.ui.theme.Palette
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs

/** Cuántas hojas se pasan como mucho al volver a hoy. */
private const val MaxRealPages = 12L

/** Un paso de hoja en curso: de qué día a qué día, y si va hacia delante. */
private data class Flip(val from: LocalDate, val to: LocalDate, val forward: Boolean)

/**
 * La hoja de calendario de la pantalla principal, que se puede mover:
 * - Deslizar hacia arriba: día siguiente. Hacia abajo: día anterior (animación de pasar hoja).
 * - Deslizar a la izquierda: mes siguiente. A la derecha: mes anterior, mismo día
 *   (o el último del mes si ese día no existe). El nombre del mes sale y entra deslizándose.
 * - Solo se puede ver el año actual, del 1 de enero hasta hoy: ni el futuro ni años anteriores.
 */
@Composable
fun FlippingCalendar(
    state: AppState,
    today: LocalDate,
    modifier: Modifier = Modifier,
    rarityOf: (DailyWord) -> WordRarity? = { null },
    onInfo: ((String) -> Unit)? = null,
    /** La palabra de hoy aún no se ha revelado: la tapa la hoja que se arranca. */
    hideToday: Boolean = false,
    onRevealed: (LocalDate) -> Unit = {},
    /** Avisa del día que se está mirando (para las opciones de prueba). */
    onShownChange: (LocalDate) -> Unit = {},
) {
    // Día cuya hoja se acaba de arrancar (para el "pop" de la etiqueta, el sello y el confeti).
    var justRevealed by remember { mutableStateOf<LocalDate?>(null) }
    fun dataFor(date: LocalDate): CalendarCardData {
        val daily = state.wordOn(date.toString())
        val covered = (hideToday && date == today) || date.toString() in state.coveredDates
        return CalendarCardData.forDate(date, daily, today)
            .copy(rarity = daily?.let(rarityOf), hidden = covered && daily != null)
    }
    val revealedTier = justRevealed?.let { state.wordOn(it.toString()) }?.let(rarityOf)?.tier
    val shake = remember { Animatable(0f) }
    LaunchedEffect(justRevealed) {
        if (justRevealed != null && revealedTier != null && revealedTier >= Tier.LEGENDARIO) {
            repeat(2) {
                shake.animateTo(-8f, tween(40))
                shake.animateTo(8f, tween(80))
                shake.animateTo(0f, tween(40))
            }
        }
    }
    var shownText by rememberSaveable { mutableStateOf(today.toString()) }
    val shown = LocalDate.parse(shownText)
    LaunchedEffect(shownText) { onShownChange(shown) }
    var flip by remember { mutableStateOf<Flip?>(null) }
    var monthDirection by remember { mutableIntStateOf(1) }
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Al cambiar de día a medianoche, si estabas viendo "hoy", pasa al nuevo hoy.
    var lastToday by rememberSaveable { mutableStateOf(today.toString()) }
    LaunchedEffect(today) {
        if (shownText == lastToday || !CalendarNav.inRange(shown, today)) shownText = today.toString()
        lastToday = today.toString()
    }

    // Los gestos se instalan una sola vez, así que estas funciones leen siempre el estado
    // del momento (día mostrado y hoy actuales), no el de cuando se dibujó la pantalla.
    val currentToday by rememberUpdatedState(today)
    var flipJob by remember { mutableStateOf<Job?>(null) }

    fun changeDay(delta: Long) {
        val now = currentToday
        val from = LocalDate.parse(shownText)
        val target = CalendarNav.day(from, delta, now) ?: return
        // Si aún se está pasando una hoja, se termina de golpe y empieza la siguiente.
        flipJob?.cancel()
        flip = Flip(from, target, forward = delta > 0)
        // Si al pasar hoja cambia el mes (del 31 al 1 o al revés), el mes se desliza
        // igual que al cambiar de mes con el dedo.
        monthDirection = if (delta > 0) 1 else -1
        shownText = target.toString()
        flipJob = scope.launch {
            try {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
            } finally {
                if (flipJob == coroutineContext[Job]) flip = null
            }
        }
    }

    fun changeMonth(delta: Long) {
        val from = LocalDate.parse(shownText)
        val target = CalendarNav.month(from, delta, currentToday) ?: return
        flipJob?.cancel()
        flip = null
        monthDirection = if (delta > 0) 1 else -1
        shownText = target.toString()
    }

    val reduceMotion = rememberReduceMotion()

    /**
     * Volver a hoy: las hojas pasan rápido una tras otra hasta llegar a hoy (Alberto, 19/12).
     * Hasta [MaxRealPages] días se pasan todas las hojas de verdad; si hay más, se pasan
     * [MaxRealPages] hojas repartidas por el camino (cada una es un día real) y la última, hoy.
     */
    fun goToday() {
        val from = LocalDate.parse(shownText)
        val now = currentToday
        flipJob?.cancel()
        flip = null
        monthDirection = if (now.isAfter(from)) 1 else -1
        val days = java.time.temporal.ChronoUnit.DAYS.between(from, now)
        if (reduceMotion || days <= 0L) {
            shownText = now.toString()
            return
        }
        val steps: List<LocalDate> = if (days <= MaxRealPages) {
            (1..days).map { from.plusDays(it) }
        } else {
            (1..MaxRealPages).map { i -> from.plusDays(Math.round(days.toDouble() * i / MaxRealPages)) }.distinct()
        }
        // Cada hoja más rápida cuantas más hay; la última se posa más despacio.
        val fast = (700 / steps.size).coerceIn(55, 180)
        flipJob = scope.launch {
            var prev = from
            try {
                for ((i, date) in steps.withIndex()) {
                    val last = i == steps.lastIndex
                    flip = Flip(prev, date, forward = true)
                    shownText = date.toString()
                    progress.snapTo(0f)
                    progress.animateTo(
                        1f,
                        tween(durationMillis = if (last) 280 else fast, easing = if (last) FastOutSlowInEasing else LinearEasing),
                    )
                    prev = date
                }
            } finally {
                if (flipJob == coroutineContext[Job]) flip = null
            }
        }
    }

    val swipeThreshold = with(LocalDensity.current) { 48.dp.toPx() }

    Box(modifier.graphicsLayer { translationX = shake.value * density }) {
    Column(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(com.ajaimestv.getsomehead.ui.theme.LocalThemeStyle.current.paper)
            // Que el gesto de "atrás" de Android no se coma los deslizamientos laterales.
            .systemGestureExclusion()
            .pointerInput(Unit) {
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = { dx = 0f; dy = 0f },
                    onDrag = { change, amount ->
                        change.consume()
                        dx += amount.x
                        dy += amount.y
                    },
                    onDragEnd = {
                        if (abs(dy) > abs(dx) && abs(dy) > swipeThreshold) {
                            changeDay(if (dy < 0) 1 else -1)
                        } else if (abs(dx) > swipeThreshold) {
                            changeMonth(if (dx < 0) 1 else -1)
                        }
                    },
                )
            }
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Día siguiente") { changeDay(1); true },
                    CustomAccessibilityAction("Día anterior") { changeDay(-1); true },
                    CustomAccessibilityAction("Mes siguiente") { changeMonth(1); true },
                    CustomAccessibilityAction("Mes anterior") { changeMonth(-1); true },
                )
            },
    ) {
        MonthBand {
            AnimatedContent(
                targetState = CalendarCardData.monthName(shown) + " " + shown.year,
                transitionSpec = {
                    val dir = monthDirection
                    slideInHorizontally(tween(350)) { width -> dir * width } togetherWith
                        slideOutHorizontally(tween(350)) { width -> -dir * width }
                },
                label = "mes",
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) { key ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { MonthText(key.substringBefore(" ")) }
            }
            if (shown != today) {
                // Encima de la franja, sin cambiar su alto (Alberto, 19/12).
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Palette.Blanco)
                            .clickable(role = Role.Button, onClickLabel = "Volver a hoy") { goToday() }
                            .semantics { contentDescription = "Volver a hoy" },
                        contentAlignment = Alignment.Center,
                    ) { Icons.ReturnArrow() }
                }
            }
        }

        val pageModifier = Modifier.weight(1f)
        val current = flip
        if (current != null) {
            FlipPages(
                from = dataFor(current.from),
                to = dataFor(current.to),
                forward = current.forward,
                progress = progress.value,
                modifier = pageModifier,
                showInfo = onInfo != null,
            )
        } else {
            Crossfade(targetState = shown, animationSpec = tween(300), modifier = pageModifier, label = "dia") { date ->
                val data = dataFor(date)
                CalendarPage(
                    data,
                    Modifier.fillMaxSize(),
                    onInfo = onInfo?.let { info -> { info(data.word) } },
                    cover = if (data.hidden) ({
                        val reveal = rememberRevealState(date.toString() + data.word)
                        TearOffCover(reveal, data.rarity?.tier) { justRevealed = date; onRevealed(date) }
                    }) else null,
                    justRevealed = justRevealed == date,
                )
            }
        }
    }
    if (justRevealed != null && shown == justRevealed) RevealCelebration(revealedTier)
    }
}

/**
 * Dos hojas a la vez, a mitad de pasar. Hacia delante, la hoja de [from] se levanta
 * girando sobre su borde de arriba y deja ver [to] debajo. Hacia atrás, la hoja de [to]
 * baja y se posa encima de [from].
 */
@Composable
fun FlipPages(
    from: CalendarCardData,
    to: CalendarCardData,
    forward: Boolean,
    progress: Float,
    modifier: Modifier = Modifier,
    showInfo: Boolean = false,
) {
    // Las hojas que se pasan se dibujan igual que la hoja quieta (con el hueco del botón "?"),
    // para que la palabra no cambie de tamaño al terminar de pasar la hoja.
    val info: (() -> Unit)? = if (showInfo) ({}) else null
    val under = if (forward) to else from
    val over = if (forward) from else to
    // Ángulo de la hoja que se mueve: 0 = plana, 100 = ya se ha ido hacia arriba (hacia el fondo).
    val angle = if (forward) 100f * progress else 100f * (1f - progress)
    Box(modifier.fillMaxWidth()) {
        CalendarPage(under, Modifier.fillMaxSize(), onInfo = info)
        // Sombra sobre la hoja de debajo mientras la otra la tapa.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.22f * (1f - angle / 100f))),
        )
        CalendarPage(
            over,
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    rotationX = -angle
                    cameraDistance = 14f * density
                    alpha = if (angle > 88f) 0f else 1f
                },
            onInfo = info,
        )
    }
}
