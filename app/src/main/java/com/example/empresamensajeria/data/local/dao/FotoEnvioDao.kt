package com.example.empresamensajeria.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.empresamensajeria.data.local.entity.FotoEnvio
import kotlinx.coroutines.flow.Flow

@Dao
interface FotoEnvioDao {

    // Una sola foto por guía: si ya había una, se reemplaza
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(foto: FotoEnvio)

    // Para Rastrear: la guía se compara sin importar mayúsculas
    @Query("SELECT * FROM fotos_envio WHERE numeroGuia = :guia COLLATE NOCASE LIMIT 1")
    fun observarPorGuia(guia: String): Flow<FotoEnvio?>

    @Query("SELECT * FROM fotos_envio WHERE numeroGuia = :guia COLLATE NOCASE LIMIT 1")
    suspend fun obtenerPorGuia(guia: String): FotoEnvio?

    // Para las miniaturas del panel admin
    @Query("SELECT * FROM fotos_envio")
    fun observarTodas(): Flow<List<FotoEnvio>>

    @Query("SELECT rutaFoto FROM fotos_envio")
    suspend fun obtenerRutas(): List<String>

    @Query("DELETE FROM fotos_envio WHERE numeroGuia = :guia COLLATE NOCASE")
    suspend fun eliminarPorGuia(guia: String)
}
