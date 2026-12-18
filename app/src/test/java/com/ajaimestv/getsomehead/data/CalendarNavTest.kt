package com.ajaimestv.getsomehead.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CalendarNavTest {
    private val hoy = LocalDate.of(2027, 3, 14)

    @Test
    fun `dias entre el 1 de enero y hoy`() {
        assertNull(CalendarNav.day(hoy, 1, hoy))
        assertEquals(LocalDate.of(2027, 3, 13), CalendarNav.day(hoy, -1, hoy))
        assertNull(CalendarNav.day(LocalDate.of(2027, 1, 1), -1, hoy))
    }

    @Test
    fun `meses del año actual sin pasar de hoy`() {
        assertNull(CalendarNav.month(hoy, 1, hoy))
        assertEquals(LocalDate.of(2027, 2, 14), CalendarNav.month(hoy, -1, hoy))
        assertNull(CalendarNav.month(LocalDate.of(2027, 1, 20), -1, hoy))
        // Del 31 de enero al mes siguiente: 28 de febrero.
        assertEquals(LocalDate.of(2027, 2, 28), CalendarNav.month(LocalDate.of(2027, 1, 31), 1, hoy))
        // Del 20 de febrero a marzo: aún no ha llegado el 20, se queda en hoy.
        assertEquals(hoy, CalendarNav.month(LocalDate.of(2027, 2, 20), 1, hoy))
    }
}
