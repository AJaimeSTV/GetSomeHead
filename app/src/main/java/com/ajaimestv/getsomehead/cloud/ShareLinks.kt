package com.ajaimestv.getsomehead.cloud

import android.net.Uri

/**
 * Enlaces para compartir librerías.
 *
 * El enlace que se envía es una página web (gratis, en GitHub Pages) con un botón que abre la app:
 *   https://ajaimestv.github.io/GetSomeHead/l/?c=CODIGO
 * La app también entiende directamente getsomehead://l/CODIGO.
 */
object ShareLinks {
    const val WEB_BASE = "https://ajaimestv.github.io/GetSomeHead/l/"

    fun webLink(code: String) = "$WEB_BASE?c=$code"

    /** Saca el código de un enlace recibido, o null si no es uno nuestro. */
    fun codeFrom(uri: Uri?): String? {
        uri ?: return null
        val raw = when {
            uri.scheme == "getsomehead" && uri.host == "l" -> uri.lastPathSegment
            uri.scheme == "https" && uri.host == "ajaimestv.github.io" -> uri.getQueryParameter("c")
            else -> null
        }
        return raw?.let(::normalizeCode)
    }

    /** Limpia un código escrito a mano ("abc-def", "ABC DEF"…). Null si no es válido. */
    fun normalizeCode(input: String): String? =
        input.uppercase().filter { it.isLetterOrDigit() }.takeIf { it.matches(Regex("[A-Z0-9]{6,12}")) }

    /** Código en formato fácil de dictar: ABC-DEF. */
    fun displayCode(code: String): String =
        if (code.length == 6) code.substring(0, 3) + "-" + code.substring(3) else code
}
