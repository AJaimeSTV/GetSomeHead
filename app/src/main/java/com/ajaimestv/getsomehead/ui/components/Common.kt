package com.ajaimestv.getsomehead.ui.components

import com.ajaimestv.getsomehead.data.WordOfTheDay
import androidx.compose.foundation.layout.offset
import com.ajaimestv.getsomehead.ui.theme.LocalThemeStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.res.ResourcesCompat
import com.ajaimestv.getsomehead.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajaimestv.getsomehead.ui.theme.Anton
import com.ajaimestv.getsomehead.ui.theme.Inter
import com.ajaimestv.getsomehead.ui.theme.Palette

/**
 * Texto en Anton estirado para que las letras ocupen exactamente [width] × [height]
 * (de la parte de arriba de las mayúsculas a la de abajo), como en el diseño.
 * Así GET/SOME y HEAD quedan alineadas arriba y abajo.
 */
@Composable
fun StretchedText(text: String, width: Dp, height: Dp, color: Color) {
    val context = LocalContext.current
    val paint = remember(text, color) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ResourcesCompat.getFont(context, R.font.anton)
            textSize = 200f
            this.color = color.toArgb()
        }
    }
    val bounds = remember(paint) { android.graphics.Rect().also { paint.getTextBounds(text, 0, text.length, it) } }
    Canvas(Modifier.size(width, height)) {
        val sx = size.width / bounds.width()
        val sy = size.height / bounds.height()
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.apply {
                save()
                scale(sx, sy)
                drawText(text, -bounds.left.toFloat(), -bounds.top.toFloat(), paint)
                restore()
            }
        }
    }
}

/**
 * Una fila del título en Anton, a todo [width] y con su alto natural (sin deformar la letra).
 * El alto sale de la propia letra, así que si cambia el texto (el año) todo lo de debajo se recoloca solo.
 */
@Composable
fun FitWidthText(text: String, width: Dp, color: Color) {
    val context = LocalContext.current
    val paint = remember(text, color) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ResourcesCompat.getFont(context, R.font.anton)
            textSize = 200f
            this.color = color.toArgb()
        }
    }
    val bounds = remember(paint) { android.graphics.Rect().also { paint.getTextBounds(text, 0, text.length, it) } }
    val height = width * (bounds.height().toFloat() / bounds.width())
    Canvas(Modifier.size(width, height)) {
        val s = size.width / bounds.width()
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.apply {
                save()
                scale(s, s)
                drawText(text, -bounds.left.toFloat(), -bounds.top.toFloat(), paint)
                restore()
            }
        }
    }
}

/** Alto del título para un ancho dado (CABEZA + hueco + LENDARIO y el año), para que quepa en pantallas bajas. */
const val LogoHeightRatio = 0.49f

/**
 * Título CABEZA (rojo) / LENDARIO + año (crema), cada fila a todo el ancho (Alberto, 19/12: "Cabezalendario").
 * El año es el actual de Madrid. [width] es el ancho total.
 */
@Composable
fun Logo(width: Dp, modifier: Modifier = Modifier, year: Int = WordOfTheDay.todayInMadrid().year) {
    val style = LocalThemeStyle.current
    val context = LocalContext.current
    // Proporciones de CABEZA y de su C, para poner el gorro encima de la C sea cual sea el tamaño.
    val metrics = remember {
        val paint = android.graphics.Paint().apply { typeface = ResourcesCompat.getFont(context, R.font.anton); textSize = 200f }
        val all = android.graphics.Rect().also { paint.getTextBounds("CABEZA", 0, 6, it) }
        val c = android.graphics.Rect().also { paint.getTextBounds("C", 0, 1, it) }
        Pair(all.height().toFloat() / all.width(), (c.right - all.left).toFloat() / all.width())
    }
    val rowH = width * metrics.first
    val cW = width * metrics.second
    Column(
        modifier.semantics { contentDescription = "Cabezalendario $year" },
        verticalArrangement = Arrangement.spacedBy(width * 0.017f),
    ) {
        Box {
            FitWidthText("CABEZA", width, style.head)
            // Blanca Navidad: gorro de Papá Noel sobre la C, inclinado a la derecha.
            if (style.christmas) {
                val hatW = cW * 1.25f
                HatBox(
                    hatW, hatW * 0.8f,
                    Modifier.offset(x = cW * 0.5f - hatW * 0.45f, y = -rowH * 0.3f),
                )
            }
        }
        FitWidthText("LENDARIO$year", width, Palette.Papel)
    }
}

