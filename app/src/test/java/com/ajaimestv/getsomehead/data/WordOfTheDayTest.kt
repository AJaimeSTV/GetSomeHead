package com.ajaimestv.getsomehead.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

class WordOfTheDayTest {

    private val lib = Library("mia", "Mía", LibraryKind.PERSONAL, listOf("melón", "botijo", "pepino"))
    private val day1 = LocalDate.of(2026, 12, 18)

    @Test
    fun `la palabra no cambia durante el mismo día`() {
        val s1 = WordOfTheDay.ensureToday(AppState(), day1, lib, lib.words, Random(1))
        val otra = Library("otra", "Otra", LibraryKind.PERSONAL, listOf("chorlito"))
        val s2 = WordOfTheDay.ensureToday(s1.copy(selectedLibraryId = "otra"), day1, otra, otra.words, Random(2))
        assertEquals(s1.today, s2.today)
    }

    @Test
    fun `no se repite hasta agotar la libreria`() {
        var state = AppState()
        val seen = mutableListOf<String>()
        repeat(3) { i ->
            state = WordOfTheDay.ensureToday(state, day1.plusDays(i.toLong()), lib, lib.words, Random(i))
            seen += state.today!!.word
        }
        assertEquals(lib.words.toSet(), seen.toSet())

        // Cuarto día: librería agotada, empieza otra ronda sin repetir la de ayer.
        state = WordOfTheDay.ensureToday(state, day1.plusDays(3), lib, lib.words, Random(9))
        assertNotEquals(seen.last(), state.today!!.word)
        assertEquals(listOf(state.today!!.word), state.usedWords["mia"])
    }

    @Test
    fun `se guarda la palabra de cada dia`() {
        var state = AppState()
        state = WordOfTheDay.ensureToday(state, day1, lib, lib.words, Random(1))
        val first = state.today!!
        state = WordOfTheDay.ensureToday(state, day1.plusDays(1), lib, lib.words, Random(2))
        assertEquals(first, state.wordOn("2026-12-18"))
        assertEquals(state.today, state.wordOn("2026-12-19"))
        assertEquals(null, state.wordOn("2026-12-20"))
    }

    @Test
    fun `palabras borradas de la libreria no cuentan como usadas`() {
        val state = AppState(usedWords = mapOf("mia" to listOf("melón", "botijo", "zapatilla")))
        val next = WordOfTheDay.ensureToday(state, day1, lib, lib.words, Random(3))
        assertEquals("pepino", next.today!!.word)
    }

    @Test
    fun `el dia cambia a medianoche de Madrid`() {
        // 23:30 en Canarias (UTC) son las 00:30 en Madrid: ya es el día siguiente.
        val canarias = ZonedDateTime.of(2026, 12, 18, 23, 30, 0, 0, ZoneId.of("Atlantic/Canary"))
        assertEquals(LocalDate.of(2026, 12, 19), WordOfTheDay.todayInMadrid(canarias))
        val madrid = ZonedDateTime.of(2026, 12, 18, 23, 59, 0, 0, WordOfTheDay.MADRID)
        assertEquals(60_000L, WordOfTheDay.millisUntilNextMidnight(madrid))
    }

    @Test
    fun `separa palabras pegadas con comas`() {
        assertEquals(listOf("melón", "botijo", "cabeza hueca"), parseWords(" Melón,botijo, ,  cabeza   hueca ,melón"))
        assertTrue(parseWords(" , ").isEmpty())
    }
}
