package com.example.empresamensajeria.data.entrega

import com.example.empresamensajeria.data.ModoCotizacion
import com.example.empresamensajeria.data.Servicio
import com.example.empresamensajeria.data.distanciaKm
import com.example.empresamensajeria.data.listaCiudades
import com.example.empresamensajeria.data.model.Festivo
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Resultado del cálculo: fecha de entrega y los festivos que se tuvieron que saltar. */
data class EntregaCalculada(
    // Mediodía del día de entrega, en milisegundos (hora de Colombia)
    val fechaEntrega: Long,
    val diasHabiles: Int,
    // Festivos entre semana que cayeron dentro del plazo y no se contaron
    val festivosOmitidos: List<Festivo>
)

/**
 * Días hábiles de entrega de cada servicio (null = no aplica, como en Bodega).
 * - Envío nacional: 1 a 3 días hábiles según la distancia (como dice su descripción).
 * - Entrega especial: 2 días hábiles (ruta prioritaria con manejo especial).
 * - Envío internacional: 8 días hábiles (incluye trámites de aduana).
 * - Envío el mismo día: 0 = se entrega el mismo día si es hábil; si no, el siguiente día hábil.
 * - Recolección a domicilio: 1 día hábil.
 */
fun diasHabilesEntrega(servicio: Servicio, origen: String, destino: String): Int? =
    when (servicio.modo) {
        ModoCotizacion.BODEGA -> null
        ModoCotizacion.INTERNACIONAL -> 8
        ModoCotizacion.LOCAL -> if (servicio.id == ID_ENVIO_MISMO_DIA) 0 else 1
        ModoCotizacion.DESTINO -> if (servicio.manejoEspecial) 2 else diasPorDistancia(origen, destino)
    }

private const val ID_ENVIO_MISMO_DIA = 5

private fun diasPorDistancia(origen: String, destino: String): Int {
    val desde = listaCiudades.find { it.nombre == origen }
    val hasta = listaCiudades.find { it.nombre == destino }
    if (desde == null || hasta == null) return 3
    // x1.3 igual que en la cotización: la carretera es más larga que la línea recta
    val km = distanciaKm(desde, hasta) * 1.3
    return when {
        km <= 150 -> 1
        km <= 500 -> 2
        else -> 3
    }
}

/**
 * Cuenta días hábiles saltando sábados, domingos y festivos.
 * Lógica pura (sin Android ni red) para poder probarla con pruebas unitarias.
 */
object CalculadoraEntrega {

    private val ZONA = TimeZone.getTimeZone("America/Bogota")
    private const val DIA_MS = 24 * 60 * 60 * 1000L

    // Margen para los años a consultar: los festivos pueden correr la fecha unos días
    private const val MARGEN_DIAS = 14

    /**
     * Fecha de entrega contando [diasHabiles] desde [desde].
     * Con 0 días, la entrega es el mismo día si es hábil o, si no, el siguiente día hábil.
     */
    fun calcular(desde: Long, diasHabiles: Int, festivos: List<Festivo>): EntregaCalculada {
        val porFecha = festivos.associateBy { it.fecha }
        val omitidos = mutableListOf<Festivo>()
        val dia = mediodia(desde)

        fun esHabil(): Boolean {
            val diaSemana = dia.get(Calendar.DAY_OF_WEEK)
            if (diaSemana == Calendar.SATURDAY || diaSemana == Calendar.SUNDAY) return false
            val festivo = porFecha[clave(dia)] ?: return true
            omitidos += festivo
            return false
        }

        if (diasHabiles <= 0) {
            while (!esHabil()) dia.add(Calendar.DAY_OF_MONTH, 1)
        } else {
            var restantes = diasHabiles
            while (restantes > 0) {
                dia.add(Calendar.DAY_OF_MONTH, 1)
                if (esHabil()) restantes--
            }
        }
        return EntregaCalculada(dia.timeInMillis, diasHabiles, omitidos.distinct())
    }

    /**
     * Años cuyos festivos hacen falta. Si el plazo (más un margen) cruza al año siguiente,
     * por ejemplo al cotizar a finales de diciembre, se incluye también ese año.
     */
    fun aniosNecesarios(desde: Long, diasHabiles: Int): Set<Int> {
        val sinFestivos = calcular(desde, diasHabiles, emptyList()).fechaEntrega
        return setOf(anio(desde), anio(sinFestivos + MARGEN_DIAS * DIA_MS))
    }

    fun esMismoDia(a: Long, b: Long): Boolean = clave(mediodia(a)) == clave(mediodia(b))

    private fun mediodia(milisegundos: Long): Calendar = Calendar.getInstance(ZONA).apply {
        timeInMillis = milisegundos
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun anio(milisegundos: Long): Int = mediodia(milisegundos).get(Calendar.YEAR)

    // "yyyy-MM-dd", el mismo formato que usa la API para "date"
    private fun clave(dia: Calendar): String = String.format(
        Locale.US, "%04d-%02d-%02d",
        dia.get(Calendar.YEAR), dia.get(Calendar.MONTH) + 1, dia.get(Calendar.DAY_OF_MONTH)
    )
}
