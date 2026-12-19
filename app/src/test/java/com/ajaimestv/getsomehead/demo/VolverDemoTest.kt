package com.ajaimestv.getsomehead.demo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.ajaimestv.getsomehead.data.AppState
import com.ajaimestv.getsomehead.data.DailyWord
import com.ajaimestv.getsomehead.ui.screens.HomeScreen
import com.ajaimestv.getsomehead.ui.theme.GetSomeHeadTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Fotogramas para la demo del botón de volver a hoy (solo con -Pdemo=true).
 * Se juntan en un vídeo con ffmpeg.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-mdpi")
class VolverDemoTest {
    @get:Rule
    val compose = createComposeRule()

    private val words = listOf(
        "pepino", "botijo", "melón", "chorlito", "alcornoque", "berenjena", "cazo", "chorizo", "zapato",
        "nabo", "tortilla", "rábano", "cebolla", "mejillón", "calabaza", "tostadora", "boniato", "trapo",
    )

    private fun state(): AppState {
        val today = LocalDate.of(2026, 12, 19)
        var d = LocalDate.of(2026, 1, 1)
        val history = mutableMapOf<String, DailyWord>()
        var i = 0
        while (d.isBefore(today)) {
            history[d.toString()] = DailyWord(d.toString(), words[i++ % words.size], "general", "General")
            d = d.plusDays(1)
        }
        return AppState(
            today = DailyWord(today.toString(), "turrón", "general", "General"),
            history = history,
            revealedDate = today.toString(),
        )
    }

    private fun run(name: String, back: androidx.compose.ui.test.TouchInjectionScope.() -> Unit, times: Int) {
        assumeTrue(System.getProperty("demo") == "true")
        compose.setContent { GetSomeHeadTheme { HomeScreen(state(), onOpenLibraries = {}) } }
        repeat(times) {
            compose.onRoot().performTouchInput(back)
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
        }
        compose.mainClock.autoAdvance = false
        var n = 0
        fun frame() = compose.onRoot().captureRoboImage("build/outputs/demo/$name/f%03d.png".format(n++))
        repeat(25) { frame(); compose.mainClock.advanceTimeBy(17) }
        compose.onNodeWithContentDescription("Volver a hoy").performClick()
        repeat(60) { compose.mainClock.advanceTimeBy(17); frame() }
        repeat(40) { compose.mainClock.advanceTimeBy(17); frame() }
    }

    private val swipeDown: androidx.compose.ui.test.TouchInjectionScope.() -> Unit = {
        swipe(Offset(centerX, height * 0.45f), Offset(centerX, height * 0.75f), 200)
    }
    private val swipeRight: androidx.compose.ui.test.TouchInjectionScope.() -> Unit = {
        swipe(Offset(width * 0.2f, height * 0.5f), Offset(width * 0.8f, height * 0.5f), 200)
    }

    @Test fun pocos() = run("pocos", swipeDown, 4)
    @Test fun muchos() = run("muchos", swipeRight, 2)
}
