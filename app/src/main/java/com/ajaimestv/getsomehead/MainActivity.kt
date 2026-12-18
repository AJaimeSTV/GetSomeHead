package com.ajaimestv.getsomehead

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ajaimestv.getsomehead.ui.screens.HomeScreen
import com.ajaimestv.getsomehead.ui.screens.LibrariesScreen
import com.ajaimestv.getsomehead.ui.screens.LibraryEditorScreen
import com.ajaimestv.getsomehead.ui.theme.GetSomeHeadTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            GetSomeHeadTheme { App() }
        }
    }
}

/**
 * Las pantallas de la app. Se guarda en texto para sobrevivir a giros de pantalla:
 * "home", "libraries", "editor:" (nueva) o "editor:<id>" (editar).
 */
@Composable
private fun App(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val generalCount by vm.generalCount.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf("home") }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.onAppVisible() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.onAppHidden() }

    fun back() {
        screen = if (screen.startsWith("editor:")) "libraries" else "home"
    }
    BackHandler(enabled = screen != "home") { back() }

    when {
        screen == "home" -> HomeScreen(state, onOpenLibraries = { screen = "libraries" })
        screen == "libraries" -> LibrariesScreen(
            state = state,
            general = vm.generalLibrary,
            generalCount = generalCount,
            onBack = ::back,
            onSelect = vm::selectLibrary,
            onEdit = { id -> screen = "editor:$id" },
            onCreate = { screen = "editor:" },
        )
        screen.startsWith("editor:") -> {
            val id = screen.removePrefix("editor:").ifEmpty { null }
            val library = id?.let { wanted -> state.personalLibraries.find { it.id == wanted } }
            LibraryEditorScreen(
                library = library,
                onBack = ::back,
                onSave = { name, words ->
                    vm.saveLibrary(library?.id, name, words)
                    back()
                },
                onDelete = {
                    library?.let { vm.deleteLibrary(it.id) }
                    back()
                },
            )
        }
    }
}
