package com.ajaimestv.getsomehead.data

import androidx.annotation.DrawableRes
import com.ajaimestv.getsomehead.R

/**
 * Un tema: el aspecto de la app (colores, adornos, tarjeta). Los temas van por grupos, uno por cabezario
 * relacionado (Navidad, Verano…), más el grupo Estándar. Los de un temático serán de pago en el futuro,
 * como su cabezario.
 */
data class AppTheme(
    val id: String,
    val name: String,
    val description: String,
    @DrawableRes val preview: Int,
    /** Si ya se puede usar. Los que aún se están diseñando salen en la lista pero no se pueden elegir. */
    val ready: Boolean,
)

data class ThemeGroup(
    val id: String,
    val name: String,
    /** El cabezario temático con el que va el grupo (null en Estándar). */
    val libraryId: String?,
    val themes: List<AppTheme>,
)

object Themes {
    const val DEFAULT_ID = "clasico"

    val groups: List<ThemeGroup> = listOf(
        ThemeGroup(
            "estandar", "Estándar", null,
            listOf(AppTheme(DEFAULT_ID, "Clásico", "La hoja de calendario de siempre", R.drawable.tema_clasico, ready = true)),
        ),
        ThemeGroup(
            "navidad", "Navidad", "navidad",
            listOf(
                AppTheme("luces", "Luces y espumillón", "Guirnalda de bombillas y nieve", R.drawable.tema_luces, ready = false),
                AppTheme("el_gordo", "El Gordo", "Un décimo de lotería", R.drawable.tema_gordo, ready = false),
                AppTheme("campanadas", "Campanadas", "Uvas, reloj y dorados", R.drawable.tema_campanadas, ready = false),
            ),
        ),
    )

    val all: List<AppTheme> get() = groups.flatMap { it.themes }

    fun byId(id: String): AppTheme? = all.find { it.id == id }
}
