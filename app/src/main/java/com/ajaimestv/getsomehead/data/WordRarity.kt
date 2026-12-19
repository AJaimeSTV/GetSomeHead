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
    MITICO("Mítico", 95, 0xFFFF8000),
    LEGENDARIO("Legendario", 99, 0xFFE268A8),
    CR7("CR7 EL BICHO", 100, 0xFFE5CC80);

    /** Las tres más altas brillan; las dos últimas, además, con brillo animado. */
    val shines: Boolean get() = this >= MITICO
    val animated: Boolean get() = this >= LEGENDARIO

    companion object {
        fun forPercentile(p: Int): Tier = entries.last { p >= it.from }
    }
}

/**
 * Lo rara que es una palabra. [percentile] va de 0 (la más usada) a 100 (las más raras) dentro de
 * la librería General, redondeado como en Warcraft Logs. [perMillion]: veces por millón de palabras.
 */
data class WordRarity(
    val tier: Tier,
    /** Null en los temáticos (ahí el tier lo pone Alberto a mano). */
    val percentile: Int?,
    val perMillion: Double?,
    /** Nombre propio del tier en un temático; si es null, el normal. */
    val label: String? = null,
) {
    val displayLabel: String get() = label ?: tier.label

    companion object {
        /**
         * El tier de la palabra de un día: en los temáticos, el que Alberto le puso a mano (con el nombre
         * propio del temático, o ninguno); en el resto, el que sale de su frecuencia de uso.
         */
        fun of(daily: DailyWord, general: Map<String, WordRarity>): WordRarity? =
            if (SpecialLibraries.byId(daily.libraryId) != null) SpecialLibraries.rarityOf(daily.libraryId, daily.word)
            else general[daily.word.lowercase()]

        /** CR7 EL BICHO: solo el 0,1 % más raro (decisión de Alberto). */
        const val CR7_FRACTION = 0.001

        fun fromZipf(rankIndex: Int, total: Int, zipf: Double): WordRarity {
            val q = if (total <= 1) 0.0 else rankIndex.toDouble() / (total - 1)
            val perMillion = 10.0.pow(zipf - 3) // Zipf = log10(veces por cada mil millones de palabras).
            if (q >= 1 - CR7_FRACTION) return WordRarity(Tier.CR7, 100, perMillion)
            // Las demás nunca llegan a 100, igual que en Warcraft Logs.
            val p = Math.round(q * 100).toInt().coerceAtMost(99)
            return WordRarity(Tier.forPercentile(p), p, perMillion)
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
