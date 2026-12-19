package com.ajaimestv.getsomehead.data

import kotlinx.serialization.Serializable

/** Tipos de cabezario: el General, los tuyos y los temáticos (SpecialLibraries, editables en contenido/tematicos). */
@Serializable
enum class LibraryKind { GENERAL, PERSONAL, SPECIAL }

/**
 * Una librería de palabras.
 *
 * La General no guarda sus palabras aquí: se leen del archivo incluido en la app.
 * [ownerUid] y [remoteId] se rellenarán cuando haya login y librerías en la nube.
 */
@Serializable
data class Library(
    val id: String,
    val name: String,
    val kind: LibraryKind,
    val words: List<String> = emptyList(),
    val ownerUid: String? = null,
    val remoteId: String? = null,
    val updatedAt: Long = 0L,
)

/** La palabra que le ha tocado al usuario un día concreto (fecha de Madrid, "2026-12-18"). */
@Serializable
data class DailyWord(
    val date: String,
    val word: String,
    val libraryId: String,
    val libraryName: String,
)

/** Todo lo que la app guarda en el móvil. */
@Serializable
data class AppState(
    val selectedLibraryId: String = GENERAL_LIBRARY_ID,
    val personalLibraries: List<Library> = emptyList(),
    val today: DailyWord? = null,
    /** Palabras que ya han salido, por librería, para no repetir hasta agotarla. */
    val usedWords: Map<String, List<String>> = emptyMap(),
    /** Palabra que salió cada día (fecha "2026-12-18" → palabra), para verla al pasar hojas. */
    val history: Map<String, DailyWord> = emptyMap(),
    /** Tema (aspecto) elegido. */
    val selectedThemeId: String = Themes.DEFAULT_ID,
    /** Último día en que se arrancó la hoja (la palabra de hoy se ve sin tapar si es hoy). */
    val revealedDate: String? = null,
    /** Opción de prueba: días pasados que se han vuelto a tapar. */
    val coveredDates: List<String> = emptyList(),
) {
    /** La palabra de hoy sigue tapada hasta que se arranca la hoja (primera vez que se abre la app cada día). */
    val todayHidden: Boolean get() = today != null && revealedDate != today.date

    /** La palabra de un día concreto, si la hubo. */
    fun wordOn(date: String): DailyWord? = history[date] ?: today?.takeIf { it.date == date }
}

const val GENERAL_LIBRARY_ID = "general"
