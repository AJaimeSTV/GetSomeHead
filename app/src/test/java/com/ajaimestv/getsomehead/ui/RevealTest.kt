package com.ajaimestv.getsomehead.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ajaimestv.getsomehead.data.AppTheme
import com.ajaimestv.getsomehead.data.DailyWord
import com.ajaimestv.getsomehead.data.Themes
import com.ajaimestv.getsomehead.data.Tier
import com.ajaimestv.getsomehead.data.WordRarity
import com.ajaimestv.getsomehead.ui.screens.ThemePreviewScreen
import com.ajaimestv.getsomehead.ui.theme.GetSomeHeadTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pulsar la hoja tapada la arranca y deja ver la palabra, más despacio cuanto más rara. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class RevealTest {
    @get:Rule
    val compose = createComposeRule()

    private fun open(tier: Tier) {
        compose.setContent {
            GetSomeHeadTheme {
                ThemePreviewScreen(
                    Themes.byId("clasico")!!, DailyWord("2026-12-19", "botijo", "general", "General"),
                    WordRarity(tier, 99, 0.3), false, {}, {}, {},
                )
            }
        }
    }

    @Test
    fun `al pulsar la hoja se revela la palabra`() {
        compose.mainClock.autoAdvance = false
        open(Tier.LEGENDARIO)
        compose.onNodeWithText("PULSA PARA ARRANCAR").assertExists()
        compose.onNodeWithText("PULSA PARA ARRANCAR").performClick()
        // Legendaria: tiembla 1,8 s; todavía tapada al segundo.
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("PULSA PARA ARRANCAR").assertExists()
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithText("PULSA PARA ARRANCAR").assertDoesNotExist()
        compose.onNodeWithText("LEGENDARIO").assertExists()
        compose.mainClock.advanceTimeBy(3000)
    }
}
