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
    /** Miniatura (la pantalla antes de revelar). Null en los que aún se diseñan: se ve una tarjeta oculta. */
    @DrawableRes val preview: Int?,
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
            listOf(AppTheme(DEFAULT_ID, "Clásico", "Sin quebraderos de cabeza", R.drawable.tema_clasico, ready = true)),
        ),
        ThemeGroup(
            "navidad", "Navideño", "navidad",
            listOf(
                AppTheme("navidad-blanca", "Blanca Navidad", "Nieve, espumillón y papel de regalo", R.drawable.tema_blanca_navidad, ready = true),
                AppTheme("el_gordo", "El Gordo", "Un décimo de lotería", null, ready = false),
                AppTheme("campanadas", "Campanadas", "Uvas, reloj y dorados", null, ready = false),
            ),
        ),
    )

    val all: List<AppTheme> get() = groups.flatMap { it.themes }

    fun byId(id: String): AppTheme? = all.find { it.id == id }
}
