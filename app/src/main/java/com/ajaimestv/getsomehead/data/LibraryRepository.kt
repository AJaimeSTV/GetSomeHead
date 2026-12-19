package com.ajaimestv.getsomehead.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.util.UUID

/**
 * Guarda y lee todo en el propio móvil (un archivo JSON en la carpeta privada de la app).
 * Más adelante, con login, aquí se añadirá la sincronización con la nube.
 */
class LibraryRepository private constructor(private val context: Context) {

    companion object {
        @Volatile private var instance: LibraryRepository? = null

        /** Una sola copia para toda la app (pantallas y widget), así nunca se pisan los datos. */
        fun get(context: Context): LibraryRepository =
            instance ?: synchronized(this) {
                instance ?: LibraryRepository(context.applicationContext).also { instance = it }
            }
    }

    /** Se avisa cada vez que cambian los datos guardados (el widget lo usa para repintarse). */
    var onChanged: (suspend () -> Unit)? = null

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val file = File(context.filesDir, "estado.json")
    private val mutex = Mutex()
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private var generalWords: List<String>? = null
    private var loaded = false

    val generalLibrary = Library(GENERAL_LIBRARY_ID, "General", LibraryKind.GENERAL)

    suspend fun generalWordCount(): Int = loadGeneralWords().size

    /** Carga el estado guardado y se asegura de que haya palabra para hoy. */
    suspend fun refresh(today: LocalDate = WordOfTheDay.todayInMadrid()) {
        SpecialLibraries.ensureLoaded(context)
        refreshLoaded(today)
    }

    private suspend fun refreshLoaded(today: LocalDate) = update { state ->
        // Si la librería elegida ya no existe o está vacía, se usa la General.
        val library = libraryById(state, state.selectedLibraryId)
            ?.takeIf { wordsOf(it).isNotEmpty() } ?: generalLibrary
        WordOfTheDay.ensureToday(state, today, library, wordsOf(library))
    }

    /** SOLO PARA PRUEBAS: rellena con palabra los días de este año que no la tengan. */
    suspend fun fillPastDays(today: LocalDate = WordOfTheDay.todayInMadrid()) = update { state ->
        val library = libraryById(state, state.selectedLibraryId)
            ?.takeIf { wordsOf(it).isNotEmpty() } ?: generalLibrary
        WordOfTheDay.fillPastDays(state, today, library, wordsOf(library))
    }

    /** SOLO PARA PRUEBAS: olvida todas las palabras salidas (historial, hoy y usadas). */
    suspend fun clearHistory() = update { it.copy(today = null, history = emptyMap(), usedWords = emptyMap(), revealedDate = null) }

    suspend fun markRevealed(date: String) = update {
        if (it.today?.date == date) it.copy(revealedDate = date, coveredDates = it.coveredDates - date)
        else it.copy(coveredDates = it.coveredDates - date)
    }

    /** Prueba: vuelve a tapar la palabra de un día sin cambiarla. */
    suspend fun cover(date: String) = update {
        if (it.today?.date == date) it.copy(revealedDate = null) else it.copy(coveredDates = (it.coveredDates + date).distinct())
    }

    /** Prueba: cambia la palabra de un día por [word] (mismo cabezario). */
    suspend fun replaceWord(date: String, word: String) = update { state ->
        val old = state.wordOn(date) ?: return@update state
        val new = old.copy(word = word)
        state.copy(
            today = if (state.today?.date == date) new else state.today,
            history = if (state.history.containsKey(date)) state.history + (date to new) else state.history,
        )
    }

    /** Palabras de un cabezario (para las pruebas de rareza). */
    suspend fun wordsOfLibrary(id: String): List<String> {
        val state = current()
        return wordsOf(libraryById(state, id) ?: generalLibrary)
    }

    /** Junta el historial guardado en la cuenta con el del móvil. */
    suspend fun mergeHistory(remote: Map<String, DailyWord>) = update { WordOfTheDay.mergeHistory(it, remote) }

