package com.example.empresamensajeria.data.model

/** Tipo de mensaje que el cliente envía desde Contáctanos. Se guarda en la API como texto (name). */
enum class TipoMensaje(val etiqueta: String) {
    CONSULTA("Consulta"),
    RECLAMO("Reclamo"),
    SUGERENCIA("Sugerencia")
}

/** Estado de atención del mensaje. Se guarda en la API como texto (name). */
enum class EstadoMensaje(val etiqueta: String) {
    ABIERTO("Abierto"),
    EN_REVISION("En revisión"),
    RESUELTO("Resuelto")
}

/**
 * Mensaje (consulta, reclamo o sugerencia) guardado en la API propia de EnviaYa (MockAPI).
 * guia y usuarioId quedan vacíos cuando no se usaron.
 */
data class Mensaje(
    val id: String,
    val tipo: TipoMensaje,
    val guia: String,
    val usuarioId: String,
    val nombre: String,
    val contacto: String,
    val mensaje: String,
    val estado: EstadoMensaje,
    // Respuesta de EnviaYa (vacía mientras no se responde)
    val respuesta: String,
    // Milisegundos
    val fecha: Long
)
