package com.example.empresamensajeria.data.repository

import com.example.empresamensajeria.data.model.Festivo
import com.example.empresamensajeria.data.remote.FestivoDto
import com.example.empresamensajeria.data.remote.FestivosApiService
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Festivos de Colombia desde Nager.Date.
 * - Guarda en memoria los años ya consultados, así no se repiten llamadas.
 * - Un Mutex evita dos peticiones iguales al mismo tiempo (por ejemplo, varios toques seguidos).
 * - Solo se guardan en caché las respuestas buenas; un error o una lista vacía se vuelve a intentar.
 * Los errores (sin internet, código HTTP de error, lista vacía) se lanzan como excepción
 * y el ViewModel decide qué mostrar.
 */
class FestivosRepository(
    private val api: FestivosApiService
) {
    private val cache = mutableMapOf<Int, List<Festivo>>()
    private val mutex = Mutex()

    suspend fun getFestivos(anios: Set<Int>): List<Festivo> = mutex.withLock {
        val todos = mutableListOf<Festivo>()
        for (anio in anios.sorted()) {
            // Si falla cualquiera de los años se lanza la excepción:
            // no se puede verificar el rango completo
            todos += cache[anio] ?: consultarAnio(anio).also { cache[anio] = it }
        }
        todos
    }

    private suspend fun consultarAnio(anio: Int): List<Festivo> {
        val festivos = api.getFestivos(anio).mapNotNull { dto -> dto.toFestivo() }
        // La API respondió bien pero sin datos: se trata igual que un error (sin verificar festivos)
        check(festivos.isNotEmpty()) { MENSAJE_SIN_DATOS }
        return festivos
    }

    // Se descartan los registros incompletos o con fecha mal formada
    private fun FestivoDto.toFestivo(): Festivo? {
        val fecha = date?.takeIf { FORMATO_FECHA.matches(it) } ?: return null
        return Festivo(
            fecha = fecha,
            nombre = localName ?: name ?: "Festivo"
        )
    }

    companion object {
        const val MENSAJE_SIN_DATOS = "El servicio de festivos no devolvió datos."
        private val FORMATO_FECHA = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    }
}
