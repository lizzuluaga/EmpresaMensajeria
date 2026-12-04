package com.example.empresamensajeria.data.remote

/**
 * Mensaje tal como lo responde MockAPI.
 * Los campos son nullable porque Gson no respeta los tipos no nulos de Kotlin:
 * si un registro llega incompleto, el repositorio usa valores por defecto.
 * fecha es Any? porque en MockAPI puede llegar como número o como texto.
 */
data class MensajeDto(
    val id: String?,
    val tipo: String?,
    val guia: String?,
    val usuarioId: String?,
    val nombre: String?,
    val contacto: String?,
    val mensaje: String?,
    val estado: String?,
    val respuesta: String?,
    val fecha: Any?
)

/** Datos que se envían en POST y PUT (el id lo asigna MockAPI). */
data class MensajeRequestDto(
    val tipo: String,
    val guia: String,
    val usuarioId: String,
    val nombre: String,
    val contacto: String,
    val mensaje: String,
    val estado: String,
    val respuesta: String,
    val fecha: Long
)
