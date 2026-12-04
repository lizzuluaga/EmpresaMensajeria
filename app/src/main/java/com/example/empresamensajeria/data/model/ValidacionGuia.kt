package com.example.empresamensajeria.data.model

import com.example.empresamensajeria.data.local.entity.EstadoEnvio

/**
 * Regla para usar una guía en Contáctanos (sin cuenta obligatoria).
 * Una guía es válida si existe en Room (los envíos eliminados ya no existen) y
 * está en curso, o fue entregada hace como máximo [DIAS_DESPUES_DE_ENTREGA] días.
 * Lógica pura (sin Android ni Room) para poder probarla con pruebas unitarias.
 */
object ValidacionGuia {

    const val DIAS_DESPUES_DE_ENTREGA = 15
    private const val DIA_MS = 24 * 60 * 60 * 1000L

    const val ERROR_NO_EXISTE = "Esta guía no existe"
    const val ERROR_VENCIDA = "Esta guía ya no admite solicitudes"

    /**
     * Devuelve null si la guía es válida, o el mensaje de error.
     * @param estado estado del envío, o null si la guía no existe.
     * @param fechaEntrega fecha del último movimiento (la entrega) en milisegundos;
     *        si no hay movimientos, la fecha del envío.
     */
    fun validar(estado: EstadoEnvio?, fechaEntrega: Long, ahora: Long): String? = when {
        estado == null -> ERROR_NO_EXISTE
        estado != EstadoEnvio.ENTREGADO -> null
        ahora - fechaEntrega > DIAS_DESPUES_DE_ENTREGA * DIA_MS -> ERROR_VENCIDA
        else -> null
    }
}
