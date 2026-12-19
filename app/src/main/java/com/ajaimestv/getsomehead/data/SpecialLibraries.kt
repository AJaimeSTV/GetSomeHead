package com.ajaimestv.getsomehead.data

/**
 * Cabezarios temáticos que vienen con la app (los añade Alberto para todos).
 *
 * Están pensados para que algunos sean de pago más adelante: [premium] marca los que lo serán
 * y [productId] será su producto en Google Play. De momento todos están desbloqueados
 * (ver [isUnlocked]). [themeId] servirá para cambiar el aspecto de la app con ese cabezario.
 */
data class SpecialLibraryInfo(
    val id: String,
    val name: String,
    /** Archivo de palabras dentro de assets/, una por línea. */
    val asset: String,
    val description: String,
    val premium: Boolean = false,
    val productId: String? = null,
    val themeId: String? = null,
) {
    val library: Library get() = Library(id, name, LibraryKind.SPECIAL)
}

object SpecialLibraries {

    val all: List<SpecialLibraryInfo> = listOf(
        SpecialLibraryInfo(
            id = "navidad",
            name = "Navidad",
            asset = "librerias/navidad.txt",
            description = "Turrones, villancicos y cuñados",
            premium = true,
            productId = "cabezario_navidad",
            themeId = "navidad",
        ),
    )

    val ids: Set<String> get() = all.map { it.id }.toSet()

    fun byId(id: String): SpecialLibraryInfo? = all.find { it.id == id }

    /** Cuando haya compras, aquí se mirará si el usuario lo ha comprado. Por ahora, todos gratis. */
    @Suppress("UNUSED_PARAMETER")
    fun isUnlocked(info: SpecialLibraryInfo): Boolean = true
}
