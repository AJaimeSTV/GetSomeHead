package com.ajaimestv.getsomehead.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajaimestv.getsomehead.data.Tier
import com.ajaimestv.getsomehead.ui.theme.Anton
import com.ajaimestv.getsomehead.ui.theme.Inter
import com.ajaimestv.getsomehead.ui.theme.Palette
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Fases del revelado "arrancar la hoja" (boceto "Revelado de la palabra del día"). */
enum class RevealPhase { HIDDEN, TENSION, FALLING, REVEALED }

/** Cuanto más rara la palabra, más se hace esperar la hoja antes de soltarse. */
private fun waitFactor(tier: Tier?): Float = when (tier) {
    Tier.RARA -> 1.15f
    Tier.EPICA -> 1.3f
    Tier.MITICO -> 1.5f
    Tier.LEGENDARIO -> 1.8f
    Tier.CR7 -> 2.3f
    else -> 1f
}

class RevealState(initial: RevealPhase = RevealPhase.HIDDEN) {
    var phase by mutableStateOf(initial)
        internal set
}

@Composable
fun rememberRevealState(key: Any?, initial: RevealPhase = RevealPhase.HIDDEN): RevealState =
    remember(key) { RevealState(initial) }

private val CoverPaper = Color(0xFFE6DFD0)
private val CoverDash = Color(0xFFB0A795)
private val CoverText = Color(0xFF4F4A40)
private val FallEasing = CubicBezierEasing(0.5f, 0f, 0.9f, 0.4f)

/**
 * La hoja que tapa la palabra. Al pulsarla tiembla (más rato cuanto más rara es la palabra),
 * se suelta y cae, y deja ver la palabra. Tema Clásico.
 */
@Composable
fun TearOffCover(state: RevealState, tier: Tier?, onRevealed: () -> Unit = {}) {
    if (state.phase == RevealPhase.REVEALED) return
    val scope = rememberCoroutineScope()
    val wiggle = remember { Animatable(0f) }
    val fall = remember { Animatable(0f) }
    var job by remember { mutableStateOf<Job?>(null) }
    val fallDistance = with(LocalDensity.current) { 520.dp.toPx() }
    val fallSide = with(LocalDensity.current) { 40.dp.toPx() }

    fun start() {
        if (state.phase != RevealPhase.HIDDEN) return
        state.phase = RevealPhase.TENSION
        job = scope.launch {
            val wait = (1000 * waitFactor(tier)).toLong()
            val wiggling = launch {
                while (true) {
                    wiggle.animateTo(-2f, tween(40, easing = LinearEasing))
                    wiggle.animateTo(2f, tween(80, easing = LinearEasing))
                    wiggle.animateTo(0f, tween(40, easing = LinearEasing))
                }
            }
            delay(wait)
            wiggling.cancel()
            wiggle.snapTo(0f)
            state.phase = RevealPhase.FALLING
            fall.animateTo(1f, tween(750, easing = FallEasing))
            state.phase = RevealPhase.REVEALED
            onRevealed()
        }
    }

    Column(
        Modifier
            // La hoja ocupa todo el ancho de la tarjeta (fuera del margen de los textos) y hasta abajo.
            .layout { measurable, constraints ->
                val side = 20.dp.roundToPx()
                val bottom = 8.dp.roundToPx()
                val w = constraints.maxWidth + 2 * side
                val h = constraints.maxHeight + bottom
                val placeable = measurable.measure(Constraints.fixed(w, h))
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-side, 0) }
            }
            .graphicsLayer {
                val f = fall.value
                transformOrigin = TransformOrigin(0.06f, 0f)
                // Primero gira un poco colgando de una esquina y luego cae girando.
                rotationZ = wiggle.value + if (f < 0.3f) 14f * (f / 0.3f) else 14f + 26f * ((f - 0.3f) / 0.7f)
                translationX = fallSide * f
                translationY = fallDistance * f
                alpha = 1f - f
            }
            .background(CoverPaper)
            .drawBehind {
                drawRect(Color.Black.copy(alpha = 0.08f), topLeft = Offset(0f, -4.dp.toPx()), size = Size(size.width, 4.dp.toPx()))
                drawLine(
                    CoverDash, Offset(0f, 2.dp.toPx()), Offset(size.width, 2.dp.toPx()), strokeWidth = 4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
                )
            }
            .clickable(role = Role.Button, onClickLabel = "Arrancar la hoja para ver la palabra") { start() }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("cabeza de…", color = CoverText, fontFamily = Inter, fontSize = 30.sp, lineHeight = 34.sp)
        Text("PULSA PARA ARRANCAR", color = Palette.Tinta, fontFamily = Anton, fontSize = 34.sp, lineHeight = 38.sp, textAlign = TextAlign.Center)
        Text("la hoja de hoy esconde tu palabra", color = CoverText, fontFamily = Inter, fontSize = 15.sp, textAlign = TextAlign.Center)
    }
}

/** Confeti para las palabras Legendarias y CR7, y el sello ¡SIUUU! para CR7. Se pinta una vez y acaba. */
@Composable
fun RevealCelebration(tier: Tier?, modifier: Modifier = Modifier) {
    if (tier == null || tier < Tier.LEGENDARIO) return
    val progress = remember { Animatable(0f) }
    val stamp = remember { Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        launch { progress.animateTo(1f, tween(1800)) }
        if (tier == Tier.CR7) {
            delay(350)
            stamp.animateTo(1f, tween(600, easing = CubicBezierEasing(0.2f, 1.5f, 0.4f, 1f)))
        }
    }
    val colors = listOf(Color(tier.color), Palette.Acento, Palette.Tinta, Color(tier.color))
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val p = progress.value
            if (p >= 1f) return@Canvas
            repeat(30) { k ->
                val start = ((k * 53) % 500) / 1800f
                val t = ((p - start) / (1f - start)).coerceIn(0f, 1f)
                if (t <= 0f) return@repeat
                val x = size.width * ((k * 37) % 100) / 100f + (((k * 71) % 160) - 80).dp.toPx() * t
                val y = -20.dp.toPx() + (size.height + 40.dp.toPx()) * t * t
                rotate(((k * 97) % 720 - 360) * t, Offset(x, y)) {
                    drawRect(
                        colors[k % 4].copy(alpha = 1f - 0.8f * t),
                        topLeft = Offset(x - 4.dp.toPx(), y - 7.dp.toPx()),
                        size = Size(8.dp.toPx(), 14.dp.toPx()),
                    )
                }
            }
        }
        if (tier == Tier.CR7 && stamp.value > 0f) {
            Text(
                "¡SIUUU!",
                color = Palette.Acento,
                fontFamily = Anton,
                fontSize = 30.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer {
                        val s = stamp.value
                        scaleX = 3f - 2f * s
                        scaleY = 3f - 2f * s
                        rotationZ = -10f
                        alpha = s.coerceIn(0f, 1f)
                    }
                    .background(Palette.Papel, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp),
            )
        }
    }
}
