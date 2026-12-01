package com.example.empresamensajeria

import android.app.Application
import com.example.empresamensajeria.data.local.EnviaYaDatabase
import com.example.empresamensajeria.data.remote.ClienteRetrofit
import com.example.empresamensajeria.data.remote.festivos.FestivosApi
import com.example.empresamensajeria.data.repository.AdminRepository
import com.example.empresamensajeria.data.repository.BodegaRepository
import com.example.empresamensajeria.data.repository.EnvioRepository
import com.example.empresamensajeria.data.repository.FestivosRepository
import com.example.empresamensajeria.data.session.SesionRepository

/**
 * Contenedor sencillo de dependencias (sin Hilt).
 * Todo se crea la primera vez que se usa y vive mientras viva la app.
 */
class EnviaYaApplication : Application() {

    val database: EnviaYaDatabase by lazy { EnviaYaDatabase.getDatabase(this) }

    val bodegaRepository: BodegaRepository by lazy { BodegaRepository(database) }

    val envioRepository: EnvioRepository by lazy { EnvioRepository(database) }

    val adminRepository: AdminRepository by lazy { AdminRepository(database.administradorDao()) }

    val sesionRepository: SesionRepository by lazy { SesionRepository(this) }

    // API externa de festivos (Retrofit). Vive mientras viva la app, así su caché de años también.
    val festivosRepository: FestivosRepository by lazy {
        FestivosRepository(
            ClienteRetrofit.crear(ClienteRetrofit.URL_NAGER_DATE).create(FestivosApi::class.java)
        )
    }
}
