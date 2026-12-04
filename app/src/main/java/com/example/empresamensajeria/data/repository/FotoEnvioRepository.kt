package com.example.empresamensajeria.data.repository

import com.example.empresamensajeria.data.local.dao.FotoEnvioDao
import com.example.empresamensajeria.data.local.entity.FotoEnvio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Fotos de los paquetes: la asociación guía → archivo vive en Room (tabla fotos_envio)
 * y el archivo en getExternalFilesDir(DIRECTORY_PICTURES).
 */
class FotoEnvioRepository(
    private val dao: FotoEnvioDao
) {
    suspend fun guardarFoto(guia: String, rutaFoto: String) {
        dao.guardar(
            FotoEnvio(
                numeroGuia = guia.trim().uppercase(),
                rutaFoto = rutaFoto,
                fecha = System.currentTimeMillis()
            )
        )
    }

    /** Ruta de la foto de la guía, o null si el envío no tiene foto. */
    fun observarRutaFoto(guia: String): Flow<String?> =
        dao.observarPorGuia(guia.trim()).map { it?.rutaFoto }

    /** Guía (en mayúsculas) → ruta de la foto, para las miniaturas del panel admin. */
    fun observarRutasPorGuia(): Flow<Map<String, String>> =
        dao.observarTodas().map { fotos ->
            fotos.associate { it.numeroGuia.uppercase() to it.rutaFoto }
        }

    /** Borra la asociación y el archivo (por ejemplo, cuando el admin elimina el envío). */
    suspend fun eliminarFoto(guia: String) {
        val foto = dao.obtenerPorGuia(guia.trim()) ?: return
        dao.eliminarPorGuia(guia.trim())
        withContext(Dispatchers.IO) { File(foto.rutaFoto).delete() }
    }

    /**
     * Borra las fotos de [directorio] que no están asociadas a ningún envío
     * (por ejemplo, si la app se cerró en medio de una cotización).
     */
    suspend fun eliminarFotosHuerfanas(directorio: File?) {
        if (directorio == null) return
        val enUso = dao.obtenerRutas().toSet()
        withContext(Dispatchers.IO) {
            directorio
                .listFiles { archivo -> archivo.name.startsWith(PREFIJO_FOTO) && archivo.name.endsWith(".jpg") }
                ?.filter { it.absolutePath !in enUso }
                ?.forEach { it.delete() }
        }
    }

    companion object {
        const val PREFIJO_FOTO = "EnviaYa_"
    }
}
