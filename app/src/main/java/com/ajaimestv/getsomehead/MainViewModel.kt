package com.ajaimestv.getsomehead

import com.ajaimestv.getsomehead.data.Tier
import com.ajaimestv.getsomehead.data.DailyWord
import com.ajaimestv.getsomehead.data.Themes
import android.app.Application
import android.content.Context
import android.util.Log
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ajaimestv.getsomehead.cloud.Cloud
import com.ajaimestv.getsomehead.cloud.CloudUser
import com.ajaimestv.getsomehead.cloud.ShareLinks
import com.ajaimestv.getsomehead.cloud.SharedLibrary
import com.ajaimestv.getsomehead.data.AccountMerge
import com.ajaimestv.getsomehead.data.AppState
import com.ajaimestv.getsomehead.data.Definition
import com.ajaimestv.getsomehead.data.DefinitionRepository
import com.ajaimestv.getsomehead.data.WordFrequency
import com.ajaimestv.getsomehead.data.WordRarity
import com.ajaimestv.getsomehead.data.Library
import com.ajaimestv.getsomehead.data.LibraryRepository
import com.ajaimestv.getsomehead.data.SpecialLibraries
import com.ajaimestv.getsomehead.data.WordOfTheDay
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Librería lista para compartir: su nombre y el enlace. */
data class ShareInfo(val libraryName: String, val link: String, val code: String)

/** La ventana de "¿qué significa?": cargando, con definición, o con error de conexión. */
data class DefinitionUi(val word: String, val loading: Boolean = true, val definition: Definition? = null, val failed: Boolean = false)

