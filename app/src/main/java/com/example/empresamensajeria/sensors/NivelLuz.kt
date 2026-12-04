package com.example.empresamensajeria.sensors

/**
 * Decide si hay poca luz para tomar la foto del paquete, con histéresis:
 * - Pasa a "poca luz" cuando baja de [LUX_POCA_LUZ].
 * - Vuelve a "buena luz" solo cuando supera [LUX_BUENA_LUZ].
 * Entre los dos umbrales se conserva el estado anterior, así el aviso no parpadea
 * cuando la luz está justo en el límite.
 * Lógica pura (sin Android) para poder probarla con pruebas unitarias.
 */
object NivelLuz {

    // Umbrales en lux: se pueden ajustar aquí (LUX_BUENA_LUZ debe ser mayor que LUX_POCA_LUZ)
    const val LUX_POCA_LUZ = 15f
    const val LUX_BUENA_LUZ = 30f

    // Antes de la primera lectura del sensor no se asume poca luz
    const val POCA_LUZ_INICIAL = false

    fun hayPocaLuz(pocaLuzAntes: Boolean, lux: Float): Boolean =
        if (pocaLuzAntes) lux <= LUX_BUENA_LUZ else lux < LUX_POCA_LUZ
}
