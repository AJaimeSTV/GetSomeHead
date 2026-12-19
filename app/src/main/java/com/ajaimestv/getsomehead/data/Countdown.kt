package com.ajaimestv.getsomehead.data

import java.time.LocalDate
import java.time.Month

/** Cuenta atrás de Blanca Navidad, solo del 1 de diciembre al 6 de enero (si no, null). */
object ChristmasCountdown {
    fun textFor(date: LocalDate): String? {
        val d = date.dayOfMonth
        return when (date.month) {
            Month.DECEMBER -> when {
                d <= 22 -> "Faltan ${24 - d} días para Nochebuena"
                d == 23 -> "Mañana es Nochebuena"
                d == 24 -> "¡Hoy es Nochebuena!"
                d == 25 -> "¡Feliz Navidad!"
                d == 30 -> "Queda 1 día para que acabe el año"
                d <= 29 -> "Quedan ${31 - d} días para que acabe el año"
                else -> "¡Último día del año!"
            }
            Month.JANUARY -> when (d) {
                1 -> "¡Feliz Año Nuevo!"
                2, 3, 4 -> "Faltan ${6 - d} días para Reyes"
                5 -> "Mañana vienen los Reyes"
                6 -> "¡Hoy vienen los Reyes!"
                else -> null
            }
            else -> null
        }
    }
}
