package com.ajaimestv.getsomehead

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ajaimestv.getsomehead.data.AppState
import com.ajaimestv.getsomehead.data.LibraryRepository
import com.ajaimestv.getsomehead.data.WordOfTheDay
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = LibraryRepository.get(app)
    val state: StateFlow<AppState> = repository.state
    val generalLibrary = repository.generalLibrary

    private val _generalCount = MutableStateFlow(0)
    val generalCount: StateFlow<Int> = _generalCount.asStateFlow()

    private var midnightJob: Job? = null

    init {
        viewModelScope.launch { _generalCount.value = repository.generalWordCount() }
    }

    /** Se llama al abrir la app o volver a ella: comprueba la palabra y programa el cambio de medianoche. */
    fun onAppVisible() {
        viewModelScope.launch { repository.refresh() }
        midnightJob?.cancel()
        midnightJob = viewModelScope.launch {
            while (true) {
                delay(WordOfTheDay.millisUntilNextMidnight() + 1_000)
                repository.refresh()
            }
        }
    }

    fun onAppHidden() {
        midnightJob?.cancel()
    }

    fun selectLibrary(id: String) {
        viewModelScope.launch { repository.selectLibrary(id) }
    }

    fun saveLibrary(id: String?, name: String, words: List<String>) {
        viewModelScope.launch { repository.saveLibrary(id, name, words) }
    }

    fun deleteLibrary(id: String) {
        viewModelScope.launch { repository.deleteLibrary(id) }
    }
}
