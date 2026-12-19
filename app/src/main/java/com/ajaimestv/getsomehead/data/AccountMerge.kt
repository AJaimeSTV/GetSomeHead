package com.ajaimestv.getsomehead.data

/** Reglas para juntar las librerías del móvil con las de la cuenta al iniciar o cerrar sesión. */
object AccountMerge {

    /** Librerías creadas en el móvil sin sesión (no pertenecen a ninguna cuenta). */
    fun localOnly(state: AppState): List<Library> = state.personalLibraries.filter { it.ownerUid == null }

    /**
     * Tras iniciar sesión: quedan las librerías de la cuenta más las locales que el usuario
     * eligió conservar ([keepIds]), que pasan a ser de la cuenta. Las demás locales se desechan.
     * Devuelve el nuevo estado y las librerías que hay que subir a la cuenta.
     */
    fun afterSignIn(state: AppState, uid: String, remote: List<Library>, keepIds: Set<String>): Pair<AppState, List<Library>> {
        val kept = localOnly(state).filter { it.id in keepIds }.map { it.copy(ownerUid = uid) }
        val remoteIds = remote.map { it.id }.toSet()
        val personal = remote + kept.filterNot { it.id in remoteIds }
        return cleanup(state, state.copy(personalLibraries = personal)) to kept
    }

    /** Sincronización normal con sesión iniciada: las de la cuenta mandan, las locales se mantienen. */
    fun withRemote(state: AppState, uid: String, remote: List<Library>): AppState {
        val local = state.personalLibraries.filter { it.ownerUid == null }
        return cleanup(state, state.copy(personalLibraries = remote.map { it.copy(ownerUid = uid) } + local))
    }

    /** Al cerrar sesión se quitan del móvil las librerías de la cuenta (siguen guardadas en la nube). */
    fun afterSignOut(state: AppState): AppState =
        cleanup(state, state.copy(personalLibraries = state.personalLibraries.filter { it.ownerUid == null }))

    /**
     * Si la librería personal elegida ya no está, se vuelve a la General, y se olvida el historial de las
     * personales que se han ido. Los temáticos no se tocan (puede que su catálogo aún no se haya cargado).
     */
    private fun cleanup(before: AppState, state: AppState): AppState {
        val kept = state.personalLibraries.map { it.id }.toSet()
        val gone = before.personalLibraries.map { it.id }.toSet() - kept
        return state.copy(
            selectedLibraryId = state.selectedLibraryId.takeIf { it !in gone } ?: GENERAL_LIBRARY_ID,
            usedWords = state.usedWords.filterKeys { it !in gone },
        )
    }
}