/** Lo que hay que preguntar al usuario tras iniciar sesión: qué librerías del móvil se suben. */
data class MergeRequest(val user: CloudUser, val remote: List<Library>, val local: List<Library>)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = LibraryRepository.get(app)
    private val cloud = Cloud(app)

    val state: StateFlow<AppState> = repository.state
    val generalLibrary = repository.generalLibrary
    val cloudAvailable: Boolean = cloud.isConfigured
    val signInAvailable: Boolean = cloud.canSignIn

    /** Cabezarios temáticos (se actualizan solos desde GitHub). */
    val specials = SpecialLibraries.catalog

    private val _generalCount = MutableStateFlow(0)
    val generalCount: StateFlow<Int> = _generalCount.asStateFlow()

    private val _user = MutableStateFlow(cloud.currentUser())
    val user: StateFlow<CloudUser?> = _user.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** Mensaje corto para mostrar al usuario (errores, confirmaciones). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _mergeRequest = MutableStateFlow<MergeRequest?>(null)
    val mergeRequest: StateFlow<MergeRequest?> = _mergeRequest.asStateFlow()

    private val _shareInfo = MutableStateFlow<ShareInfo?>(null)
    val shareInfo: StateFlow<ShareInfo?> = _shareInfo.asStateFlow()

    private val _incoming = MutableStateFlow<SharedLibrary?>(null)
    val incoming: StateFlow<SharedLibrary?> = _incoming.asStateFlow()

    private val _rarity = MutableStateFlow<Map<String, WordRarity>>(emptyMap())
    /** Tier, percentil y frecuencia de las palabras de la General. */
    val rarity: StateFlow<Map<String, WordRarity>> = _rarity.asStateFlow()

    private val definitions = DefinitionRepository.get(app)
    private val _definition = MutableStateFlow<DefinitionUi?>(null)
    val definition: StateFlow<DefinitionUi?> = _definition.asStateFlow()

    private var midnightJob: Job? = null

    init {
        viewModelScope.launch { _generalCount.value = repository.generalWordCount() }
        viewModelScope.launch {
            // Primero la copia guardada; luego, si hay internet, la última versión de GitHub.
            SpecialLibraries.ensureLoaded(app)
            if (SpecialLibraries.refreshFromNetwork(app)) repository.refresh()
        }
        viewModelScope.launch { _rarity.value = WordFrequency.load(app) }
        // Con sesión iniciada, se traen las librerías de la cuenta al abrir la app.
        _user.value?.let { user -> viewModelScope.launch { syncFromCloud(user) } }
    }

    /** Se llama al abrir la app o volver a ella: comprueba la palabra y programa el cambio de medianoche. */
    fun onAppVisible() {
        viewModelScope.launch {
            repository.refresh()
            syncHistory()
        }
        midnightJob?.cancel()
        midnightJob = viewModelScope.launch {
            while (true) {
                delay(WordOfTheDay.millisUntilNextMidnight() + 1_000)
                repository.refresh()
                syncHistory()
            }
        }
    }

    /**
     * SOLO PARA PRUEBAS (pulsación larga en el título): pone palabra a todos los días
     * de este año que no la tengan, y la guarda también en la cuenta si hay sesión.
     */
    fun fillPastDaysForTesting() {
        viewModelScope.launch {
            repository.fillPastDays()
            syncHistory()
            _message.value = "Listo: ya hay palabra en todos los días de este año."
        }
    }

    /**
     * SOLO PARA PRUEBAS: borra las palabras de todos los días (también la de hoy) en el móvil
     * y en la cuenta, y vuelve a elegir la de hoy de la librería seleccionada.
     */
    fun clearHistoryForTesting() {
        viewModelScope.launch {
            val uid = _user.value?.uid
            val year = WordOfTheDay.todayInMadrid().year
            val cloudOk = uid == null || runCatching { cloud.deleteHistory(uid, year) }
                .onFailure { Log.w(TAG, "No se pudo borrar el historial de la cuenta", it) }
                .isSuccess
            repository.clearHistory()
            repository.refresh()
            if (cloudOk) syncHistory()
            _message.value = if (cloudOk) {
                "Historial borrado. Ya puedes volver a rellenar los días."
            } else {
                "Borrado del móvil, pero no de tu cuenta. Comprueba que has pegado las reglas nuevas en Firebase."
            }
        }
    }

    /**
     * Con sesión iniciada, junta el historial de palabras del móvil con el de la cuenta
     * (manda la cuenta si un día está en los dos) y sube a la cuenta lo que le falte.
     */
    private suspend fun syncHistory() {
        val uid = _user.value?.uid ?: return
        val year = WordOfTheDay.todayInMadrid().year
        runCatching {
            val remote = cloud.fetchHistory(uid, year)
            repository.mergeHistory(remote)
            val local = repository.current()
            val missing = (local.history.values + listOfNotNull(local.today))
                .filter { it.date.startsWith("$year-") && remote[it.date]?.word != it.word }
                .distinctBy { it.date }
            cloud.saveHistory(uid, year, missing)
        }.onFailure { Log.w(TAG, "No se pudo sincronizar el historial", it) }
    }

    fun onAppHidden() {
        midnightJob?.cancel()
    }

    // ---- Definiciones ----

    fun showDefinition(word: String) {
        _definition.value = DefinitionUi(word)
        viewModelScope.launch {
            _definition.value = runCatching { definitions.lookup(word) }
                .fold(
                    onSuccess = { DefinitionUi(word, loading = false, definition = it) },
                    onFailure = {
                        Log.w(TAG, "No se pudo buscar la definición", it)
                        DefinitionUi(word, loading = false, failed = true)
                    },
                )
                .takeIf { _definition.value?.word == word } ?: return@launch
        }
    }

    fun saveOwnDefinition(text: String) {
        val word = _definition.value?.word ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            val saved = definitions.saveOwn(word, text)
            _definition.value = DefinitionUi(word, loading = false, definition = saved)
        }
    }

    fun dismissDefinition() {
        _definition.value = null
    }

    fun dismissMessage() {
        _message.value = null
    }

    // ---- Librerías ----

    fun selectLibrary(id: String) {
        viewModelScope.launch { repository.selectLibrary(id) }
    }

    private val _themeSample = MutableStateFlow<DailyWord?>(null)
    /** Palabra al azar para la vista previa de un tema. */
    val themeSample: StateFlow<DailyWord?> = _themeSample.asStateFlow()

    fun newThemeSample() {
        viewModelScope.launch { _themeSample.value = repository.sampleWord() }
    }

    fun markRevealed(date: String? = state.value.today?.date) {
        date ?: return
        viewModelScope.launch { repository.markRevealed(date) }
    }

    /** Prueba: vuelve a tapar la palabra del día que se está mirando. */
    fun coverForTesting(date: String) {
        viewModelScope.launch { repository.cover(date) }
    }

    /** Prueba: cambia la palabra del día que se está mirando por otra al azar del [tier] elegido. */
    fun replaceWordForTesting(date: String, tier: Tier) {
        viewModelScope.launch {
            val daily = state.value.wordOn(date) ?: run {
                _message.value = "Ese día no tiene palabra."
                return@launch
            }
            val table = _rarity.value.ifEmpty { WordFrequency.load(getApplication()) }
            val candidates = repository.wordsOfLibrary(daily.libraryId).filter { word ->
                WordRarity.of(daily.copy(word = word), table)?.tier == tier
            }.ifEmpty {
                // El cabezario no tiene ninguna de esa rareza: se coge de la General.
                table.filterValues { it.tier == tier }.keys.toList()
            }
            val word = candidates.filter { it != daily.word }.randomOrNull()
            if (word == null) {
                _message.value = "No hay palabras ${tier.label} para cambiarla."
            } else {
                repository.replaceWord(date, word)
                syncHistory()
            }
        }
    }

    fun selectTheme(id: String) {
        if (Themes.byId(id)?.ready != true) return
        viewModelScope.launch { repository.selectTheme(id) }
    }

    fun saveLibrary(id: String?, name: String, words: List<String>) {
        viewModelScope.launch {
            val saved = repository.saveLibrary(id, name, words, ownerUid = _user.value?.uid)
            pushToAccount(saved)
        }
    }

    fun deleteLibrary(id: String) {
        viewModelScope.launch {
            val library = state.value.personalLibraries.find { it.id == id }
            repository.deleteLibrary(id)
            val owner = library?.ownerUid
            if (owner != null && owner == _user.value?.uid) {
                runCatching { cloud.deleteAccountLibrary(owner, id) }
                    .onFailure { Log.w(TAG, "No se pudo borrar en la nube", it) }
            }
        }
    }

    private suspend fun pushToAccount(library: Library) {
        val uid = _user.value?.uid ?: return
        if (library.ownerUid != uid) return
        runCatching { cloud.saveAccountLibrary(uid, library) }
            .onFailure { Log.w(TAG, "No se pudo guardar en la nube", it) }
    }

    // ---- Login ----

    fun signIn(activityContext: Context) {
        if (!cloud.canSignIn || _busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                val user = cloud.signInWithGoogle(activityContext)
                val remote = cloud.fetchAccountLibraries(user.uid)
                val local = AccountMerge.localOnly(repository.current())
                if (local.isEmpty()) {
                    finishSignIn(user, remote, emptySet())
                } else {
                    // Hay librerías creadas sin sesión: se pregunta cuáles subir a la cuenta.
                    _mergeRequest.value = MergeRequest(user, remote, local)
                }
            } catch (e: GetCredentialCancellationException) {
                // El usuario cerró la ventana de Google: no pasa nada.
            } catch (e: Exception) {
                Log.w(TAG, "Fallo al iniciar sesión", e)
                _message.value = "No se pudo iniciar sesión. Inténtalo de nuevo."
            } finally {
                _busy.value = false
            }
        }
    }

    /** Respuesta a la pregunta de qué librerías del móvil se añaden a la cuenta. */
    fun confirmMerge(keepIds: Set<String>) {
        val request = _mergeRequest.value ?: return
        _mergeRequest.value = null
        viewModelScope.launch { finishSignIn(request.user, request.remote, keepIds) }
    }

    /** Si se cancela la pregunta, se cierra la sesión y todo queda como estaba. */
    fun cancelMerge() {
        _mergeRequest.value = null
        cloud.signOut()
    }

    private suspend fun finishSignIn(user: CloudUser, remote: List<Library>, keepIds: Set<String>) {
        var uploads = emptyList<Library>()
        repository.edit { state ->
            val (newState, toUpload) = AccountMerge.afterSignIn(state, user.uid, remote, keepIds)
            uploads = toUpload
            newState
        }
        uploads.forEach { library ->
            runCatching { cloud.saveAccountLibrary(user.uid, library) }
                .onFailure { Log.w(TAG, "No se pudo subir ${library.name}", it) }
        }
        _user.value = user
        syncHistory()
        _message.value = "Sesión iniciada como ${user.name ?: user.email ?: "tu cuenta"}"
    }

    private suspend fun syncFromCloud(user: CloudUser) {
        runCatching { cloud.fetchAccountLibraries(user.uid) }
            .onSuccess { remote -> repository.edit { AccountMerge.withRemote(it, user.uid, remote) } }
            .onFailure { Log.w(TAG, "No se pudieron traer las librerías de la cuenta", it) }
        syncHistory()
    }

    fun signOut() {
        cloud.signOut()
        _user.value = null
        viewModelScope.launch { repository.edit { AccountMerge.afterSignOut(it) } }
        _message.value = "Sesión cerrada. Tus cabezarios siguen guardados en tu cuenta."
    }

    // ---- Compartir ----

    fun share(libraryId: String) {
        val library = state.value.personalLibraries.find { it.id == libraryId } ?: return
        if (!cloud.isConfigured) {
            _message.value = "Compartir estará disponible muy pronto."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            try {
                val code = cloud.share(library)
                _shareInfo.value = ShareInfo(library.name, ShareLinks.webLink(code), ShareLinks.displayCode(code))
            } catch (e: Exception) {
                Log.w(TAG, "Fallo al compartir", e)
                _message.value = "No se pudo compartir. ¿Hay conexión a internet?"
            } finally {
                _busy.value = false
            }
        }
    }

    fun dismissShare() {
        _shareInfo.value = null
    }

    /** Se ha abierto la app desde un enlace de librería compartida (o con un código). */
    fun openSharedCode(code: String) {
        if (!cloud.isConfigured) {
            _message.value = "Compartir estará disponible muy pronto."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            try {
                val shared = cloud.fetchShared(code)
                if (shared == null) {
                    _message.value = "No hemos encontrado ese cabezario compartido."
                } else {
                    _incoming.value = shared
                }
            } catch (e: Exception) {
                Log.w(TAG, "Fallo al abrir enlace", e)
                _message.value = "No se pudo abrir el cabezario compartido. ¿Hay conexión a internet?"
            } finally {
                _busy.value = false
            }
        }
    }

    /** Añade la librería compartida que se está mostrando (a la cuenta si hay sesión). */
    fun acceptIncoming() {
        val shared = _incoming.value ?: return
        _incoming.value = null
        viewModelScope.launch {
            val existing = state.value.personalLibraries.map { it.name }.toSet()
            val name = uniqueName(shared.name, existing)
            val saved = repository.saveLibrary(null, name, shared.words, ownerUid = _user.value?.uid)
            pushToAccount(saved)
            _message.value = "Cabezario \"$name\" añadido"
        }
    }

    fun rejectIncoming() {
        _incoming.value = null
    }

    private fun uniqueName(name: String, existing: Set<String>): String {
        if (name !in existing) return name
        var n = 2
        while ("$name ($n)" in existing) n++
        return "$name ($n)"
    }

    private companion object {
        const val TAG = "GetSomeHead"
    }
}
