package com.ajaimestv.getsomehead.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import com.ajaimestv.getsomehead.data.AppState
import com.ajaimestv.getsomehead.data.DailyWord
import com.ajaimestv.getsomehead.ui.components.FlippingCalendar
import com.ajaimestv.getsomehead.ui.theme.GetSomeHeadTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Desliza el calendario como lo haría un dedo y comprueba qué día se ve. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class CalendarGestureTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 3, 14)
    private val state = AppState(
        today = DailyWord("2026-03-14", "pepino", "general", "General"),
        history = mapOf(
            "2026-03-13" to DailyWord("2026-03-13", "botijo", "general", "General"),
            "2026-03-12" to DailyWord("2026-03-12", "melón", "general", "General"),
            "2026-02-12" to DailyWord("2026-02-12", "chorlito", "general", "General"),
        ),
    )

    private fun show() {
        compose.setContent {
            GetSomeHeadTheme {
                FlippingCalendar(state, today, Modifier.fillMaxSize().testTag("calendario"), onInfo = {})
            }
        }
    }

    private fun swipe(action: androidx.compose.ui.test.TouchInjectionScope.() -> Unit) {
        compose.onNodeWithTag("calendario").performTouchInput(action)
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    private fun assertShows(day: String, word: String) {
        compose.onNodeWithText(day, useUnmergedTree = true).assertExists()
        compose.onNodeWithText(word.uppercase(), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `varias hojas seguidas hacia atras y hacia delante`() {
        show()
        assertShows("14", "pepino")
        swipe { swipeDown() }
        assertShows("13", "botijo")
        swipe { swipeDown() }
        assertShows("12", "melón")
        swipe { swipeUp() }
        assertShows("13", "botijo")
        swipe { swipeUp() }
        assertShows("14", "pepino")
        // No se pasa de hoy.
        swipe { swipeUp() }
        assertShows("14", "pepino")
    }

    @Test
    fun `cambio de mes desde un dia anterior`() {
        show()
        swipe { swipeDown() }
        swipe { swipeDown() } // 12 de marzo
        swipe { swipeRight() } // 12 de febrero
        assertShows("12", "chorlito")
        compose.onNodeWithText("FEBRERO", useUnmergedTree = true).assertExists()
        swipe { swipeRight() } // 12 de enero
        compose.onNodeWithText("ENERO", useUnmergedTree = true).assertExists()
        swipe { swipeRight() } // no hay diciembre del año anterior
        compose.onNodeWithText("ENERO", useUnmergedTree = true).assertExists()
        swipe { swipeLeft() }
        swipe { swipeLeft() } // 12 de marzo
        assertShows("12", "melón")
        compose.onNodeWithText("MARZO", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `deslizar rapido sin esperar a que acabe la hoja`() {
        show()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("calendario").performTouchInput { swipeDown() }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag("calendario").performTouchInput { swipeDown() }
        compose.mainClock.advanceTimeBy(2_000)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertShows("12", "melón")
    }

    @Test
    fun `el boton de volver lleva a hoy`() {
        show()
        swipe { swipeDown() }
        swipe { swipeRight() }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/boton-volver.png")
        compose.onNodeWithContentDescription("Volver a hoy").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        assertShows("14", "pepino")
        compose.onNodeWithContentDescription("Volver a hoy").assertDoesNotExist()
    }

    @Test
    fun `la palabra no cambia de tamaño al terminar de pasar la hoja`() {
        show()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("calendario").performTouchInput { swipeDown() }
        compose.mainClock.advanceTimeBy(250)
        val during = compose.onAllNodesWithText("BOTIJO", useUnmergedTree = true)[0].getUnclippedBoundsInRoot()
        compose.mainClock.advanceTimeBy(2_000)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val after = compose.onAllNodesWithText("BOTIJO", useUnmergedTree = true)[0].getUnclippedBoundsInRoot()
        assertEquals((during.right - during.left).value, (after.right - after.left).value, 0.01f)
        assertEquals((during.bottom - during.top).value, (after.bottom - after.top).value, 0.01f)
    }
}
