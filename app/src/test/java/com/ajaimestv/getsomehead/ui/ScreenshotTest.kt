package com.ajaimestv.getsomehead.ui

import com.ajaimestv.getsomehead.ui.screens.ThemePreviewScreen
import com.ajaimestv.getsomehead.data.Themes
import com.ajaimestv.getsomehead.data.Tier
import com.ajaimestv.getsomehead.data.WordRarity
import com.ajaimestv.getsomehead.ui.components.*
import com.ajaimestv.getsomehead.ui.theme.Palette
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ajaimestv.getsomehead.ui.screens.ThemesScreen
import androidx.compose.runtime.Composable
import com.ajaimestv.getsomehead.MergeRequest
import com.ajaimestv.getsomehead.ShareInfo
import com.ajaimestv.getsomehead.cloud.CloudUser
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.ajaimestv.getsomehead.ui.components.CalendarCardData
import com.ajaimestv.getsomehead.ui.components.FlipPages
import com.ajaimestv.getsomehead.ui.components.MonthBand
import com.ajaimestv.getsomehead.ui.components.MonthText
import java.time.LocalDate
import com.ajaimestv.getsomehead.data.AppState
import com.ajaimestv.getsomehead.ui.screens.MergeDialog
import com.ajaimestv.getsomehead.ui.screens.ShareDialog
import com.ajaimestv.getsomehead.DefinitionUi
import com.ajaimestv.getsomehead.data.DailyWord
import com.ajaimestv.getsomehead.data.Definition
import com.ajaimestv.getsomehead.data.DefinitionSource
import com.ajaimestv.getsomehead.data.SpecialCatalog
import com.ajaimestv.getsomehead.data.SpecialLibraryInfo
import com.ajaimestv.getsomehead.ui.screens.DefinitionDialog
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
        revealedDate = "2026-12-18",
    )

    private val navidad = SpecialCatalog(
        listOf(SpecialLibraryInfo("navidad", "Navideño", "navidad.txt", themeId = "navidad")),
        mapOf("navidad" to List(155) { "p$it" }),
    )

    private fun shoot(name: String, content: @Composable () -> Unit) {
        captureRoboImage("build/outputs/roborazzi/$name.png") { GetSomeHeadTheme(content) }
    }

    @Test
    fun titulosOtrosAnios() = shoot("titulo-anios") {
        Column(
            Modifier.background(com.ajaimestv.getsomehead.ui.theme.Palette.Fondo).padding(20.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(24.dp),
        ) {
            com.ajaimestv.getsomehead.ui.components.Logo(350.dp, year = 2026)
            com.ajaimestv.getsomehead.ui.components.Logo(350.dp, year = 2031)
            com.ajaimestv.getsomehead.ui.components.Logo(200.dp, year = 2111)
        }
    }

    @Test
    fun principal() = shoot("principal") { HomeScreen(state, onOpenLibraries = {}) }

    @Test
    fun temas() = shoot("temas") { ThemesScreen(selectedThemeId = "clasico", onBack = {}, onSelect = {}) }

    @Test
    fun principalTapada() = shoot("principal-tapada") { HomeScreen(state.copy(revealedDate = null), onOpenLibraries = {}) }

    @androidx.compose.runtime.Composable
    private fun navidad(content: @androidx.compose.runtime.Composable () -> Unit) =
        androidx.compose.runtime.CompositionLocalProvider(
            com.ajaimestv.getsomehead.ui.theme.LocalThemeStyle provides com.ajaimestv.getsomehead.ui.theme.ThemeStyles.BlancaNavidad,
        ) { content() }

    private val navidadState = state.copy(
        today = DailyWord("2026-12-19", "zambomba", "navidad", "Navideño"),
        revealedDate = "2026-12-19",
    )

    @Test
    fun blancaNavidad() = shoot("navidad-principal") {
        navidad { HomeScreen(navidadState, onOpenLibraries = {}, rarity = mapOf("zambomba" to WordRarity(Tier.EPICA, 82, 2.5)), onInfo = {}) }
    }

    @Test
    fun blancaNavidadTapada() = shoot("navidad-tapada") {
        navidad { HomeScreen(navidadState.copy(revealedDate = null), onOpenLibraries = {}) }
    }

    @Test
    fun blancaNavidadPrueba() = shoot("navidad-prueba") {
        ThemePreviewScreen(Themes.byId("navidad-blanca")!!, navidadState.today, null, false, {}, {}, {})
    }

    @Test
    fun temaVistaPreviaTapada() = shoot("tema-tapado") {
        ThemePreviewScreen(Themes.byId("clasico")!!, state.today, null, true, {}, {}, {})
    }

    @Test
    fun temaVistaPreviaRevelada() = shoot("tema-revelado") {
        ThemePreviewScreen(
            Themes.byId("clasico")!!, state.today, WordRarity(Tier.EPICA, 82, 2.5), true, {}, {}, {},
            initialPhase = RevealPhase.REVEALED,
        )
    }

    @Test
    fun temaEnDiseno() = shoot("tema-en-diseno") {
        ThemePreviewScreen(Themes.byId("campanadas")!!, state.today, null, false, {}, {}, {})
    }

    /** La miniatura del tema Clásico para la pantalla de Temas: la pantalla principal antes de revelar. */
    @Test
    fun miniaturaClasico() = shoot("miniatura-clasico") {
        val reveal = rememberRevealState(Unit)
        Column(
            Modifier.fillMaxSize().background(Palette.Fondo).padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
        ) {
            Logo(width = 350.dp)
            Spacer(Modifier.height(28.dp))
            val data = CalendarCardData.from(state.today, java.time.LocalDate.of(2026, 12, 18))
            Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.Papel)) {
                MonthBand { MonthText(data.month) }
                CalendarPage(data, Modifier.weight(1f), cover = { TearOffCover(reveal, null) })
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AccentButton("Cabezarios", {}, Modifier.weight(1f), leading = { Icons.Books() })
                AccentButton("Temas", {}, Modifier.weight(1f), leading = { Icons.Sparkle() })
            }
        }
    }

    @Test
    fun principalPalabraLarga() = shoot("principal-larga") {
        HomeScreen(state.copy(today = DailyWord("2026-12-21", "electrodoméstico", "c", "Clásicos del grupo")), onOpenLibraries = {})
    }

    @Test
    fun principalConTier() = shoot("principal-tier") {
        HomeScreen(
            state,
            onOpenLibraries = {},
            rarity = mapOf("pepino" to WordRarity(Tier.EPICA, 82, 2.5)),
            onInfo = {},
        )
    }

    @Test
    fun principalLegendaria() = shoot("principal-artefacto") {
        HomeScreen(
            state,
            onOpenLibraries = {},
            rarity = mapOf("pepino" to WordRarity(Tier.CR7, 100, 0.31)),
            onInfo = {},
        )
    }

    @Test
    fun definicion() = shoot("definicion") {
        DefinitionDialog(
            DefinitionUi("pepino", loading = false, definition = Definition("pepino", listOf(
                "Planta herbácea anual de la familia de las cucurbitáceas.",
                "Fruto de la planta del pepino.",
                "Cosa de poco o ningún valor.",
            ), DefinitionSource.WIKCIONARIO)),
            onRetry = {}, onSaveOwn = {}, onDismiss = {},
        )
    }

    @Test
    fun definicionNoEncontrada() = shoot("definicion-escribir") {
        DefinitionDialog(
            DefinitionUi("chorlibote", loading = false, definition = Definition("chorlibote", emptyList(), DefinitionSource.NINGUNA)),
            onRetry = {}, onSaveOwn = {}, onDismiss = {},
        )
    }

    private val hoy = CalendarCardData("diciembre", 18, "viernes", "pepino", "General")
    private val ayer = CalendarCardData.forDate(LocalDate.of(2026, 12, 17), DailyWord("2026-12-17", "botijo", "c", "Clásicos del grupo"), LocalDate.of(2026, 12, 18))

    @Test
    fun pasarHojaAdelante() = shoot("hoja-adelante") {
        Column(Modifier.fillMaxSize().background(Palette.Fondo).padding(20.dp)) {
            MonthBand { MonthText("diciembre") }
            FlipPages(ayer, hoy, forward = true, progress = 0.35f, modifier = Modifier.weight(1f))
        }
    }

    @Test
    fun pasarHojaAtras() = shoot("hoja-atras") {
        Column(Modifier.fillMaxSize().background(Palette.Fondo).padding(20.dp)) {
            MonthBand { MonthText("diciembre") }
            FlipPages(hoy, ayer, forward = false, progress = 0.6f, modifier = Modifier.weight(1f))
        }
    }

    @Test
    fun librerias() = shoot("librerias") {
        LibrariesScreen(state, Library("general", "General", LibraryKind.GENERAL), 14034, navidad, {}, {}, {}, {})
    }

    @Test
    fun libreriasNavidenoElegido() = shoot("librerias-navideno") {
        LibrariesScreen(
            state.copy(selectedLibraryId = "navidad"),
            Library("general", "General", LibraryKind.GENERAL), 14034, navidad, {}, {}, {}, {},
        )
    }

    @Test
    fun libreriasConSesion() = shoot("librerias-sesion") {
        LibrariesScreen(
            state, Library("general", "General", LibraryKind.GENERAL), 14034, navidad, {}, {}, {}, {},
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
