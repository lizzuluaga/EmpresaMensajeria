package com.example.empresamensajeria.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.empresamensajeria.data.entrega.CalculadoraEntrega
import com.example.empresamensajeria.data.entrega.EntregaCalculada
import com.example.empresamensajeria.data.repository.FestivosRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

/**
 * Fecha estimada de entrega de la cotización, en días hábiles (sin fines de semana ni festivos).
 * Al ser un ViewModel, el resultado se conserva al rotar la pantalla.
 *
 * Estados que ve la pantalla:
 * - isLoading = true: se están consultando los festivos.
 * - entrega != null y errorMessage == null: fecha verificada (con los festivos omitidos).
 * - entrega != null y errorMessage != null: fecha solo sin fines de semana ("sin verificar festivos").
 * - entrega == null y sin carga: no hay nada que mostrar (sin cotización o servicio de Bodega).
 */
class EntregaEstimadaViewModel(
    private val repository: FestivosRepository,
    private val ahora: () -> Long = System::currentTimeMillis
) : ViewModel() {

    // Identifica la cotización actual (sus datos); sirve para no repetir el mismo cálculo
    private var claveActual: String? = null
    private var diasActuales: Int = 0

    private var loadJob: Job? = null

    // Fecha de entrega y festivos omitidos (dentro de EntregaCalculada)
    private val _entrega =
        MutableStateFlow<EntregaCalculada?>(null)

    val entrega: StateFlow<EntregaCalculada?> =
        _entrega.asStateFlow()

    private val _isLoading =
        MutableStateFlow(false)

    val isLoading: StateFlow<Boolean> =
        _isLoading.asStateFlow()

    private val _errorMessage =
        MutableStateFlow<String?>(null)

    val errorMessage: StateFlow<String?> =
        _errorMessage.asStateFlow()

    /**
     * Calcula la entrega para la cotización [clave]. Si ya se calculó (o se está calculando)
     * esa misma cotización, no hace nada: así varios toques seguidos o una rotación
     * no generan llamadas duplicadas.
     */
    fun calcular(clave: String, diasHabiles: Int) {
        if (clave == claveActual && (_isLoading.value || _entrega.value != null)) return
        claveActual = clave
        diasActuales = diasHabiles
        loadEntrega()
    }

    /** Vuelve a consultar los festivos (botón "Reintentar"). */
    fun reintentar() {
        if (claveActual == null || _isLoading.value) return
        loadEntrega()
    }

    /** La cotización dejó de ser válida: se oculta la fecha y se cancela cualquier consulta. */
    fun limpiar() {
        loadJob?.cancel()
        claveActual = null
        _entrega.value = null
        _errorMessage.value = null
        _isLoading.value = false
    }

    private fun loadEntrega() {
        val clave = claveActual ?: return
        val dias = diasActuales
        val desde = ahora()

        loadJob?.cancel()

        _entrega.value = null
        _errorMessage.value = null
        _isLoading.value = true

        loadJob = viewModelScope.launch {
            try {
                // Si el plazo cruza de año, también se piden los festivos del año siguiente
                val anios = CalculadoraEntrega.aniosNecesarios(desde, dias)
                val festivos = repository.getFestivos(anios)

                if (claveActual == clave) {
                    _entrega.value = CalculadoraEntrega.calcular(desde, dias, festivos)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Sin festivos la cotización no se bloquea: se calcula solo con fines de semana
                if (claveActual == clave) {
                    _errorMessage.value = mensajeDeError(e)
                    _entrega.value = CalculadoraEntrega.calcular(desde, dias, emptyList())
                }
            } finally {
                if (claveActual == clave) {
                    _isLoading.value = false
                }
            }
        }
    }

    private fun mensajeDeError(e: Exception): String = when {
        e is HttpException ->
            "El servicio de festivos respondió con un error (${e.code()})."
        e is IllegalStateException && e.message == FestivosRepository.MENSAJE_SIN_DATOS ->
            FestivosRepository.MENSAJE_SIN_DATOS
        // Sin internet, tiempo de espera agotado, JSON inválido, etc.
        else -> "No se pudo consultar los festivos. Revisa tu conexión a internet."
    }
}

class EntregaEstimadaViewModelFactory(
    private val repository: FestivosRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        require(
            modelClass.isAssignableFrom(
                EntregaEstimadaViewModel::class.java
            )
        )

        return EntregaEstimadaViewModel(repository) as T
    }
}
