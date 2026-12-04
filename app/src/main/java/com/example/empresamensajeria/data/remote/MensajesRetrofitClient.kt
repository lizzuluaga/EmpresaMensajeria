package com.example.empresamensajeria.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Cliente Retrofit de la API propia de EnviaYa en MockAPI (consultas, reclamos y sugerencias). */
object MensajesRetrofitClient {
    private const val BASE_URL = "https://6b124b87346a7b14ea74cbdf.mockapi.io/"

    private val retrofit: Retrofit =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()

    val api: MensajesApiService = retrofit.create(MensajesApiService::class.java)
}
