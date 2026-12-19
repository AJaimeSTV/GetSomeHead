package com.ajaimestv.getsomehead.ui

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.ajaimestv.getsomehead.ui.components.CalendarCardData
import com.ajaimestv.getsomehead.widget.CardRenderer
import com.ajaimestv.getsomehead.data.Tier
import com.ajaimestv.getsomehead.data.WordRarity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Pinta el widget en varios tamaños y guarda las imágenes para revisarlas. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "xxhdpi")
class WidgetRenderTest {

    private val data = CalendarCardData("diciembre", 18, "viernes", "pepino", "General")

    private fun save(
        name: String, w: Float, h: Float, d: CalendarCardData = data,
        style: com.ajaimestv.getsomehead.ui.theme.ThemeStyle = com.ajaimestv.getsomehead.ui.theme.ThemeStyles.Clasico,
    ) {
        val bmp = CardRenderer.render(ApplicationProvider.getApplicationContext(), d, w, h, style)
        val out = File("build/outputs/roborazzi/$name.png").apply { parentFile?.mkdirs() }
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun tamanos() {
        save("widget-2x2", 160f, 170f)
        save("widget-4x2", 330f, 170f)
        save("widget-4x1", 330f, 80f)
        save("widget-2x2-larga", 160f, 170f, data.copy(word = "electrodoméstico"))
        save("widget-2x2-epica", 160f, 170f, data.copy(rarity = WordRarity(Tier.EPICA, 82, 2.5)))
        save("widget-4x2-cr7", 330f, 170f, data.copy(rarity = WordRarity(Tier.CR7, 100, 0.3)))
        save("widget-4x1-mitico", 330f, 80f, data.copy(rarity = WordRarity(Tier.MITICO, 96, 0.5)))
        save("widget-tapado", 160f, 170f, data.copy(word = "¿ ? ?", libraryName = ""))
    }

    @Test
    fun blancaNavidad() {
        val n = com.ajaimestv.getsomehead.ui.theme.ThemeStyles.BlancaNavidad
        val d = data.copy(day = 19, weekday = "sábado", word = "turrón", rarity = WordRarity(Tier.POCO_COMUN, 30, 20.0))
        save("navidad-widget-2x2", 160f, 170f, d, n)
        save("navidad-widget-4x2", 330f, 170f, d.copy(word = "pandereta", rarity = WordRarity(Tier.LEGENDARIO, 99, 0.3)), n)
        save("navidad-widget-4x1", 330f, 80f, d.copy(word = "polvorón", rarity = WordRarity(Tier.RARA, 60, 9.0)), n)
    }
}
