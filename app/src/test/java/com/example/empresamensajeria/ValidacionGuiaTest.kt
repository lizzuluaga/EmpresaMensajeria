package com.example.empresamensajeria

import com.example.empresamensajeria.data.local.entity.EstadoEnvio
import com.example.empresamensajeria.data.model.ValidacionGuia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionGuiaTest {

    private val dia = 24 * 60 * 60 * 1000L
    private val ahora = 1_800_000_000_000L

    @Test
    fun guiaQueNoExiste_esRechazada() {
        assertEquals(
            ValidacionGuia.ERROR_NO_EXISTE,
            ValidacionGuia.validar(estado = null, fechaEntrega = 0L, ahora = ahora)
        )
    }

    @Test
    fun envioEnCurso_esValidoSinImportarLaFecha() {
        val haceUnAnio = ahora - 365 * dia
        for (estado in EstadoEnvio.entries.filter { it != EstadoEnvio.ENTREGADO }) {
            assertNull(ValidacionGuia.validar(estado, haceUnAnio, ahora))
        }
    }

    @Test
    fun entregadoHaceMenosDe15Dias_esValido() {
        assertNull(ValidacionGuia.validar(EstadoEnvio.ENTREGADO, ahora - 3 * dia, ahora))
        // Justo en el límite de 15 días todavía se acepta
        assertNull(ValidacionGuia.validar(EstadoEnvio.ENTREGADO, ahora - 15 * dia, ahora))
    }

    @Test
    fun entregadoHaceMasDe15Dias_yaNoAdmiteSolicitudes() {
        assertEquals(
            ValidacionGuia.ERROR_VENCIDA,
            ValidacionGuia.validar(EstadoEnvio.ENTREGADO, ahora - 15 * dia - 1, ahora)
        )
        assertEquals(
            ValidacionGuia.ERROR_VENCIDA,
            ValidacionGuia.validar(EstadoEnvio.ENTREGADO, ahora - 40 * dia, ahora)
        )
    }
}