/** Botón ancho de color rojo (Librerías, Crear librería, Guardar...). */
@Composable
fun AccentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (enabled) Palette.Acento else Palette.Borde)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Box(Modifier.width(10.dp))
        }
        Text(
            text,
            color = if (enabled) Palette.Blanco else Palette.TextoSuave,
            fontFamily = Inter,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
        )
    }
}

/** Botón redondo con borde, para iconos (volver, editar). */
@Composable
fun RoundIconButton(
    description: String,
    onClick: () -> Unit,
    size: Dp = 48.dp,
    background: Color = Palette.Superficie,
    icon: @Composable () -> Unit,
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(BorderStroke(1.dp, Palette.Borde), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { icon() }
}

/** Iconos sencillos dibujados con líneas (como los del diseño). */
object Icons {
    @Composable
    fun Back(color: Color = Palette.Papel, size: Dp = 22.dp) = LineIcon(size, color, 2.2f) {
        moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f)
    }

    @Composable
    fun Books(color: Color = Palette.Blanco, size: Dp = 22.dp) = LineIcon(size, color, 2.2f) {
        moveTo(4f, 5f); lineTo(10f, 5f); lineTo(10f, 19f); lineTo(4f, 19f); close()
        moveTo(14f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(14f, 19f); close()
    }

    @Composable
    fun Sparkle(color: Color = Palette.Blanco, size: Dp = 22.dp) = LineIcon(size, color, 2.2f) {
        moveTo(12f, 3f)
        cubicTo(12.8f, 8.5f, 15.5f, 11.2f, 21f, 12f)
        cubicTo(15.5f, 12.8f, 12.8f, 15.5f, 12f, 21f)
        cubicTo(11.2f, 15.5f, 8.5f, 12.8f, 3f, 12f)
        cubicTo(8.5f, 11.2f, 11.2f, 8.5f, 12f, 3f)
        close()
    }

    @Composable
    fun Pencil(color: Color = Palette.Papel, size: Dp = 20.dp) = LineIcon(size, color, 2f) {
        moveTo(4f, 20f); lineTo(8f, 20f); lineTo(19f, 9f)
        cubicTo(20.1f, 7.9f, 20.1f, 6.1f, 19f, 5f)
        cubicTo(17.9f, 3.9f, 16.1f, 3.9f, 15f, 5f)
        lineTo(4f, 16f); close()
        moveTo(13.5f, 6.5f); lineTo(17.5f, 10.5f)
    }

    @Composable
    fun Plus(color: Color = Palette.Blanco, size: Dp = 24.dp) = LineIcon(size, color, 2.6f) {
        moveTo(12f, 5f); lineTo(12f, 19f); moveTo(5f, 12f); lineTo(19f, 12f)
    }

    @Composable
    fun Close(color: Color = Palette.TextoSuave, size: Dp = 14.dp) = LineIcon(size, color, 2.6f) {
        moveTo(6f, 6f); lineTo(18f, 18f); moveTo(18f, 6f); lineTo(6f, 18f)
    }

    @Composable
    fun Share(color: Color = Palette.Papel, size: Dp = 20.dp) = LineIcon(size, color, 2f) {
        moveTo(12f, 3f); lineTo(12f, 15f); moveTo(7f, 8f); lineTo(12f, 3f); lineTo(17f, 8f)
        moveTo(5f, 13f); lineTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 13f)
    }

    /** Flecha que da la vuelta: volver a hoy. */
    @Composable
    fun ReturnArrow(color: Color = Palette.Acento, size: Dp = 23.dp) = LineIcon(size, color, 2.8f) {
        moveTo(8f, 4.5f); lineTo(3.5f, 9f); lineTo(8f, 13.5f)
        moveTo(3.5f, 9f); lineTo(14f, 9f)
        cubicTo(17.3f, 9f, 20f, 11.7f, 20f, 15f)
        cubicTo(20f, 18.3f, 17.3f, 21f, 14f, 21f)
        lineTo(9f, 21f)
    }

    /** Dibuja un icono definido en una cuadrícula de 24×24. */
    @Composable
    private fun LineIcon(size: Dp, color: Color, strokeWidth: Float, build: Path.() -> Unit) {
        Canvas(Modifier.size(size)) {
            val k = this.size.width / 24f
            val path = Path().apply(build)
            scale(k, k, pivot = Offset.Zero) {
                drawPath(path, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** Cabecera de las pantallas secundarias: botón volver a la izquierda y logo pequeño a la derecha. */
@Composable
fun ScreenHeader(onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIconButton("Volver", onBack) { Icons.Back() }
        Logo(width = 100.dp)
    }
}

