package com.ajaimestv.getsomehead

import com.ajaimestv.getsomehead.ui.theme.ThemeStyles
import com.ajaimestv.getsomehead.ui.theme.LocalThemeStyle
import androidx.compose.runtime.CompositionLocalProvider
import android.content.Intent
import android.os.Bundle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.ajaimestv.getsomehead.cloud.ShareLinks
import com.ajaimestv.getsomehead.ui.screens.IncomingDialog
import com.ajaimestv.getsomehead.ui.screens.MergeDialog
import com.ajaimestv.getsomehead.ui.screens.MessageDialog
import com.ajaimestv.getsomehead.ui.screens.DefinitionDialog
import com.ajaimestv.getsomehead.ui.screens.ShareDialog
import com.ajaimestv.getsomehead.ui.theme.Palette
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
import com.ajaimestv.getsomehead.ui.screens.ThemesScreen
import com.ajaimestv.getsomehead.ui.screens.ThemePreviewScreen
import com.ajaimestv.getsomehead.data.Themes
import com.ajaimestv.getsomehead.data.WordRarity
import com.ajaimestv.getsomehead.ui.screens.LibraryEditorScreen
import com.ajaimestv.getsomehead.ui.theme.GetSomeHeadTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        handleLink(intent)
        setContent {
            GetSomeHeadTheme { App(pendingCode = pendingCode.value, onCodeHandled = { pendingCode.value = null }) }
        }
    }

    /** Código de librería compartida recibido por enlace, pendiente de abrir. */
    private val pendingCode = mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLink(intent)
    }

    private fun handleLink(intent: Intent?) {
        ShareLinks.codeFrom(intent?.data)?.let { pendingCode.value = it }
    }
}

/**
 * Las pantallas de la app. Se guarda en texto para sobrevivir a giros de pantalla:
 * "home", "libraries", "editor:" (nueva) o "editor:<id>" (editar).
 */
@Composable
private fun App(pendingCode: String?, onCodeHandled: () -> Unit, vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val generalCount by vm.generalCount.collectAsStateWithLifecycle()
    val specials by vm.specials.collectAsStateWithLifecycle()
    val user by vm.user.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val mergeRequest by vm.mergeRequest.collectAsStateWithLifecycle()
    val shareInfo by vm.shareInfo.collectAsStateWithLifecycle()
    val incoming by vm.incoming.collectAsStateWithLifecycle()
    val rarity by vm.rarity.collectAsStateWithLifecycle()
    val definition by vm.definition.collectAsStateWithLifecycle()
    val themeSample by vm.themeSample.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf("home") }
    val context = LocalContext.current

    LaunchedEffect(pendingCode) {
        if (pendingCode != null) {
            vm.openSharedCode(pendingCode)
            onCodeHandled()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.onAppVisible() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.onAppHidden() }

    fun back() {
        screen = when {
            screen.startsWith("editor:") -> "libraries"
            screen.startsWith("theme:") -> "themes"
            else -> "home"
        }
    }
    BackHandler(enabled = screen != "home") { back() }

    CompositionLocalProvider(LocalThemeStyle provides ThemeStyles.of(state.selectedThemeId)) {
    when {
        screen == "home" -> HomeScreen(
            state,
            onOpenLibraries = { screen = "libraries" },
            onOpenThemes = { screen = "themes" },
            onRevealed = { vm.markRevealed(it) },
            onCover = vm::coverForTesting,
            onReplaceWord = vm::replaceWordForTesting,
            onFillPastDays = vm::fillPastDaysForTesting,
            onClearHistory = vm::clearHistoryForTesting,
            rarity = rarity,
            onInfo = vm::showDefinition,
        )
        screen == "themes" -> ThemesScreen(
            selectedThemeId = state.selectedThemeId,
            onBack = ::back,
            onSelect = vm::selectTheme,
            onPreview = { id -> vm.newThemeSample(); screen = "theme:$id" },
        )
        screen.startsWith("theme:") -> {
            val theme = Themes.byId(screen.removePrefix("theme:"))
            if (theme == null) {
                screen = "themes"
            } else {
                ThemePreviewScreen(
                    theme = theme,
                    sample = themeSample,
                    rarity = themeSample?.let { WordRarity.of(it, rarity) },
                    selected = state.selectedThemeId == theme.id,
                    onBack = ::back,
                    onAnotherWord = vm::newThemeSample,
                    onUse = { vm.selectTheme(theme.id) },
                )
            }
        }
        screen == "libraries" -> LibrariesScreen(
            state = state,
            general = vm.generalLibrary,
            generalCount = generalCount,
            specials = specials,
            onBack = ::back,
            onSelect = vm::selectLibrary,
            onEdit = { id -> screen = "editor:$id" },
            onCreate = { screen = "editor:" },
            user = user,
            cloudAvailable = vm.signInAvailable,
            onSignIn = { vm.signIn(context) },
            onSignOut = vm::signOut,
            onShare = vm::share,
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

    mergeRequest?.let { MergeDialog(it, vm::confirmMerge, vm::cancelMerge) }
    shareInfo?.let { ShareDialog(it, vm::dismissShare) }
    incoming?.let { IncomingDialog(it, user != null, vm::acceptIncoming, vm::rejectIncoming) }
    definition?.let { DefinitionDialog(it, onRetry = { vm.showDefinition(it.word) }, onSaveOwn = vm::saveOwnDefinition, onDismiss = vm::dismissDefinition) }
    message?.let { MessageDialog(it, vm::dismissMessage) }
    if (busy) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Palette.Acento)
        }
    }
}
