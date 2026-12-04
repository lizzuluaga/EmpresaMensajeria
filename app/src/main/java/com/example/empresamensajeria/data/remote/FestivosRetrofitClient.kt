package com.example.empresamensajeria.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Cliente Retrofit de la API pública Nager.Date (festivos por país). */
object FestivosRetrofitClient {
    private const val BASE_URL = "https://date.nager.at/api/v3/"

    private val retrofit: Retrofit =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()

    val api: FestivosApiService = retrofit.create(FestivosApiService::class.java)
}
