package com.example.empresamensajeria.data.repository

import com.example.empresamensajeria.data.model.EstadoMensaje
import com.example.empresamensajeria.data.model.Mensaje
import com.example.empresamensajeria.data.model.TipoMensaje
import com.example.empresamensajeria.data.remote.MensajeDto
import com.example.empresamensajeria.data.remote.MensajeRequestDto
import com.example.empresamensajeria.data.remote.MensajesApiService
import retrofit2.HttpException

/**
 * Consultas, reclamos y sugerencias en la API propia (MockAPI).
 * Las listas se devuelven de la más reciente a la más antigua.
 * Los errores (sin internet, HTTP) se lanzan y el ViewModel decide qué mostrar.
 */
class MensajeRepository(
    private val api: MensajesApiService
) {
    // ---------- GET ----------

    suspend fun getMensajes(): List<Mensaje> =
        api.getMensajes()
            .map { dto -> dto.toMensaje() }
            .sortedByDescending { it.fecha }

    suspend fun getMensajesDeUsuario(usuarioId: String): List<Mensaje> =
        sinResultadosSi404 { api.getMensajes(usuarioId = usuarioId) }
            // MockAPI filtra por "contiene": aquí se deja solo la coincidencia exacta
            .filter { it.usuarioId == usuarioId }
            .map { dto -> dto.toMensaje() }
            .sortedByDescending { it.fecha }

    suspend fun getMensajesDeGuia(guia: String): List<Mensaje> {
        val buscada = guia.trim().uppercase()
        return sinResultadosSi404 { api.getMensajes(guia = buscada) }
            .filter { it.guia.orEmpty().uppercase() == buscada }
            .map { dto -> dto.toMensaje() }
            .sortedByDescending { it.fecha }
    }

    suspend fun getMensaje(id: String): Mensaje = api.getMensaje(id).toMensaje()

    // ---------- POST / PUT / DELETE ----------

    /** Crea el mensaje ABIERTO, sin respuesta y con la fecha actual. */
    suspend fun createMensaje(
        tipo: TipoMensaje,
        guia: String,
        usuarioId: String,
        nombre: String,
        contacto: String,
        mensaje: String
    ) {
        val request = MensajeRequestDto(
            tipo = tipo.name,
            guia = guia.trim().uppercase(),
            usuarioId = usuarioId,
            nombre = nombre.trim(),
            contacto = contacto.trim(),
            mensaje = mensaje.trim(),
            estado = EstadoMensaje.ABIERTO.name,
            respuesta = "",
            fecha = System.currentTimeMillis()
        )

        api.createMensaje(request)
    }

    /** Reemplaza el mensaje completo (PUT) con los datos de [mensaje]. */
    suspend fun updateMensaje(mensaje: Mensaje) {
        api.updateMensaje(
            id = mensaje.id,
            mensaje = mensaje.toRequestDto()
        )
    }

    suspend fun deleteMensaje(id: String) {
        api.deleteMensaje(id)
    }

    // ---------- Mapeo ----------

    // Si un campo llega vacío o con un valor desconocido se usa un valor por defecto
    private fun MensajeDto.toMensaje(): Mensaje {
        return Mensaje(
            id = id.orEmpty(),
            tipo = TipoMensaje.entries.firstOrNull { it.name == tipo } ?: TipoMensaje.CONSULTA,
            guia = guia.orEmpty(),
            usuarioId = usuarioId.orEmpty(),
            nombre = nombre.orEmpty(),
            contacto = contacto.orEmpty(),
            mensaje = mensaje.orEmpty(),
            estado = EstadoMensaje.entries.firstOrNull { it.name == estado } ?: EstadoMensaje.ABIERTO,
            respuesta = respuesta.orEmpty(),
            fecha = when (val valor = fecha) {
                is Number -> valor.toLong()
                is String -> valor.toLongOrNull() ?: valor.toDoubleOrNull()?.toLong() ?: 0L
                else -> 0L
            }
        )
    }

    private fun Mensaje.toRequestDto(): MensajeRequestDto {
        return MensajeRequestDto(
            tipo = tipo.name,
            guia = guia.trim().uppercase(),
            usuarioId = usuarioId,
            nombre = nombre.trim(),
            contacto = contacto.trim(),
            mensaje = mensaje.trim(),
            estado = estado.name,
            respuesta = respuesta.trim(),
            fecha = fecha
        )
    }

    // Algunas versiones de MockAPI responden 404 cuando un filtro no encuentra nada
    private suspend fun sinResultadosSi404(consulta: suspend () -> List<MensajeDto>): List<MensajeDto> =
        try {
            consulta()
        } catch (e: HttpException) {
            if (e.code() == 404) emptyList() else throw e
        }
}
