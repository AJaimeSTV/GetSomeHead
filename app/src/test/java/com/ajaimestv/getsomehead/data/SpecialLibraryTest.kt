package com.ajaimestv.getsomehead.data

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SpecialLibraryTest {

    @Test
    fun `con el cabezario de navidad elegido la palabra sale de el`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = LibraryRepository.get(context)
        val words = context.assets.open("tematicos/navidad.txt").bufferedReader().readLines()
            .map { it.substringBefore('|').trim().lowercase() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        SpecialLibraries.ensureLoaded(context)
        assertEquals(words.distinct().size, SpecialLibraries.wordsOf("navidad").size)
        assertEquals("Navideño", SpecialLibraries.byId("navidad")!!.name)
        assertTrue(SpecialLibraries.byId("navidad")!!.premium)
        repo.selectLibrary("navidad")
        repo.refresh(LocalDate.of(2026, 12, 24))
        val today = repo.state.value.today!!
        assertEquals("navidad", today.libraryId)
        assertEquals("Navideño", today.libraryName)
        assertTrue(today.word in words)
    }

    @Test
    fun `lee el catalogo y las listas como se escriben en github`() {
        val catalog = SpecialLibraries.parseCatalog(
            """[{"id":"verano","nombre":"Verano","archivo":"verano.txt","de_pago":false,"otro":1},
               {"id":"","nombre":"Mal","archivo":"x.txt"}]""",
        )
        assertEquals(listOf("verano"), catalog.map { it.id })
        assertEquals(listOf("chancla", "sombrilla"), SpecialLibraries.parseWordList("Chancla\n\n  sombrilla \nchancla\n").first)
    }

    @Test
    fun `cada tematico pone sus tiers a mano y con sus propios nombres`() {
        val info = SpecialLibraries.parseCatalog(
            """[{"id":"verano","nombre":"Verano","archivo":"verano.txt",
               "tiers":["Chiringuito","Toalla","Sombrilla","Medusa","Socorrista","Tsunami","El Bicho en Marbella"]}]""",
        ).single()
        val (words, tiers) = SpecialLibraries.parseWordList(
            "chancla | toalla\nmedusa|4\nsombrilla | épica\nbikini |\n# comentario\ntsunami | cr7 el bicho\n",
            info,
        )
        assertEquals(listOf("chancla", "medusa", "sombrilla", "bikini", "tsunami"), words)
        assertEquals(Tier.POCO_COMUN, tiers["chancla"])
        assertEquals(Tier.EPICA, tiers["medusa"])
        assertEquals(Tier.EPICA, tiers["sombrilla"])
        assertEquals(null, tiers["bikini"])
        assertEquals(Tier.CR7, tiers["tsunami"])
        assertEquals("Medusa", info.tierLabel(Tier.EPICA))
        assertEquals("Rara", info.copy(tierNames = null).tierLabel(Tier.RARA))
    }

    @Test
    fun `al iniciar sesion no se pierde el cabezario tematico elegido`() {
        val state = AppState(selectedLibraryId = "navidad")
        val (after, _) = AccountMerge.afterSignIn(state, "u", emptyList(), emptySet())
        assertEquals("navidad", after.selectedLibraryId)
    }
}
