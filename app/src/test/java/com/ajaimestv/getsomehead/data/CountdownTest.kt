package com.ajaimestv.getsomehead.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CountdownTest {
    private fun t(m: Int, d: Int) = ChristmasCountdown.textFor(LocalDate.of(if (m == 1) 2027 else 2026, m, d))

    @Test
    fun `mensajes de la cuenta atras`() {
        assertNull(t(11, 30))
        assertEquals("Faltan 23 días para Nochebuena", t(12, 1))
        assertEquals("Faltan 5 días para Nochebuena", t(12, 19))
        assertEquals("Mañana es Nochebuena", t(12, 23))
        assertEquals("¡Hoy es Nochebuena!", t(12, 24))
        assertEquals("¡Feliz Navidad!", t(12, 25))
        assertEquals("Quedan 5 días para que acabe el año", t(12, 26))
        assertEquals("Queda 1 día para que acabe el año", t(12, 30))
        assertEquals("¡Último día del año!", t(12, 31))
        assertEquals("¡Feliz Año Nuevo!", t(1, 1))
        assertEquals("Faltan 4 días para Reyes", t(1, 2))
        assertEquals("Faltan 2 días para Reyes", t(1, 4))
        assertEquals("Mañana vienen los Reyes", t(1, 5))
        assertEquals("¡Hoy vienen los Reyes!", t(1, 6))
        assertNull(t(1, 7))
    }
}
