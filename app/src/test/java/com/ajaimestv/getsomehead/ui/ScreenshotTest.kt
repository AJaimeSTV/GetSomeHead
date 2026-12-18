package com.ajaimestv.getsomehead.ui

import androidx.compose.runtime.Composable
import com.ajaimestv.getsomehead.MergeRequest
import com.ajaimestv.getsomehead.ShareInfo
import com.ajaimestv.getsomehead.cloud.CloudUser
import com.ajaimestv.getsomehead.data.AppState
import com.ajaimestv.getsomehead.ui.screens.MergeDialog
import com.ajaimestv.getsomehead.ui.screens.ShareDialog
import com.ajaimestv.getsomehead.data.DailyWord
import com.ajaimestv.getsomehead.data.Library
import com.ajaimestv.getsomehead.data.LibraryKind
import com.ajaimestv.getsomehead.ui.screens.HomeScreen
import com.ajaimestv.getsomehead.ui.screens.LibrariesScreen
import com.ajaimestv.getsomehead.ui.screens.LibraryEditorScreen
import com.ajaimestv.getsomehead.ui.theme.GetSomeHeadTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Pinta las pantallas en el ordenador y guarda una imagen de cada una
 * (app/build/outputs/roborazzi). Sirve para revisar el diseño sin móvil.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ScreenshotTest {

    private val clasicos = Library(
        "c", "Clásicos del grupo", LibraryKind.PERSONAL,
        listOf("berberecho", "chorlito", "alcornoque", "chirimoya", "botijo", "melón", "mejillón", "calabaza", "zapatilla"),
    )
    private val state = AppState(
        selectedLibraryId = "general",
        personalLibraries = listOf(clasicos),
        today = DailyWord("2026-12-18", "pepino", "general", "General"),
    )

    private fun shoot(name: String, content: @Composable () -> Unit) {
        captureRoboImage("build/outputs/roborazzi/$name.png") { GetSomeHeadTheme(content) }
    }

    @Test
    fun principal() = shoot("principal") { HomeScreen(state) {} }

    @Test
    fun principalPalabraLarga() = shoot("principal-larga") {
        HomeScreen(state.copy(today = DailyWord("2026-12-21", "electrodoméstico", "c", "Clásicos del grupo"))) {}
    }

    @Test
    fun librerias() = shoot("librerias") {
        LibrariesScreen(state, Library("general", "General", LibraryKind.GENERAL), 14034, {}, {}, {}, {})
    }

    @Test
    fun libreriasConSesion() = shoot("librerias-sesion") {
        LibrariesScreen(
            state, Library("general", "General", LibraryKind.GENERAL), 14034, {}, {}, {}, {},
            user = CloudUser("u", "Alberto", "alberto@example.com"), cloudAvailable = true,
        )
    }

    @Test
    fun compartir() = shoot("compartir") {
        ShareDialog(ShareInfo("Clásicos del grupo", "https://ajaimestv.github.io/GetSomeHead/l/?c=ABC234", "ABC-234")) {}
    }

    @Test
    fun fusionar() = shoot("fusionar") {
        MergeDialog(MergeRequest(CloudUser("u", "Alberto", null), emptyList(), listOf(clasicos, clasicos.copy(id = "d", name = "Navidad"))), {}, {})
    }

    @Test
    fun crearLibreria() = shoot("editar-libreria") { LibraryEditorScreen(clasicos, {}, { _, _ -> }, {}) }
}
