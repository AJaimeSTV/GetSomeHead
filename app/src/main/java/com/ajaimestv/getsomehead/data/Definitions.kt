package com.ajaimestv.getsomehead.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** De dónde sale una definición. */
enum class DefinitionSource { WIKCIONARIO, USUARIO, NINGUNA }

@Serializable
data class Definition(val word: String, val senses: List<String>, val source: DefinitionSource)

/** Lee las definiciones del texto de una página de Wikcionario (formato wiki). */
object WiktionaryParser {

    fun spanishSenses(wikitext: String, max: Int = 4): List<String> {
        val start = Regex("""^==\s*\{\{lengua\|es\}\}\s*==""", RegexOption.MULTILINE).find(wikitext) ?: return emptyList()
        val rest = wikitext.substring(start.range.last + 1)
        val end = Regex("""^==\s*\{\{lengua\|""", RegexOption.MULTILINE).find(rest)?.range?.first ?: rest.length
        val section = rest.substring(0, end)
        return section.lineSequence()
            .mapNotNull { Regex("""^;\s*\d+[^:]*:\s*(.+)$""").find(it.trim())?.groupValues?.get(1) }
            .map(::clean)
            .filter { it.length > 2 }
            .distinct()
            .take(max)
            .toList()
    }

    /** Quita marcas wiki: enlaces, plantillas, negritas, referencias. */
    fun clean(text: String): String {
        var s = text
        s = s.replace(Regex("""<ref[^>]*/>"""), "").replace(Regex("""<ref[^>]*>.*?</ref>"""), "")
        s = s.replace(Regex("""<[^>]+>"""), "")
        // Plantillas que llevan una palabra dentro: {{plm|x}}, {{l|es|x}}, {{l+|es|x}}
        repeat(3) {
            s = s.replace(Regex("""\{\{plm\|([^}|]+)[^}]*\}\}""")) { m -> m.groupValues[1].replaceFirstChar { it.uppercase() } }
            s = s.replace(Regex("""\{\{l\+?\|[a-z]+\|([^}|]+)[^}]*\}\}""")) { it.groupValues[1] }
            s = s.replace(Regex("""\{\{[^{}]*\}\}"""), "")
        }
        s = s.replace(Regex("""\[\[[^\]|]*\|([^\]]+)\]\]"""), "$1").replace(Regex("""\[\[([^\]]+)\]\]"""), "$1")
        s = s.replace("'''", "").replace("''", "")
        s = s.replace(Regex("""\s+"""), " ").replace(Regex("""\s+([.,;:])"""), "$1").trim()
        return s.replaceFirstChar { it.uppercase() }
    }
}

/**
 * Definiciones de las palabras: se buscan en Wikcionario la primera vez y se guardan en el móvil.
 * Si no hay, el usuario puede escribir la suya.
 */
class DefinitionRepository private constructor(context: Context) {

    companion object {
        @Volatile private var instance: DefinitionRepository? = null
        fun get(context: Context): DefinitionRepository =
            instance ?: synchronized(this) {
                instance ?: DefinitionRepository(context.applicationContext).also { instance = it }
            }
        private const val USER_AGENT = "GetSomeHead/1.0 (app Android; https://github.com/AJaimeSTV/GetSomeHead)"
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val cacheSerializer = MapSerializer(String.serializer(), Definition.serializer())
    private val file = File(context.filesDir, "definiciones.json")
    private val mutex = Mutex()
    private var cache: MutableMap<String, Definition>? = null

    /** Devuelve la definición (guardada o de Wikcionario). Lanza excepción si no hay conexión. */
    suspend fun lookup(word: String): Definition {
        val key = word.lowercase()
        cached(key)?.let { return it }
        val senses = fetchSenses(key)
        val definition = Definition(key, senses, if (senses.isEmpty()) DefinitionSource.NINGUNA else DefinitionSource.WIKCIONARIO)
        store(definition)
        return definition
    }

    suspend fun saveOwn(word: String, text: String): Definition {
        val definition = Definition(word.lowercase(), listOf(text.trim()), DefinitionSource.USUARIO)
        store(definition)
        return definition
    }

    private suspend fun cached(key: String): Definition? = mutex.withLock { loadCache()[key] }

    private suspend fun store(definition: Definition) = mutex.withLock {
        val map = loadCache()
        map[definition.word] = definition
        withContext(Dispatchers.IO) {
            val tmp = File(file.parentFile, "definiciones.json.tmp")
            tmp.writeText(json.encodeToString(cacheSerializer, map.toMap()))
            if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
        }
    }

    private suspend fun loadCache(): MutableMap<String, Definition> {
        cache?.let { return it }
        val loaded = withContext(Dispatchers.IO) {
            if (!file.exists()) return@withContext mutableMapOf()
            runCatching {
                json.decodeFromString(cacheSerializer, file.readText()).toMutableMap()
            }.getOrElse { mutableMapOf() }
        }
        cache = loaded
        return loaded
    }

    private suspend fun fetchSenses(word: String): List<String> = withContext(Dispatchers.IO) {
        val title = URLEncoder.encode(word, "UTF-8")
        val url = URL("https://es.wiktionary.org/w/api.php?action=parse&format=json&formatversion=2&redirects=1&prop=wikitext&page=$title")
        val conn = url.openConnection() as HttpURLConnection
        conn.setRequestProperty("User-Agent", USER_AGENT)
        conn.connectTimeout = 8_000
        conn.readTimeout = 8_000
        try {
            val body = try { conn.inputStream.bufferedReader().readText() } catch (e: FileNotFoundException) { return@withContext emptyList() }
            val root = json.parseToJsonElement(body).jsonObject
            // Si la página no existe, la API responde con "error" (missingtitle).
            val wikitext = root["parse"]?.jsonObject?.get("wikitext")?.jsonPrimitive?.content ?: return@withContext emptyList()
            WiktionaryParser.spanishSenses(wikitext)
        } finally {
            conn.disconnect()
        }
    }
}
