package com.ajaimestv.getsomehead.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RarityAndDefinitionTest {

    @Test
    fun `cortes de warcraft logs`() {
        assertEquals(Tier.COMUN, Tier.forPercentile(0))
        assertEquals(Tier.COMUN, Tier.forPercentile(24))
        assertEquals(Tier.POCO_COMUN, Tier.forPercentile(25))
        assertEquals(Tier.RARA, Tier.forPercentile(50))
        assertEquals(Tier.EPICA, Tier.forPercentile(75))
        assertEquals(Tier.EPICA, Tier.forPercentile(94))
        assertEquals(Tier.MITICO, Tier.forPercentile(95))
        assertEquals(Tier.MITICO, Tier.forPercentile(98))
        assertEquals(Tier.LEGENDARIO, Tier.forPercentile(99))
        assertEquals(Tier.CR7, Tier.forPercentile(100))
    }

    @Test
    fun `la mas usada es percentil 0 y la mas rara 100`() {
        val table = WordFrequency.parse(sequenceOf("casa\t5.5", "pepino\t3.4", "templete\t2.6"))
        assertEquals(0, table["casa"]!!.percentile)
        assertEquals(50, table["pepino"]!!.percentile)
        assertEquals(100, table["templete"]!!.percentile)
        assertEquals(Tier.CR7, table["templete"]!!.tier)
        // Zipf 3,4 → 10^0,4 ≈ 2,5 veces por millón.
        assertEquals(2.51, table["pepino"]!!.perMillion!!, 0.01)
    }

    @Test
    fun `cr7 solo es el 0,1 por ciento mas raro`() {
        val n = 14034
        val table = WordFrequency.parse((0 until n).asSequence().map { "p$it\t${10.0 - it * 0.0005}" })
        val cr7 = table.values.count { it.tier == Tier.CR7 }
        assertEquals(15, cr7)
        assertTrue(table.values.filter { it.tier != Tier.CR7 }.all { it.percentile!! <= 99 })
        assertEquals(Tier.LEGENDARIO, table["p${n - 16}"]!!.tier)
        assertEquals(99, table["p${n - 16}"]!!.percentile)
    }

    private val sample = """
        == {{lengua|es}} ==
        {{pron-graf}}

        === Etimología ===
        {{etimología|la|pepo}}.

        === {{sustantivo masculino|es}} ===
        {{inflect.es.sust.reg}}

        ;1 {{csem|botánica}}: [[planta|Planta]] [[herbáceo|herbácea]] anual de la familia de las [[cucurbitáceas]]<ref>Real Academia</ref>.
        {{uso|coloquial}}
        ;2: [[fruto|Fruto]] de la planta del pepino ('''1''').
        ;3 {{csem|figurado}}: {{plm|cosa}} de poco o ningún valor.

        == {{lengua|pt}} ==
        ;1: Pepino em português.
    """.trimIndent()

    @Test
    fun `lee las definiciones en español de wikcionario`() {
        val senses = WiktionaryParser.spanishSenses(sample)
        assertEquals(
            listOf(
                "Planta herbácea anual de la familia de las cucurbitáceas.",
                "Fruto de la planta del pepino (1).",
                "Cosa de poco o ningún valor.",
            ),
            senses,
        )
    }

    @Test
    fun `sin seccion en español no hay definicion`() {
        assertTrue(WiktionaryParser.spanishSenses("== {{lengua|en}} ==\n;1: Something.").isEmpty())
    }
}
