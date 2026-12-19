package com.ajaimestv.getsomehead.widget

import com.ajaimestv.getsomehead.ui.components.snowEdge
import com.ajaimestv.getsomehead.ui.components.drawTinsel
import com.ajaimestv.getsomehead.ui.theme.ThemeStyles
import com.ajaimestv.getsomehead.ui.theme.ThemeStyle
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import com.ajaimestv.getsomehead.data.Tier
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.ajaimestv.getsomehead.R
import com.ajaimestv.getsomehead.ui.components.CalendarCardData
import com.ajaimestv.getsomehead.ui.theme.Palette
import kotlin.math.min

/**
 * Dibuja la hoja de calendario como una imagen para el widget.
 *
 * Los widgets de Android no pueden usar fuentes propias (Anton, Inter), así que se pinta
 * la tarjeta entera como imagen, con el mismo diseño que en la app. Se adapta al tamaño:
 * en widgets bajitos (por ejemplo 4×1) quita la línea del día para que quepa la palabra.
 */
object CardRenderer {

    fun render(
        context: Context,
        data: CalendarCardData,
        widthDp: Float,
        heightDp: Float,
        style: ThemeStyle = ThemeStyles.Clasico,
    ): Bitmap {
        // Resolución limitada para no pasarnos del tamaño máximo que admite un widget.
        val scale = min(context.resources.displayMetrics.density, 2.5f)
        val w = (widthDp * scale).toInt().coerceAtLeast(1)
        val h = (heightDp * scale).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        draw(Canvas(bitmap), context, data, w.toFloat(), h.toFloat(), scale, style)
        return bitmap
    }

    private fun draw(canvas: Canvas, context: Context, data: CalendarCardData, w: Float, h: Float, dp: Float, theme: ThemeStyle) {
        val anton = ResourcesCompat.getFont(context, R.font.anton) ?: Typeface.DEFAULT_BOLD
        val interBold = ResourcesCompat.getFont(context, R.font.inter_bold) ?: Typeface.DEFAULT_BOLD
        val inter = ResourcesCompat.getFont(context, R.font.inter_regular) ?: Typeface.DEFAULT

        val radius = min(20 * dp, min(w, h) * 0.12f)
        val card = Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(card)
        canvas.drawColor(theme.paper.toArgb())

        val padX = min(20 * dp, w * 0.06f)
        val innerW = w - 2 * padX
        val compact = h < 150 * dp

        // Franja roja con el mes
        // Mismo alto en todos los temas (Alberto, 19/12: el Clásico igual que el navideño).
        val bandH = (h * if (compact) 0.33f else 0.24f).coerceIn(26 * dp, 64 * dp)
        // El mes del Clásico conserva su tamaño de letra de antes.
        val classicMonthSize = (h * if (compact) 0.22f else 0.13f).coerceIn(18 * dp, 56 * dp) * 0.5f
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.band.toArgb() }
        canvas.drawRect(0f, 0f, w, bandH, fill)
        val monthPaint = textPaint(interBold, Palette.Blanco.toArgb()).apply { letterSpacing = 0.12f }
        if (theme.christmas) {
            // Blanca Navidad: espumillón (con bombillas fijas salvo en el 4×1) y nieve abajo, sin animación.
            val tinselH = bandH * if (compact) 0.4f else 0.5f
            val bulbs = if (compact) 0 else ((w / dp) / 34f).toInt().coerceIn(5, 10)
            ComposeDraw.into(canvas, w, tinselH, dp) { drawTinsel(this, bulbs, 0L) }
            canvas.save()
            canvas.translate(0f, bandH - 7 * dp)
            ComposeDraw.into(canvas, w, 7 * dp, dp) { snowEdge() }
            canvas.restore()
            val textTop = if (compact) tinselH else bandH * 0.56f
            drawFitted(canvas, data.month.uppercase(), monthPaint, w / 2, textTop, innerW, bandH - textTop - 5 * dp, (bandH - textTop) * 0.45f)
        } else {
            drawFitted(canvas, data.month.uppercase(), monthPaint, w / 2, 0f, innerW, bandH, classicMonthSize)
        }

