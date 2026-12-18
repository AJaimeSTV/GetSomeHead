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
        assertEquals(Tier.LEGENDARIA, Tier.forPercentile(95))
        assertEquals(Tier.LEGENDARIA, Tier.forPercentile(98))
        assertEquals(Tier.ASTRAL, Tier.forPercentile(99))
        assertEquals(Tier.ARTEFACTO, Tier.forPercentile(100))
    }

    @Test
    fun `la mas usada es percentil 0 y la mas rara 100`() {
        val table = WordFrequency.parse(sequenceOf("casa\t5.5", "pepino\t3.4", "templete\t2.6"))
        assertEquals(0, table["casa"]!!.percentile)
        assertEquals(50, table["pepino"]!!.percentile)
        assertEquals(100, table["templete"]!!.percentile)
        assertEquals(Tier.ARTEFACTO, table["templete"]!!.tier)
        // Zipf 3,4 → 10^0,4 ≈ 2,5 veces por millón.
        assertEquals(2.51, table["pepino"]!!.perMillion, 0.01)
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
