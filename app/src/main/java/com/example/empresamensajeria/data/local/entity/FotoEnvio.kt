package com.example.empresamensajeria.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Foto del paquete asociada a un envío por su número de guía.
 * Es una tabla aparte y sin llave foránea a "envios": así la asociación no depende de dónde
 * se guarde el envío (hoy en Room, más adelante en una API).
 */
@Entity(tableName = "fotos_envio")
data class FotoEnvio(
    // "EY" + número, por ejemplo EY1006
    @PrimaryKey
    val numeroGuia: String,
    // Ruta absoluta del archivo en getExternalFilesDir(DIRECTORY_PICTURES)
    val rutaFoto: String,
    // Milisegundos
    val fecha: Long
)
