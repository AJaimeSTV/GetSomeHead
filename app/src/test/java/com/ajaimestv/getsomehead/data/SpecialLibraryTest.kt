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
        val words = context.assets.open("librerias/navidad.txt").bufferedReader().readLines()
            .map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        assertEquals(words.distinct().size, repo.specialWordCount("navidad"))
        repo.selectLibrary("navidad")
        repo.refresh(LocalDate.of(2026, 12, 24))
        val today = repo.state.value.today!!
        assertEquals("navidad", today.libraryId)
        assertEquals("Navidad", today.libraryName)
        assertTrue(today.word in words)
    }

    @Test
    fun `al iniciar sesion no se pierde el cabezario tematico elegido`() {
        val state = AppState(selectedLibraryId = "navidad")
        val (after, _) = AccountMerge.afterSignIn(state, "u", emptyList(), emptySet())
        assertEquals("navidad", after.selectedLibraryId)
    }
}