        var top = bandH
        if (!compact) {
            // Número y día de la semana, con línea discontinua debajo
            val dayRowH = (h - bandH) * 0.3f
            val dayText = data.day.toString()
            val weekday = data.weekday.uppercase()
            val numPaint = textPaint(anton, Palette.Tinta.toArgb())
            val weekPaint = textPaint(interBold, Palette.Tinta.toArgb())
            var size = dayRowH * 0.5f
            val gap = 12 * dp
            fun rowWidth(s: Float): Float {
                numPaint.textSize = s; weekPaint.textSize = s * 0.68f
                return numPaint.measureText(dayText) + gap + weekPaint.measureText(weekday)
            }
            while (rowWidth(size) > innerW && size > 6 * dp) size *= 0.95f
            val rowW = rowWidth(size)
            // Cada texto centrado en vertical según su propia altura de mayúsculas
            val center = top + dayRowH / 2
            var x = (w - rowW) / 2
            numPaint.textAlign = Paint.Align.LEFT
            weekPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(dayText, x, center + capHeight(numPaint, "H") / 2, numPaint)
            x += numPaint.measureText(dayText) + gap
            canvas.drawText(weekday, x, center + capHeight(weekPaint, "H") / 2, weekPaint)

            top += dayRowH
            val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Palette.Separador.toArgb()
                strokeWidth = 2 * dp
                style = Paint.Style.STROKE
                pathEffect = DashPathEffect(floatArrayOf(6 * dp, 6 * dp), 0f)
            }
            canvas.drawLine(padX, top, w - padX, top, dash)
        }

        // "cabeza de" + la palabra, centrados en el espacio que queda
        val areaH = h - top
        val smallPaint = textPaint(inter, 0xFF4A4A4A.toInt())
        val wordPaint = textPaint(anton, Palette.Tinta.toArgb())
        val label = if (compact) "${data.weekday} ${data.day} · cabeza de" else "cabeza de"
        val labelH = areaH * if (compact) 0.2f else 0.11f
        val wordMaxH = areaH * if (compact) 0.5f else 0.42f
        val gap = areaH * 0.06f
        // Borde fino del color del tier (sin brillo; el Común va sin borde), como en la app.
        val tier = data.rarity?.tier?.takeIf { it != Tier.COMUN }
        val strokeW = 3.5f * dp
        val accented = data.word.uppercase().any { it in "ÁÉÍÓÚÜÑ" }
        val wordSize = fitSize(data.word.uppercase(), wordPaint, innerW - (if (tier != null) strokeW else 0f), wordMaxH * if (accented) 0.85f else 1f)
        wordPaint.textSize = wordSize
        smallPaint.textSize = fitSize(label, smallPaint, innerW, labelH)
        // Alto real de la palabra sobre la línea base, con tildes (Ó, Á...), para que no pise "cabeza de".
        val wordTop = capHeight(wordPaint, data.word.uppercase() + "H").coerceAtLeast(capHeight(wordPaint, "H"))
        val labelCap = capHeight(smallPaint, "h")
        val blockH = labelCap + gap + wordTop
        val blockTop = top + (areaH - blockH) / 2
        canvas.drawText(label, w / 2, blockTop + labelCap, smallPaint)
        val wordY = blockTop + labelCap + gap + wordTop
        if (tier != null) {
            val border = Paint(wordPaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokeW
                strokeJoin = Paint.Join.ROUND
                color = tier.color.toInt()
            }
            canvas.drawText(data.word.uppercase(), w / 2, wordY, border)
        }
        canvas.drawText(data.word.uppercase(), w / 2, wordY, wordPaint)

        canvas.restore()
    }

    private fun textPaint(typeface: Typeface, color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        this.color = color
        textAlign = Paint.Align.CENTER
    }

    /** Tamaño de letra más grande con el que [text] cabe en [maxW] × [maxH] (alto de mayúsculas). */
    private fun fitSize(text: String, paint: Paint, maxW: Float, maxH: Float): Float {
        paint.textSize = 100f
        val width = paint.measureText(text).coerceAtLeast(1f)
        val cap = capHeight(paint, "H").coerceAtLeast(1f)
        return min(100f * maxW / width, 100f * maxH / cap)
    }

    private fun drawFitted(canvas: Canvas, text: String, paint: Paint, cx: Float, top: Float, maxW: Float, boxH: Float, maxCap: Float) {
        paint.textSize = fitSize(text, paint, maxW, maxCap)
        val cap = capHeight(paint, "H")
        canvas.drawText(text, cx, top + (boxH + cap) / 2, paint)
    }

    private fun capHeight(paint: Paint, sample: String): Float {
        val r = Rect()
        paint.getTextBounds(sample, 0, sample.length, r)
        // Lo que sube sobre la línea base (sin contar lo que baja, como en la Ç o la coma).
        return (-r.top).toFloat()
    }
}

/** Dibuja con las funciones de Compose (espumillón, nieve) sobre un Canvas normal de Android. */
private object ComposeDraw {
    fun into(canvas: Canvas, w: Float, h: Float, dp: Float, block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
        androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(
            androidx.compose.ui.unit.Density(dp),
            androidx.compose.ui.unit.LayoutDirection.Ltr,
            androidx.compose.ui.graphics.Canvas(canvas),
            androidx.compose.ui.geometry.Size(w, h),
            block,
        )
    }
}
