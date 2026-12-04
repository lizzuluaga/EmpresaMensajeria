package com.example.empresamensajeria.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface MensajesApiService {

    // Todos los mensajes, o filtrados por usuario o por guía.
    // Los parámetros null no se envían. MockAPI filtra por "contiene", por eso el
    // repositorio vuelve a filtrar por igualdad exacta.
    @GET("mensajes")
    suspend fun getMensajes(
        @Query("usuarioId") usuarioId: String? = null,
        @Query("guia") guia: String? = null
    ): List<MensajeDto>

    // Un mensaje: se usa para revisar que siga ABIERTO antes de que el cliente lo edite o cancele
    @GET("mensajes/{id}")
    suspend fun getMensaje(
        @Path("id") id: String
    ): MensajeDto

    @POST("mensajes")
    suspend fun createMensaje(
        @Body mensaje: MensajeRequestDto
    ): MensajeDto

    @PUT("mensajes/{id}")
    suspend fun updateMensaje(
        @Path("id") id: String,
        @Body mensaje: MensajeRequestDto
    ): MensajeDto

    @DELETE("mensajes/{id}")
    suspend fun deleteMensaje(
        @Path("id") id: String
    ): MensajeDto
}
