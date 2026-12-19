package com.ajaimestv.getsomehead.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajaimestv.getsomehead.ui.theme.Anton
import com.ajaimestv.getsomehead.ui.theme.Decor
import com.ajaimestv.getsomehead.ui.theme.Inter
import com.ajaimestv.getsomehead.ui.theme.Palette
import com.ajaimestv.getsomehead.ui.theme.Xmas
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Milisegundos desde que se pinta, para las animaciones sin fin (0 si están apagadas). */
@Composable
private fun decorClock(): Long {
    val reduce = rememberReduceMotion()
    val time by produceState(0L) {
        if (!Decor.animate || reduce) return@produceState
        val start = withFrameMillis { it }
        while (true) value = withFrameMillis { it } - start
    }
    return time
}

/** Nieve cayendo despacio sobre el fondo (unos 28 copos). */
@Composable
fun SnowField(modifier: Modifier = Modifier, flakes: Int = 28, slowest: Int = 8) {
    val t = decorClock()
    Canvas(modifier.fillMaxSize()) {
        val sx = size.width / 390f
        repeat(flakes) { i ->
            val s = (2 + (i * 7) % 4) * density * 0.5f + 1f
            val dur = (slowest + (i * 3) % (slowest - 1)) * 1000f
            val phase = (((t / dur) + ((i * 1.7f) % (dur / 1000f)) / (dur / 1000f)) % 1f)
            val y = -30f * density + (size.height + 60f * density) * phase
            val x = ((i * 53) % 390) * sx + 8f * density * sin(phase * PI.toFloat())
            drawCircle(Color.White.copy(alpha = 0.25f + ((i * 13) % 45) / 100f), radius = s, center = Offset(x, y))
        }
    }
}

/** Gorro de Papá Noel (dibujado en una caja de 74×58). */
fun DrawScope.santaHat() {
    val k = size.width / 74f
    val body = Path().apply {
        moveTo(6 * k, 46 * k)
        cubicTo(18 * k, 18 * k, 40 * k, 4 * k, 62 * k, 10 * k)
        cubicTo(56 * k, 22 * k, 58 * k, 34 * k, 62 * k, 44 * k)
        close()
    }
    drawPath(body, Xmas.HatRed)
    drawPath(body, Xmas.HatDark, style = Stroke(2 * k))
    drawRoundRect(Xmas.HatWhite, Offset(2 * k, 40 * k), Size(62 * k, 14 * k), androidx.compose.ui.geometry.CornerRadius(7 * k))
    drawCircle(Xmas.HatWhite, 8 * k, Offset(64 * k, 10 * k))
}

private fun sag(x: Float, width: Float): Float {
    val seg = width / 2f
    return 4f + sin(((x % seg) / seg) * PI.toFloat()) * 8f
}

/**
 * Espumillón dorado con bombillas (en la franja del mes). Las medidas son las del diseño (354 de ancho)
 * escaladas. [bulbs] = número de bombillas (0 = solo espumillón).
 */
@Composable
fun Tinsel(modifier: Modifier = Modifier, bulbs: Int = 10, animate: Boolean = true, lit: Boolean = true) {
    val t = if (animate && lit) decorClock() else 0L
    Canvas(modifier) { drawTinsel(this, bulbs, t, lit) }
}

/** [lit] = false: bombillas apagadas (grises, sin brillo ni parpadeo). */
fun drawTinsel(scope: DrawScope, bulbs: Int, timeMs: Long, lit: Boolean = true) = with(scope) {
    // En horizontal se estira a todo el ancho; el alto (bombillas, caída) no pasa del alto disponible.
    val kx = size.width / 354f
    val k = minOf(kx, size.height / 26f)
    val dw = 354f
    for (i in 0..236) {
        val x = i * 1.5f
        val y = sag(x, dw)
        val a = ((i * 137.5f) % 360f) * PI.toFloat() / 180f
        val l = 4f + (i * 7) % 5
        drawLine(
            Xmas.Golds[i % 5], Offset(x * kx, y * k), Offset(x * kx + cos(a) * l * k, (y + sin(a) * l) * k),
            strokeWidth = 1.6f * k, cap = StrokeCap.Round,
        )
    }
    if (bulbs <= 0) return@with
    val step = (dw - 36f) / (bulbs - 1).coerceAtLeast(1)
    repeat(bulbs) { i ->
        val x = 18f + i * step
        val y = sag(x, dw) + 3f
        val color = Xmas.Bulbs[i % 5]
        // Parpadeo lento: 2,4 s por ciclo, cada bombilla desfasada.
        val glow = if (timeMs == 0L) 1f else {
            val p = (((timeMs / 2400f) + i * 0.47f / 2.4f) % 1f)
            0.4f + 0.6f * (0.5f + 0.5f * cos(p * 2 * PI.toFloat()))
        }
        drawRoundRect(Color(0xFF6B6B6B), Offset(x * kx - 3 * k, y * k), Size(6 * k, 5 * k), androidx.compose.ui.geometry.CornerRadius(k))
        if (!lit) {
            drawOval(Color(0xFF4E564F), Offset(x * kx - 5.5f * k, (y + 4) * k), Size(11 * k, 16 * k))
            return@repeat
        }
        drawOval(color.copy(alpha = 0.35f * glow), Offset(x * kx - 9 * k, (y + 2) * k), Size(18 * k, 22 * k))
        drawOval(color.copy(alpha = 0.6f + 0.4f * glow), Offset(x * kx - 5.5f * k, (y + 4) * k), Size(11 * k, 16 * k))
    }
}

