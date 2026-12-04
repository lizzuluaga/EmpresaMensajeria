package com.example.empresamensajeria.data.model

/**
 * Festivo ya validado, listo para usar en la app.
 * fecha: "yyyy-MM-dd" (se usa como clave para comparar días).
 * nombre: nombre en español (localName de la API), por ejemplo "La Inmaculada Concepción".
 */
data class Festivo(
    val fecha: String,
    val nombre: String
)
