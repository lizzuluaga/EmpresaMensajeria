package com.example.empresamensajeria

import android.app.Application
import com.example.empresamensajeria.data.local.EnviaYaDatabase
import com.example.empresamensajeria.data.remote.FestivosRetrofitClient
import com.example.empresamensajeria.data.repository.AdminRepository
import com.example.empresamensajeria.data.repository.BodegaRepository
import com.example.empresamensajeria.data.repository.EnvioRepository
import com.example.empresamensajeria.data.repository.FestivosRepository
import com.example.empresamensajeria.data.repository.FotoEnvioRepository
import com.example.empresamensajeria.data.repository.MensajeRepository
import com.example.empresamensajeria.data.remote.MensajesRetrofitClient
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

    // Fotos de los paquetes (tabla fotos_envio + archivos en DIRECTORY_PICTURES)
    val fotoEnvioRepository: FotoEnvioRepository by lazy { FotoEnvioRepository(database.fotoEnvioDao()) }

    // API propia en MockAPI: consultas, reclamos y sugerencias (CRUD remoto)
    val mensajeRepository: MensajeRepository by lazy { MensajeRepository(MensajesRetrofitClient.api) }

    // API externa de festivos (Retrofit). Vive mientras viva la app, así su caché de años también
    // (si se creara en MainActivity, la caché se perdería al rotar la pantalla).
    val festivosRepository: FestivosRepository by lazy {
        FestivosRepository(FestivosRetrofitClient.api)
    }
}
