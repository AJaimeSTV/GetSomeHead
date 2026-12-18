package com.ajaimestv.getsomehead.data

/** Convierte lo que escribe o pega el usuario ("melón, botijo,  pepino") en palabras limpias. */
fun parseWords(input: String): List<String> =
    input.split(',', ';', '\n')
        .map { it.trim().replace(Regex("\\s+"), " ").lowercase() }
        .filter { it.isNotEmpty() }
        .distinct()
