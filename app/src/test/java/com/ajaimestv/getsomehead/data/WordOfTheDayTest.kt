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

    @Test
    fun `relleno de prueba pone palabra a cada dia del año hasta ayer`() {
        val today = LocalDate.of(2026, 3, 14)
        val big = Library("g", "General", LibraryKind.GENERAL, (1..500).map { "p$it" })
        val start = WordOfTheDay.ensureToday(AppState(), today, big, big.words, Random(1))
        val filled = WordOfTheDay.fillPastDays(start, today, big, big.words, Random(2))
        var d = LocalDate.of(2026, 1, 1)
        while (!d.isAfter(today)) {
            assertTrue("falta $d", filled.wordOn(d.toString()) != null)
            d = d.plusDays(1)
        }
        assertEquals(start.today, filled.today)
        assertTrue(filled.wordOn("2025-12-31") == null)
        // Sin repetidas: 73 días distintos.
        val words = filled.history.values.map { it.word }
        assertEquals(words.size, words.toSet().size)
        assertEquals(73, filled.usedWords["g"]!!.size)
    }

    @Test
    fun `al juntar con la cuenta manda la cuenta`() {
        val local = AppState(
            today = DailyWord("2026-03-14", "melón", "mia", "Mía"),
            history = mapOf("2026-03-13" to DailyWord("2026-03-13", "botijo", "mia", "Mía")),
        )
        val remote = mapOf(
            "2026-03-14" to DailyWord("2026-03-14", "pepino", "mia", "Mía"),
            "2026-03-01" to DailyWord("2026-03-01", "chorlito", "mia", "Mía"),
        )
        val merged = WordOfTheDay.mergeHistory(local, remote)
        assertEquals("pepino", merged.today!!.word)
        assertEquals("pepino", merged.wordOn("2026-03-14")!!.word)
        assertEquals("botijo", merged.wordOn("2026-03-13")!!.word)
        assertEquals("chorlito", merged.wordOn("2026-03-01")!!.word)
        assertTrue(merged.usedWords["mia"]!!.containsAll(listOf("pepino", "chorlito")))
    }
}
