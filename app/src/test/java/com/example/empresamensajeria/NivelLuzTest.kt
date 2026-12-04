package com.example.empresamensajeria

import com.example.empresamensajeria.sensors.NivelLuz
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NivelLuzTest {

    @Test
    fun antesDeLaPrimeraLectura_noAsumePocaLuz() {
        assertFalse(NivelLuz.POCA_LUZ_INICIAL)
    }

    @Test
    fun conBuenaLuz_pasaAPocaLuzSoloPorDebajoDe15() {
        assertFalse(NivelLuz.hayPocaLuz(pocaLuzAntes = false, lux = 15f))
        assertFalse(NivelLuz.hayPocaLuz(pocaLuzAntes = false, lux = 22f))
        assertTrue(NivelLuz.hayPocaLuz(pocaLuzAntes = false, lux = 14.9f))
    }

    @Test
    fun conPocaLuz_vuelveABuenaLuzSoloPorEncimaDe30() {
        assertTrue(NivelLuz.hayPocaLuz(pocaLuzAntes = true, lux = 20f))
        assertTrue(NivelLuz.hayPocaLuz(pocaLuzAntes = true, lux = 30f))
        assertFalse(NivelLuz.hayPocaLuz(pocaLuzAntes = true, lux = 30.1f))
    }

    @Test
    fun luzOscilandoEnElLimite_noParpadea() {
        var pocaLuz = NivelLuz.POCA_LUZ_INICIAL
        val lecturas = listOf(10f, 18f, 12f, 25f, 29f, 16f)
        for (lux in lecturas) {
            pocaLuz = NivelLuz.hayPocaLuz(pocaLuz, lux)
            // Después de bajar de 15 se mantiene en "poca luz" mientras no pase de 30
            assertTrue(pocaLuz)
        }
        pocaLuz = NivelLuz.hayPocaLuz(pocaLuz, 120f)
        assertFalse(pocaLuz)
    }
}
