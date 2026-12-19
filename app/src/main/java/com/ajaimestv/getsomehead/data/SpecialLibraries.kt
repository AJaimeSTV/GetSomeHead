package com.ajaimestv.getsomehead.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Un cabezario temático (Navidad…), tal como viene en contenido/tematicos/catalogo.json.
 *
 * Están pensados para que algunos sean de pago más adelante: [premium] marca los que lo serán
 * y [productId] será su producto en Google Play. [themeId] servirá para cambiar el aspecto de la app.
 */
@Serializable
data class SpecialLibraryInfo(
    val id: String,
    @SerialName("nombre") val name: String,
    @SerialName("archivo") val file: String,
    @SerialName("descripcion") val description: String = "",
    @SerialName("de_pago") val premium: Boolean = false,
    @SerialName("producto") val productId: String? = null,
    @SerialName("tema") val themeId: String? = null,
    /** Nombres propios de los 7 tiers en este temático, del más común al más raro. */
    @SerialName("tiers") val tierNames: List<String>? = null,
) {
    /** Nombre del tier en este temático (o el normal si el temático no lo cambia). */
    fun tierLabel(tier: Tier): String = tierNames?.getOrNull(tier.ordinal)?.takeIf { it.isNotBlank() } ?: tier.label

    val library: Library get() = Library(id, name, LibraryKind.SPECIAL)
}

/** Los temáticos con sus palabras y el tier que Alberto le pone a cada una (si se lo pone). */
data class SpecialCatalog(
    val entries: List<SpecialLibraryInfo>,
    val words: Map<String, List<String>>,
    val tiers: Map<String, Map<String, Tier>> = emptyMap(),
) {
    fun visible(): List<SpecialLibraryInfo> = entries.filter { SpecialLibraries.isUnlocked(it) && words[it.id].orEmpty().isNotEmpty() }
}

/**
 * Los cabezarios temáticos se editan en el repositorio (carpeta contenido/tematicos) sin sacar versión:
 * la app los descarga de GitHub al abrirse y guarda la última copia. Si no hay internet ni copia,
 * usa la que viene dentro de la APK.
 */
object SpecialLibraries {
    private const val TAG = "Tematicos"
    const val REMOTE_BASE = "https://raw.githubusercontent.com/AJaimeSTV/GetSomeHead/main/contenido/tematicos/"
    private const val ASSET_DIR = "tematicos/"
    private const val CATALOG = "catalogo.json"
    private const val MAX_BYTES = 1_000_000

    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private val _catalog = MutableStateFlow(SpecialCatalog(emptyList(), emptyMap()))
    val catalog: StateFlow<SpecialCatalog> = _catalog.asStateFlow()
    private var loaded = false

    val ids: Set<String> get() = _catalog.value.entries.map { it.id }.toSet()

    fun byId(id: String): SpecialLibraryInfo? = _catalog.value.entries.find { it.id == id }

    fun wordsOf(id: String): List<String> = _catalog.value.words[id].orEmpty()

    /**
     * Tier de una palabra de un temático, con el nombre propio de ese temático.
     * En los temáticos los tiers los pone Alberto a mano; si una palabra no lo lleva, no se muestra.
     */
    fun rarityOf(libraryId: String, word: String): WordRarity? {
        val info = byId(libraryId) ?: return null
        val tier = _catalog.value.tiers[libraryId]?.get(word.trim().lowercase()) ?: return null
        return WordRarity(tier, percentile = null, perMillion = null, label = info.tierLabel(tier))
    }

    /** Cuando haya compras, aquí se mirará si el usuario lo ha comprado. Por ahora, todos gratis. */
    @Suppress("UNUSED_PARAMETER")
    fun isUnlocked(info: SpecialLibraryInfo): Boolean = true

    fun parseCatalog(text: String): List<SpecialLibraryInfo> =
        json.decodeFromString(ListSerializer(SpecialLibraryInfo.serializer()), text)
            .filter { it.id.isNotBlank() && it.name.isNotBlank() && it.file.isNotBlank() }
            .distinctBy { it.id }

