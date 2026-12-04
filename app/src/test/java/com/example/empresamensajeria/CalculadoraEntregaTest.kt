package com.example.empresamensajeria

import com.example.empresamensajeria.data.entrega.CalculadoraEntrega
import com.example.empresamensajeria.data.model.Festivo
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class CalculadoraEntregaTest {

    private val zona = TimeZone.getTimeZone("America/Bogota")

    private fun fecha(anio: Int, mes: Int, dia: Int, hora: Int = 10): Long =
        Calendar.getInstance(zona).apply {
            clear()
            set(anio, mes - 1, dia, hora, 0)
        }.timeInMillis

    private fun texto(ms: Long): String = Calendar.getInstance(zona).run {
        timeInMillis = ms
        "%04d-%02d-%02d".format(get(Calendar.YEAR), get(Calendar.MONTH) + 1, get(Calendar.DAY_OF_MONTH))
    }

    private val inmaculada = Festivo("2026-12-08", "La Inmaculada Concepción")
    private val navidad = Festivo("2026-12-25", "Navidad")
    private val anioNuevo = Festivo("2027-01-01", "Año Nuevo")

    @Test
    fun saltaFinDeSemana() {
        // Viernes 4 dic 2026 + 1 día hábil = lunes 7 dic
        val r = CalculadoraEntrega.calcular(fecha(2026, 12, 4), 1, emptyList())
        assertEquals("2026-12-07", texto(r.fechaEntrega))
    }

    @Test
    fun saltaFestivoYLoInforma() {
        // Lunes 7 dic + 1 día hábil: el martes 8 es festivo, entonces miércoles 9
        val r = CalculadoraEntrega.calcular(fecha(2026, 12, 7), 1, listOf(inmaculada))
        assertEquals("2026-12-09", texto(r.fechaEntrega))
        assertEquals(listOf(inmaculada), r.festivosOmitidos)
    }

    @Test
    fun mismoDiaEnFestivoPasaAlSiguienteHabil() {
        // 0 días el martes 8 dic (festivo) = miércoles 9
        val r = CalculadoraEntrega.calcular(fecha(2026, 12, 8), 0, listOf(inmaculada))
        assertEquals("2026-12-09", texto(r.fechaEntrega))
    }

    @Test
    fun mismoDiaEnDiaHabilEsHoy() {
        val r = CalculadoraEntrega.calcular(fecha(2026, 11, 30), 0, emptyList())
        assertEquals("2026-11-30", texto(r.fechaEntrega))
    }

    @Test
    fun cruzaDeAnio() {
        // Jueves 24 dic + 3 días hábiles: 25 (Navidad), 26-27 fin de semana, 28, 29, 30
        val r = CalculadoraEntrega.calcular(fecha(2026, 12, 24), 3, listOf(navidad, anioNuevo))
        assertEquals("2026-12-30", texto(r.fechaEntrega))
        // Jueves 31 dic + 1 día hábil: 1 ene festivo, 2-3 fin de semana, lunes 4 ene
        val r2 = CalculadoraEntrega.calcular(fecha(2026, 12, 31), 1, listOf(navidad, anioNuevo))
        assertEquals("2027-01-04", texto(r2.fechaEntrega))
        assertEquals(listOf(anioNuevo), r2.festivosOmitidos)
    }

    @Test
    fun aniosNecesariosIncluyeElSiguienteEnDiciembre() {
        assertEquals(setOf(2026), CalculadoraEntrega.aniosNecesarios(fecha(2026, 6, 1), 3))
        assertEquals(setOf(2026, 2027), CalculadoraEntrega.aniosNecesarios(fecha(2026, 12, 24), 3))
    }
}
