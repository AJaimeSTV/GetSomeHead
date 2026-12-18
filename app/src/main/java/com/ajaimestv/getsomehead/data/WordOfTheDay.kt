package com.ajaimestv.getsomehead.data

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

/** Las reglas de la palabra del día, sin nada de Android para poder probarlas fácilmente. */
object WordOfTheDay {

    /** El día cambia a medianoche de Madrid, esté donde esté el móvil. */
    val MADRID: ZoneId = ZoneId.of("Europe/Madrid")

    fun todayInMadrid(now: ZonedDateTime = ZonedDateTime.now(MADRID)): LocalDate =
        now.withZoneSameInstant(MADRID).toLocalDate()

    /** Milisegundos que faltan para la próxima medianoche de Madrid. */
    fun millisUntilNextMidnight(now: ZonedDateTime = ZonedDateTime.now(MADRID)): Long {
        val madridNow = now.withZoneSameInstant(MADRID)
        val next = madridNow.toLocalDate().plusDays(1).atStartOfDay(MADRID)
        return java.time.Duration.between(madridNow, next).toMillis()
    }

    /**
     * Devuelve el estado con la palabra de [today] ya elegida.
     *
     * - Si ya hay palabra para hoy, no cambia nada (aunque se haya cambiado de librería).
     * - Si no, se elige al azar de la librería seleccionada, entre las que aún no han salido.
     * - Cuando ya han salido todas, se vuelve a empezar (evitando repetir la de ayer si se puede).
     */
    fun ensureToday(
        state: AppState,
        today: LocalDate,
        library: Library,
        words: List<String>,
        random: Random = Random.Default,
    ): AppState {
        val date = today.toString()
        if (state.today?.date == date) return state
        val unique = words.distinct()
        if (unique.isEmpty()) return state

        val alreadyUsed = state.usedWords[library.id].orEmpty().toSet()
        var available = unique.filterNot { it in alreadyUsed }
        var used = unique.filter { it in alreadyUsed }
        if (available.isEmpty()) {
            // Librería agotada: se empieza otra ronda.
            used = emptyList()
            available = unique.filterNot { it == state.today?.word }.ifEmpty { unique }
        }

        val word = available[random.nextInt(available.size)]
        val daily = DailyWord(date, word, library.id, library.name)
        // Se guarda también la de ayer (por si venía de una versión sin historial).
        val previous = state.today?.let { mapOf(it.date to it) }.orEmpty()
        return state.copy(
            today = daily,
            usedWords = state.usedWords + (library.id to used + word),
            history = previous + state.history + (date to daily),
        )
    }

    /**
     * SOLO PARA PRUEBAS: pone palabra a cada día del año de [today] que aún no tenga,
     * desde el 1 de enero hasta ayer, con las mismas reglas (sin repetir hasta agotar).
     * En una instalación normal solo hay palabra en los días que se abrió la app.
     */
    fun fillPastDays(
        state: AppState,
        today: LocalDate,
        library: Library,
        words: List<String>,
        random: Random = Random.Default,
    ): AppState {
        val unique = words.distinct()
        if (unique.isEmpty()) return state
        var used = state.usedWords[library.id].orEmpty()
        val history = state.history.toMutableMap()
        var date = today.withDayOfYear(1)
        while (date.isBefore(today)) {
            val key = date.toString()
            if (state.wordOn(key) == null) {
                val usedSet = used.toSet()
                var available = unique.filterNot { it in usedSet }
                if (available.isEmpty()) {
                    used = emptyList()
                    available = unique
                }
                val word = available[random.nextInt(available.size)]
                used = used + word
                history[key] = DailyWord(key, word, library.id, library.name)
            }
            date = date.plusDays(1)
        }
        return state.copy(usedWords = state.usedWords + (library.id to used), history = history)
    }

    /**
     * Junta el historial del móvil con el de la cuenta. Si un día está en los dos, manda la cuenta
     * (así dos móviles con la misma cuenta ven lo mismo), y la palabra de hoy también.
     * Las palabras que vienen de la cuenta cuentan como ya salidas, para no repetirlas.
     */
    fun mergeHistory(state: AppState, remote: Map<String, DailyWord>): AppState {
        if (remote.isEmpty()) return state
        val todayDate = state.today?.date
        val history = state.history + remote
        val remoteToday = todayDate?.let { remote[it] }
        var used = state.usedWords
        remote.values.filter { state.wordOn(it.date)?.word != it.word }.forEach { daily ->
            val list = used[daily.libraryId].orEmpty()
            if (daily.word !in list) used = used + (daily.libraryId to list + daily.word)
        }
        return state.copy(
            today = remoteToday ?: state.today,
            history = history,
            usedWords = used,
        )
    }
}
