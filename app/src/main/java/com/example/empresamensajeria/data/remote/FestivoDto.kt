package com.example.empresamensajeria.data.remote

/**
 * Un festivo tal como lo responde Nager.Date:
 * {"date":"2026-12-08","localName":"La Inmaculada Concepción","name":"Immaculate Conception", ...}
 * Los campos son nullable porque Gson no respeta los tipos no nulos de Kotlin.
 */
data class FestivoDto(
    val date: String?,
    val localName: String?,
    val name: String?
)
