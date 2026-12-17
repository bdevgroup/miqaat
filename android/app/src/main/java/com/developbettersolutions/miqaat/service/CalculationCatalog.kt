package com.developbettersolutions.miqaat.service

/**
 * Selectable calculation methods and madhabs, mirroring the iOS
 * `CalculationCatalog` / desktop `CALCULATION_METHODS`. Ids are Aladhan method
 * ids; the computation for each is handled by the `:core` adhan port (parity
 * tested against the desktop).
 */
object CalculationCatalog {
    const val CUSTOM_METHOD_ID = 0

    data class Method(val id: Int, val name: String)
    data class Madhab(val id: Int, val name: String, val note: String)

    val methods: List<Method> = listOf(
        Method(3, "Muslim World League"),
        Method(2, "Islamic Society of North America (ISNA)"),
        Method(5, "Egyptian General Authority"),
        Method(4, "Umm Al-Qura University, Makkah"),
        Method(1, "University of Islamic Sciences, Karachi"),
        Method(7, "Institute of Geophysics, Tehran"),
        Method(8, "Gulf Region"),
        Method(9, "Kuwait"),
        Method(10, "Qatar"),
        Method(11, "Majlis Ugama Islam Singapura"),
        Method(12, "Union Organization Islamic de France"),
        Method(13, "Diyanet İşleri Başkanlığı (Turkey)"),
        Method(15, "Moonsighting Committee"),
        Method(CUSTOM_METHOD_ID, "Custom (user-defined angles)"),
    )

    val madhabs: List<Madhab> = listOf(
        Madhab(0, "Shafi, Maliki, Hanbali", "Shadow length 1x object"),
        Madhab(1, "Hanafi", "Shadow length 2x object"),
    )

    fun methodName(id: Int): String = methods.firstOrNull { it.id == id }?.name ?: "Muslim World League"
    fun madhabName(id: Int): String = madhabs.firstOrNull { it.id == id }?.name ?: madhabs[0].name
}
