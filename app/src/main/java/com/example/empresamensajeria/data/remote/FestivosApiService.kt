package com.example.empresamensajeria.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

interface FestivosApiService {
    // GET https://date.nager.at/api/v3/PublicHolidays/{anio}/CO
    // Si la API responde con un código de error, Retrofit lanza HttpException.
    @GET("PublicHolidays/{anio}/{pais}")
    suspend fun getFestivos(
        @Path("anio") anio: Int,
        @Path("pais") pais: String = "CO"
    ): List<FestivoDto>
}
