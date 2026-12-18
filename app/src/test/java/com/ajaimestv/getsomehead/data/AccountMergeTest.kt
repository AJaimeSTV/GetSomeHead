package com.ajaimestv.getsomehead.data

import com.ajaimestv.getsomehead.cloud.ShareLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountMergeTest {

    private val local1 = Library("l1", "Local 1", LibraryKind.PERSONAL, listOf("a"))
    private val local2 = Library("l2", "Local 2", LibraryKind.PERSONAL, listOf("b"))
    private val remote = Library("r1", "Cuenta", LibraryKind.PERSONAL, listOf("c"), ownerUid = "u")

    @Test
    fun `al iniciar sesion se suben solo las locales elegidas`() {
        val state = AppState(selectedLibraryId = "l2", personalLibraries = listOf(local1, local2),
            usedWords = mapOf("l2" to listOf("b")))
        val (after, uploads) = AccountMerge.afterSignIn(state, "u", listOf(remote), keepIds = setOf("l1"))
        assertEquals(listOf("r1", "l1"), after.personalLibraries.map { it.id })
        assertEquals(listOf("u", "u"), after.personalLibraries.map { it.ownerUid })
        assertEquals(listOf("l1"), uploads.map { it.id })
        // La librería elegida se desechó: se vuelve a la General.
        assertEquals(GENERAL_LIBRARY_ID, after.selectedLibraryId)
        assertEquals(emptyMap<String, List<String>>(), after.usedWords)
    }

    @Test
    fun `al cerrar sesion se quitan las de la cuenta`() {
        val state = AppState(selectedLibraryId = "r1", personalLibraries = listOf(remote, local1))
        val after = AccountMerge.afterSignOut(state)
        assertEquals(listOf("l1"), after.personalLibraries.map { it.id })
        assertEquals(GENERAL_LIBRARY_ID, after.selectedLibraryId)
    }

    @Test
    fun `codigos escritos a mano`() {
        assertEquals("ABC234", ShareLinks.normalizeCode(" abc-234 "))
        assertNull(ShareLinks.normalizeCode("ab"))
        assertEquals("ABC-234", ShareLinks.displayCode("ABC234"))
    }
}
