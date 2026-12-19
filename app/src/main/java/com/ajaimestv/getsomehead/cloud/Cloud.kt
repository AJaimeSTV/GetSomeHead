package com.ajaimestv.getsomehead.cloud

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.ajaimestv.getsomehead.data.DailyWord
import com.ajaimestv.getsomehead.data.Library
import com.ajaimestv.getsomehead.data.LibraryKind
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

/** Usuario con sesión iniciada (solo lo que mostramos en pantalla). */
data class CloudUser(val uid: String, val name: String?, val email: String?)

/**
 * Todo lo que habla con Firebase: login con Google y librerías en la nube.
 *
 * Estructura en Firestore:
 * - usuarios/{uid}/librerias/{id}: librerías de cada cuenta.
 * - usuarios/{uid}/historial/{año}: la palabra de cada día de ese año (campo "dias").
 * - compartidas/{código}: copia de una librería compartida, la lee cualquiera con el enlace.
 */
class Cloud(private val context: Context) {

    /** ¿Está puesta la configuración de Firebase en esta versión de la app? */
    val isConfigured: Boolean get() = FirebaseApp.getApps(context).isNotEmpty()

    /** ¿Está listo el login con Google? (hace falta el cliente OAuth en google-services.json) */
    val canSignIn: Boolean get() = isConfigured && webClientIdRes() != 0

    private val auth get() = FirebaseAuth.getInstance()
    private val db get() = FirebaseFirestore.getInstance()

    /** Usuario con sesión de Google (los usuarios anónimos, usados solo para compartir, no cuentan). */
    fun currentUser(): CloudUser? {
        if (!isConfigured) return null
        val user = auth.currentUser ?: return null
        if (user.isAnonymous) return null
        return CloudUser(user.uid, user.displayName, user.email)
    }

    /** Abre la ventana de Google para elegir cuenta. [activityContext] debe ser la pantalla actual. */
    suspend fun signInWithGoogle(activityContext: Context): CloudUser {
        val option = GetSignInWithGoogleOption.Builder(webClientId()).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = CredentialManager.create(activityContext).getCredential(activityContext, request)
        val credential = result.credential
        require(credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            "Respuesta de Google inesperada"
        }
        val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
        val current = auth.currentUser
        val user = if (current != null && current.isAnonymous) {
            // Si ya había un usuario anónimo (por haber compartido algo), se convierte en esta cuenta.
            runCatching { current.linkWithCredential(firebaseCredential).await().user }.getOrNull()
                ?: auth.signInWithCredential(firebaseCredential).await().user
        } else {
            auth.signInWithCredential(firebaseCredential).await().user
        }
        checkNotNull(user)
        return CloudUser(user.uid, user.displayName, user.email)
    }

    fun signOut() {
        if (isConfigured) auth.signOut()
    }

    private fun webClientId(): String {
        // Lo genera el plugin de Google a partir de google-services.json.
        val id = webClientIdRes()
        check(id != 0) { "Falta la configuración de Firebase" }
        return context.getString(id)
    }

    private fun webClientIdRes(): Int =
        context.resources.getIdentifier("default_web_client_id", "string", context.packageName)

    // ---- Librerías de la cuenta ----

    private fun userLibraries(uid: String) = db.collection("usuarios").document(uid).collection("librerias")

    suspend fun fetchAccountLibraries(uid: String): List<Library> =
        userLibraries(uid).get().await().documents.mapNotNull { doc ->
            val name = doc.getString("name") ?: return@mapNotNull null
            @Suppress("UNCHECKED_CAST")
            val words = (doc.get("words") as? List<String>).orEmpty()
            Library(
                id = doc.id,
                name = name,
                kind = LibraryKind.PERSONAL,
                words = words,
                ownerUid = uid,
                updatedAt = doc.getLong("updatedAt") ?: 0L,
            )
        }

    suspend fun saveAccountLibrary(uid: String, library: Library) {
        userLibraries(uid).document(library.id).set(
            mapOf("name" to library.name, "words" to library.words, "updatedAt" to library.updatedAt),
        ).await()
    }

    suspend fun deleteAccountLibrary(uid: String, id: String) {
        userLibraries(uid).document(id).delete().await()
    }

    // ---- Historial de palabras de la cuenta ----

    private fun historyDoc(uid: String, year: Int) =
        db.collection("usuarios").document(uid).collection("historial").document(year.toString())

    suspend fun fetchHistory(uid: String, year: Int): Map<String, DailyWord> {
        val doc = historyDoc(uid, year).get().await()
        @Suppress("UNCHECKED_CAST")
        val days = doc.get("dias") as? Map<String, Map<String, Any?>> ?: return emptyMap()
        return days.mapNotNull { (date, value) ->
            val word = value["w"] as? String ?: return@mapNotNull null
            date to DailyWord(date, word, value["l"] as? String ?: "", value["n"] as? String ?: "")
        }.toMap()
    }

    suspend fun deleteHistory(uid: String, year: Int) {
        historyDoc(uid, year).delete().await()
    }

    /** Guarda los días (se añaden a los que ya hubiera en la cuenta). */
    suspend fun saveHistory(uid: String, year: Int, days: Collection<DailyWord>) {
        if (days.isEmpty()) return
        val map = days.associate { it.date to mapOf("w" to it.word, "l" to it.libraryId, "n" to it.libraryName) }
        historyDoc(uid, year).set(mapOf("dias" to map), SetOptions.merge()).await()
    }

    // ---- Compartir ----

    /** Sube una copia de la librería y devuelve el código para el enlace. */
    suspend fun share(library: Library): String {
        val uid = auth.currentUser?.uid ?: auth.signInAnonymously().await().user!!.uid
        val code = newCode()
        db.collection("compartidas").document(code).set(
            mapOf(
                "name" to library.name,
                "words" to library.words,
                "by" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        return code
    }

    /** Lee una librería compartida a partir de su código. Devuelve null si no existe. */
    suspend fun fetchShared(code: String): SharedLibrary? {
        val doc = db.collection("compartidas").document(code).get().await()
        if (!doc.exists()) return null
        @Suppress("UNCHECKED_CAST")
        val words = (doc.get("words") as? List<String>).orEmpty()
        return SharedLibrary(code, doc.getString("name") ?: "Palabrario compartido", words)
    }

    private fun newCode(): String {
        val random = SecureRandom()
        return (1..6).map { CODE_CHARS[random.nextInt(CODE_CHARS.length)] }.joinToString("")
    }

    companion object {
        // Sin letras ni números que se confundan (0/O, 1/I/L).
        private const val CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    }
}

data class SharedLibrary(val code: String, val name: String, val words: List<String>)