    suspend fun selectLibrary(id: String) = update { it.copy(selectedLibraryId = id) }

    suspend fun selectTheme(id: String) = update { it.copy(selectedThemeId = id) }

    /** Una palabra al azar del cabezario elegido, para probar un tema (no cuenta como palabra del día). */
    suspend fun sampleWord(today: LocalDate = WordOfTheDay.todayInMadrid()): DailyWord? {
        val state = current()
        val library = libraryById(state, state.selectedLibraryId) ?: generalLibrary
        val word = wordsOf(library).randomOrNull() ?: return null
        return DailyWord(today.toString(), word, library.id, library.name)
    }

    /**
     * Crea una librería nueva o guarda los cambios de una existente.
     * Las nuevas pertenecen a [ownerUid] (la cuenta con sesión, o ninguna). Devuelve la librería guardada.
     */
    suspend fun saveLibrary(id: String?, name: String, words: List<String>, ownerUid: String?): Library {
        lateinit var saved: Library
        update { state ->
            val existing = state.personalLibraries.find { it.id == id }
            saved = Library(
                id = existing?.id ?: UUID.randomUUID().toString(),
                name = name.trim(),
                kind = LibraryKind.PERSONAL,
                words = words,
                ownerUid = existing?.ownerUid ?: ownerUid,
                updatedAt = System.currentTimeMillis(),
            )
            val list = if (existing != null) {
                state.personalLibraries.map { if (it.id == saved.id) saved else it }
            } else {
                state.personalLibraries + saved
            }
            state.copy(personalLibraries = list)
        }
        return saved
    }

    /** Cambio libre del estado (para juntar con la cuenta, etc.). */
    suspend fun edit(change: (AppState) -> AppState) = update { change(it) }

    /** Lee el estado guardado (sin elegir palabra). */
    suspend fun current(): AppState {
        update { it }
        return state.value
    }

    suspend fun deleteLibrary(id: String) = update { state ->
        state.copy(
            personalLibraries = state.personalLibraries.filterNot { it.id == id },
            selectedLibraryId = if (state.selectedLibraryId == id) GENERAL_LIBRARY_ID else state.selectedLibraryId,
            usedWords = state.usedWords - id,
        )
    }

    private fun libraryById(state: AppState, id: String): Library? = when {
        id == GENERAL_LIBRARY_ID -> generalLibrary
        else -> SpecialLibraries.byId(id)?.takeIf(SpecialLibraries::isUnlocked)?.library
            ?: state.personalLibraries.find { it.id == id }
    }

    private suspend fun wordsOf(library: Library): List<String> = when (library.kind) {
        LibraryKind.GENERAL -> loadGeneralWords()
        LibraryKind.SPECIAL -> SpecialLibraries.wordsOf(library.id)
        LibraryKind.PERSONAL -> library.words
    }

    private suspend fun update(change: suspend (AppState) -> AppState) {
        var changed = false
        mutex.withLock {
            if (!loaded) {
                _state.value = readFromDisk()
                loaded = true
            }
            val newState = change(_state.value)
            if (newState != _state.value) {
                _state.value = newState
                writeToDisk(newState)
                changed = true
            }
        }
        if (changed) onChanged?.invoke()
    }

    private suspend fun loadGeneralWords(): List<String> {
        generalWords?.let { return it }
        return withContext(Dispatchers.IO) {
            context.assets.open("librerias/general.txt").bufferedReader().useLines { lines ->
                lines.map { it.trim() }.filter { it.isNotEmpty() }.toList()
            }
        }.also { generalWords = it }
    }

    private suspend fun readFromDisk(): AppState = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext AppState()
        runCatching { json.decodeFromString<AppState>(file.readText()) }.getOrElse { AppState() }
    }

    private suspend fun writeToDisk(state: AppState) = withContext(Dispatchers.IO) {
        // Se escribe primero en un archivo temporal para no perder datos si algo falla a medias.
        val tmp = File(file.parentFile, "estado.json.tmp")
        tmp.writeText(json.encodeToString(AppState.serializer(), state))
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }
}
