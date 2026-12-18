package com.ajaimestv.getsomehead.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.pow

/**
 * Los tiers de rareza, con los mismos cortes y colores que Warcraft Logs (decisión de Alberto).
 * [from] = percentil de rareza donde empieza (0 = la palabra más usada, 100 = las más raras).
 */
enum class Tier(val label: String, val from: Int, val color: Long) {
    COMUN("Común", 0, 0xFF666666),
    POCO_COMUN("Poco común", 25, 0xFF1EFF00),
    RARA("Rara", 50, 0xFF0070FF),
    EPICA("Épica", 75, 0xFFA335EE),
    LEGENDARIA("Legendaria", 95, 0xFFFF8000),
    ASTRAL("Astral", 99, 0xFFE268A8),
    ARTEFACTO("Artefacto", 100, 0xFFE5CC80);

    /** Las tres más altas brillan; las dos últimas, además, con brillo animado. */
    val shines: Boolean get() = this >= LEGENDARIA
    val animated: Boolean get() = this >= ASTRAL

    companion object {
        fun forPercentile(p: Int): Tier = entries.last { p >= it.from }
    }
}

/**
 * Lo rara que es una palabra. [percentile] va de 0 (la más usada) a 100 (las más raras) dentro de
 * la librería General, redondeado como en Warcraft Logs. [perMillion]: veces por millón de palabras.
 */
data class WordRarity(val tier: Tier, val percentile: Int, val perMillion: Double) {
    companion object {
        fun fromZipf(rankIndex: Int, total: Int, zipf: Double): WordRarity {
            val p = if (total <= 1) 0 else Math.round(rankIndex * 100.0 / (total - 1)).toInt()
            // Zipf = log10(veces por cada mil millones de palabras).
            return WordRarity(Tier.forPercentile(p), p, 10.0.pow(zipf - 3))
        }
    }
}

/** Frecuencias de uso de las palabras de la General (wordfreq), ordenadas de más a menos usada. */
object WordFrequency {
    @Volatile private var table: Map<String, WordRarity>? = null

    fun parse(lines: Sequence<String>): Map<String, WordRarity> {
        val rows = lines.mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size == 2) parts[0] to (parts[1].toDoubleOrNull() ?: 0.0) else null
        }.toList().sortedByDescending { it.second }
        return rows.withIndex().associate { (i, row) -> row.first to WordRarity.fromZipf(i, rows.size, row.second) }
    }

    suspend fun load(context: Context): Map<String, WordRarity> {
        table?.let { return it }
        return withContext(Dispatchers.IO) {
            context.assets.open("librerias/frecuencias.tsv").bufferedReader().useLines { parse(it) }
        }.also { table = it }
    }

    fun loaded(): Map<String, WordRarity> = table.orEmpty()
}