    /** Una palabra por línea. Opcional: "palabra | tier", con el nombre del tier, el normal o un número del 1 al 7. */
    fun parseWordList(text: String, info: SpecialLibraryInfo? = null): Pair<List<String>, Map<String, Tier>> {
        val words = mutableListOf<String>()
        val tiers = mutableMapOf<String, Tier>()
        text.lineSequence().forEach { line ->
            val parts = line.split('|', limit = 2)
            val word = parts[0].trim().lowercase()
            if (word.isEmpty() || word.startsWith("#") || word in tiers.keys || word in words) return@forEach
            words += word
            parts.getOrNull(1)?.let { parseTier(it, info) }?.let { tiers[word] = it }
        }
        return words to tiers
    }

    fun parseTier(text: String, info: SpecialLibraryInfo?): Tier? {
        val key = normalize(text)
        if (key.isEmpty()) return null
        key.toIntOrNull()?.let { return Tier.entries.getOrNull(it - 1) }
        info?.tierNames?.forEachIndexed { i, name -> if (normalize(name) == key) return Tier.entries.getOrNull(i) }
        return Tier.entries.find { normalize(it.label) == key || normalize(it.name) == key }
    }

    private fun normalize(s: String): String =
        java.text.Normalizer.normalize(s.trim().lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("[^a-z0-9]+"), " ").trim()

    /** Carga la copia guardada (o la de la APK) si aún no se ha cargado. */
    suspend fun ensureLoaded(context: Context) = mutex.withLock {
        if (loaded) return@withLock
        val cache = cacheDir(context)
        val fromCache = runCatching { read { name -> File(cache, name).takeIf { it.exists() }?.readText() } }.getOrNull()
        _catalog.value = fromCache ?: runCatching {
            read { name -> runCatching { context.assets.open(ASSET_DIR + name).bufferedReader().readText() }.getOrNull() }
        }.getOrNull() ?: SpecialCatalog(emptyList(), emptyMap())
        loaded = true
    }

    /** Descarga la última versión de GitHub. Si algo falla, se queda la que había. */
    suspend fun refreshFromNetwork(context: Context): Boolean {
        ensureLoaded(context)
        val downloaded = withContext(Dispatchers.IO) {
            runCatching {
                val files = mutableMapOf<String, String>()
                val catalogText = download(CATALOG)
                files[CATALOG] = catalogText
                val catalog = read { name -> if (name == CATALOG) catalogText else download(name).also { files[name] = it } }
                    ?: error("Catálogo vacío")
                catalog to files
            }.onFailure { Log.w(TAG, "No se pudieron descargar los temáticos", it) }.getOrNull()
        } ?: return false
        val (catalog, files) = downloaded
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val dir = cacheDir(context).apply { deleteRecursively(); mkdirs() }
                files.forEach { (name, text) -> File(dir, name).writeText(text) }
            }
            _catalog.value = catalog
        }
        return true
    }

    /** Lee el catálogo y las palabras de cada temático con [source] (nombre de archivo → texto). */
    private inline fun read(source: (String) -> String?): SpecialCatalog? {
        val entries = parseCatalog(source(CATALOG) ?: return null)
        val parsed = entries.associate { it.id to parseWordList(source(it.file).orEmpty(), it) }
        return SpecialCatalog(entries, parsed.mapValues { it.value.first }, parsed.mapValues { it.value.second })
    }

    private fun cacheDir(context: Context) = File(context.filesDir, "tematicos")

    private fun download(name: String): String {
        require(Regex("[A-Za-z0-9_.-]+").matches(name)) { "Nombre de archivo no válido: $name" }
        val conn = URL(REMOTE_BASE + name).openConnection() as HttpURLConnection
        conn.connectTimeout = 8_000
        conn.readTimeout = 8_000
        conn.useCaches = false
        try {
            check(conn.responseCode == 200) { "HTTP ${conn.responseCode} en $name" }
            val bytes = conn.inputStream.use { it.readNBytes(MAX_BYTES + 1) }
            check(bytes.size <= MAX_BYTES) { "$name es demasiado grande" }
            return bytes.toString(Charsets.UTF_8)
        } finally {
            conn.disconnect()
        }
    }
}