/** Nieve acumulada en el borde de abajo de la franja, como en el suelo. */
fun DrawScope.snowEdge(color: Color = Color.White) {
    val sx = size.width / 354f
    val sy = size.height / 14f
    val p = Path().apply {
        moveTo(0f, 14 * sy); lineTo(354 * sx, 14 * sy); lineTo(354 * sx, 9 * sy)
        val pts = listOf(
            floatArrayOf(342f, 0f, 330f, 11f, 316f, 5f), floatArrayOf(300f, -1f, 290f, 11f, 272f, 6f),
            floatArrayOf(254f, 0f, 242f, 12f, 224f, 7f), floatArrayOf(208f, 1f, 194f, 11f, 180f, 5f),
            floatArrayOf(164f, 0f, 150f, 12f, 134f, 7f), floatArrayOf(116f, 1f, 104f, 11f, 88f, 5f),
            floatArrayOf(70f, 0f, 58f, 12f, 42f, 7f), floatArrayOf(26f, 1f, 14f, 11f, 0f, 6f),
        )
        pts.forEach { c -> cubicTo(c[0] * sx, c[1] * sy, c[2] * sx, c[3] * sy, c[4] * sx, c[5] * sy) }
        close()
    }
    drawPath(p, color)
}

/** Pastilla de la cuenta atrás ("Faltan 5 días para Nochebuena"). */
@Composable
fun CountdownPill(text: String, k: Float = 1f) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Xmas.CountdownBg)
            .padding(horizontal = 12.dp * k, vertical = 6.dp * k),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp * k),
    ) {
        Canvas(Modifier.size(14.dp * k)) { drawStar(Xmas.Star) }
        Text(text, color = Xmas.CountdownText, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp * k, lineHeight = 16.sp * k, maxLines = 1)
    }
}

fun DrawScope.drawStar(color: Color) {
    val s = size.width / 24f
    val pts = listOf(12f to 2f, 14.9f to 8.6f, 22f to 9.2f, 16.6f to 13.9f, 18.2f to 20.9f, 12f to 17.2f, 5.8f to 20.9f, 7.4f to 13.9f, 2f to 9.2f, 9.1f to 8.6f)
    val p = Path().apply {
        pts.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * s, y * s) else lineTo(x * s, y * s) }
        close()
    }
    drawPath(p, color)
}

/** Papel de regalo rojo con cinta dorada en cruz y el cartel "PULSA PARA ARRANCAR" arriba. */
@Composable
fun GiftSheet(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Xmas.Gift)
            clipRect {
                // Rayas finas en diagonal (doradas y blancas)
                val step = 25.dp.toPx() / 1.4142f
                var c = -size.height
                while (c < size.width + size.height) {
                    drawLine(Color(0x47F4C85A), Offset(c, 0f), Offset(c + size.height, size.height), strokeWidth = 3.dp.toPx() / 1.4142f)
                    drawLine(Color(0x1FFFFFFF), Offset(c + size.height, 0f), Offset(c, size.height), strokeWidth = 3.dp.toPx() / 1.4142f)
                    c += step * 1.4142f
                }
            }
            // Cinta en cruz
            val rw = 28.dp.toPx()
            drawRect(Brush.horizontalGradient(Xmas.Ribbon, startX = size.width / 2 - rw / 2, endX = size.width / 2 + rw / 2), Offset(size.width / 2 - rw / 2, 0f), Size(rw, size.height))
            drawRect(Brush.verticalGradient(Xmas.Ribbon, startY = size.height / 2 - rw / 2, endY = size.height / 2 + rw / 2), Offset(0f, size.height / 2 - rw / 2), Size(size.width, rw))
        }
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp)
                .shadow(6.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFF5F1E8))
                .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("cabeza de…", color = Color(0xFF4A4A4A), fontFamily = Inter, fontSize = 16.sp, lineHeight = 20.sp)
            Text("PULSA PARA ARRANCAR", color = Palette.Tinta, fontFamily = Anton, fontSize = 28.sp, lineHeight = 31.sp, letterSpacing = 1.sp, maxLines = 1)
        }
    }
}

/** Botón de bastón de caramelo: rayas rojas y crema, con el texto sobre una etiqueta roja. */
@Composable
fun CandyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(RoundedCornerShape(20.dp))
            .drawBehind { drawCandyStripes() }
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) leading()
        Text(
            text,
            color = Palette.Blanco,
            fontFamily = Inter,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            maxLines = 1,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Xmas.Cane).padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

fun DrawScope.drawCandyStripes() {
    drawRect(Xmas.Cane)
    val red = 14.dp.toPx()
    val light = 6.dp.toPx()
    val period = (red + light) * 1.4142f
    clipRect {
        var c = -size.height
        while (c < size.width + size.height) {
            // Raya crema a -45°
            val path = Path().apply {
                moveTo(c + red * 1.4142f, 0f)
                lineTo(c + period, 0f)
                lineTo(c + period + size.height, size.height)
                lineTo(c + red * 1.4142f + size.height, size.height)
                close()
            }
            drawPath(path, Xmas.CaneLight)
            c += period
        }
    }
}

/** El gorro, inclinado a la derecha. */
@Composable
fun HatBox(width: Dp, height: Dp, modifier: Modifier = Modifier, angle: Float = 18f) {
    Canvas(modifier.size(width, height).rotate(angle)) { santaHat() }
}
