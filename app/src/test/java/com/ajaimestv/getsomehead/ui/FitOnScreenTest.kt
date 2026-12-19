package com.ajaimestv.getsomehead.ui

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import com.ajaimestv.getsomehead.data.AppState
import com.ajaimestv.getsomehead.data.DailyWord
import com.ajaimestv.getsomehead.data.Tier
import com.ajaimestv.getsomehead.data.WordRarity
import com.ajaimestv.getsomehead.ui.screens.HomeScreen
import com.ajaimestv.getsomehead.ui.theme.GetSomeHeadTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Comprueba en pantallas pequeñas y con letra grande que los textos de debajo de la palabra
 * siguen dentro de la pantalla, sea la palabra corta o larga.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class FitOnScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun check(word: String, name: String) {
        val state = AppState(today = DailyWord("2026-12-18", word, "general", "Clásicos del grupo de amigos"), revealedDate = "2026-12-18")
        compose.setContent {
            GetSomeHeadTheme {
                HomeScreen(
                    state,
                    onOpenLibraries = {},
                    rarity = mapOf(word to WordRarity(Tier.CR7, 100, 0.31)),
                    onInfo = {},
                )
            }
        }
        compose.waitForIdle()
        val screen = compose.onRoot().getUnclippedBoundsInRoot()
        val button = compose.onNodeWithText("Cabezarios", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("el botón se sale", button.bottom <= screen.bottom + Dp(0.5f))
        // Todo lo de la hoja tiene que quedar por encima del botón Librerías.
        for (text in listOf("percentil 100 · 0,3 por millón", "CR7 EL BICHO", "del cabezario")) {
            val bounds = compose.onNodeWithText(text, substring = true, useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertTrue("\"$text\" se sale: ${bounds.bottom} > ${button.top}", bounds.bottom <= button.top)
        }
        // Y la palabra se tiene que ver grande (al menos 40 dp de alto) y encima de la librería.
        val wordBounds = compose.onAllNodesWithText(word.uppercase(), useUnmergedTree = true)[0].getUnclippedBoundsInRoot()
        val library = compose.onNodeWithText("del cabezario", substring = true, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("la palabra es muy pequeña: ${(wordBounds.bottom - wordBounds.top)}", (wordBounds.bottom - wordBounds.top) >= Dp(40f))
        assertTrue("la palabra pisa la librería", wordBounds.bottom <= library.top + Dp(1f))
        compose.activity.window.decorView.captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun `movil pequeño palabra corta`() = check("ojo", "pequeno-corta")

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun `movil pequeño palabra larga`() = check("electrodoméstico", "pequeno-larga")

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun `letra grande del sistema`() {
        RuntimeEnvironment.setFontScale(1.3f)
        check("pie", "letra-grande")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xxhdpi")
    fun `movil grande palabra corta`() = check("ojo", "grande-corta")
}
