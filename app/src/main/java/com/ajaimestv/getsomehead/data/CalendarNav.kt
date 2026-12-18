package com.ajaimestv.getsomehead.data

import java.time.LocalDate

/**
 * Hasta dónde se puede mover el calendario: solo el año actual, del 1 de enero hasta hoy.
 * Devuelven el día al que ir, o null si no se puede ir.
 */
object CalendarNav {

    fun day(shown: LocalDate, delta: Long, today: LocalDate): LocalDate? =
        shown.plusDays(delta).takeIf { inRange(it, today) }

    /** Mismo día en otro mes (o el último del mes si no existe). Hacia delante, como mucho hasta hoy. */
    fun month(shown: LocalDate, delta: Long, today: LocalDate): LocalDate? {
        var target = shown.plusMonths(delta)
        if (target.isAfter(today)) {
            if (shown.year == today.year && shown.month == today.month) return null
            target = today
        }
        return target.takeIf { inRange(it, today) }
    }

    fun inRange(date: LocalDate, today: LocalDate): Boolean =
        date.year == today.year && !date.isAfter(today)
}
