package com.example.empresamensajeria.ui.viewmodel

import retrofit2.HttpException
import java.io.IOException

/** Texto claro para el usuario según el error de la API de mensajes. */
internal fun mensajeDeErrorApi(e: Exception): String = when {
    // Sin internet, tiempo de espera agotado, servidor inalcanzable
    e is IOException ->
        "Sin conexión a internet. Revisa tu conexión e intenta de nuevo."
    e is HttpException && e.code() == 404 ->
        "Este mensaje ya no existe; puede que se haya eliminado."
    e is HttpException ->
        "El servidor de mensajes respondió con un error (${e.code()}). Intenta más tarde."
    else ->
        "No fue posible completar la operación. Intenta de nuevo."
}

internal const val ERROR_YA_NO_ESTA_ABIERTO =
    "Este mensaje ya está en revisión por EnviaYa y no se puede modificar."
