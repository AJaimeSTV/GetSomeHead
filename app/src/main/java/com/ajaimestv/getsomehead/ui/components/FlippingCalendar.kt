package com.ajaimestv.getsomehead.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.ajaimestv.getsomehead.ui.theme.Inter
import com.ajaimestv.getsomehead.ui.theme.Palette
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs

/** Un paso de hoja en curso: de qué día a qué día, y si va hacia delante. */
private data class Flip(val from: LocalDate, val to: LocalDate, val forward: Boolean)

/**
 * La hoja de calendario de la pantalla principal, que se puede mover:
 * - Deslizar hacia arriba: día siguiente. Hacia abajo: día anterior (animación de pasar hoja).
 * - Deslizar a la izquierda: mes siguiente. A la derecha: mes anterior, mismo día
 *   (o el último del mes si ese día no existe). El nombre del mes sale y entra deslizándose.
 * - No se puede pasar de hoy: el futuro no se ve.
 */
@Composable
fun FlippingCalendar(state: AppState, today: LocalDate, modifier: Modifier = Modifier) {
    var shownText by rememberSaveable { mutableStateOf(today.toString()) }
    val shown = LocalDate.parse(shownText)
    var flip by remember { mutableStateOf<Flip?>(null) }
    var monthDirection by remember { mutableIntStateOf(1) }
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Al cambiar de día a medianoche, si estabas viendo "hoy", pasa al nuevo hoy.
    var lastToday by rememberSaveable { mutableStateOf(today.toString()) }
    LaunchedEffect(today) {
        if (shownText == lastToday) shownText = today.toString()
        lastToday = today.toString()
    }

    fun changeDay(delta: Long) {
        if (flip != null) return
        val target = shown.plusDays(delta)
        if (target.isAfter(today)) return // No se puede ver el futuro.
        flip = Flip(shown, target, forward = delta > 0)
        shownText = target.toString()
        scope.launch {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
            flip = null
        }
    }

    fun changeMonth(delta: Long) {
        if (flip != null) return
        // plusMonths ya ajusta al último día del mes si el día no existe (31 → 30, 28...).
        var target = shown.plusMonths(delta)
        // Hacia delante como mucho hasta hoy: si el mes es el actual, se queda en hoy.
        if (target.isAfter(today)) {
            if (shown.year == today.year && shown.month == today.month) return
            target = today
        }
        monthDirection = if (delta > 0) 1 else -1
        shownText = target.toString()
    }

    fun goToday() {
        if (flip != null) return
        monthDirection = if (today.isAfter(shown)) 1 else -1
        shownText = today.toString()
    }

    val swipeThreshold = with(LocalDensity.current) { 48.dp.toPx() }

    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Palette.Papel)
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
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    Text(
                        "HOY",
                        color = Palette.Acento,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Palette.Blanco)
                            .clickable(role = Role.Button, onClickLabel = "Volver a hoy") { goToday() }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        val pageModifier = Modifier.weight(1f)
        val current = flip
        if (current != null) {
            FlipPages(
                from = CalendarCardData.forDate(current.from, state.wordOn(current.from.toString()), today),
                to = CalendarCardData.forDate(current.to, state.wordOn(current.to.toString()), today),
                forward = current.forward,
                progress = progress.value,
                modifier = pageModifier,
            )
        } else {
            Crossfade(targetState = shown, animationSpec = tween(300), modifier = pageModifier, label = "dia") { date ->
                CalendarPage(CalendarCardData.forDate(date, state.wordOn(date.toString()), today), Modifier.fillMaxSize())
            }
        }
    }
}

/**
 * Dos hojas a la vez, a mitad de pasar. Hacia delante, la hoja de [from] se levanta
 * girando sobre su borde de arriba y deja ver [to] debajo. Hacia atrás, la hoja de [to]
 * baja y se posa encima de [from].
 */
@Composable
fun FlipPages(from: CalendarCardData, to: CalendarCardData, forward: Boolean, progress: Float, modifier: Modifier = Modifier) {
    val under = if (forward) to else from
    val over = if (forward) from else to
    // Ángulo de la hoja que se mueve: 0 = plana, 100 = ya se ha ido hacia arriba (hacia el fondo).
    val angle = if (forward) 100f * progress else 100f * (1f - progress)
    Box(modifier.fillMaxWidth()) {
        CalendarPage(under, Modifier.fillMaxSize())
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
        )
    }
}
