package com.example.empresamensajeria.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.empresamensajeria.data.model.EstadoMensaje
import com.example.empresamensajeria.data.model.Mensaje
import com.example.empresamensajeria.data.repository.FotoEnvioRepository
import com.example.empresamensajeria.data.repository.MensajeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Pestaña "Mensajes" del panel admin: todos los mensajes de la API propia,
 * cambio de estado, respuesta y eliminación.
 */
class MensajesAdminViewModel(
    private val repository: MensajeRepository,
    fotoRepository: FotoEnvioRepository
) : ViewModel() {

    private var loadJob: Job? = null
    private var operationJob: Job? = null

    private val _mensajes =
        MutableStateFlow<List<Mensaje>>(emptyList())

    // Todos, del más reciente al más antiguo (el filtro se aplica en la pantalla)
    val mensajes: StateFlow<List<Mensaje>> =
        _mensajes.asStateFlow()

    private val _isLoading =
        MutableStateFlow(true)

    val isLoading: StateFlow<Boolean> =
        _isLoading.asStateFlow()

    private val _isSaving =
        MutableStateFlow(false)

    val isSaving: StateFlow<Boolean> =
        _isSaving.asStateFlow()

    private val _errorMessage =
        MutableStateFlow<String?>(null)

    val errorMessage: StateFlow<String?> =
        _errorMessage.asStateFlow()

    // null = Todos
    private val _filtro =
        MutableStateFlow<EstadoMensaje?>(null)

    val filtro: StateFlow<EstadoMensaje?> =
        _filtro.asStateFlow()

    // Mensaje abierto en el detalle
    private val _seleccionadoId =
        MutableStateFlow<String?>(null)

    val seleccionadoId: StateFlow<String?> =
        _seleccionadoId.asStateFlow()

    // Guía → ruta de la foto del paquete (Room), para la miniatura de los reclamos
    val fotosPorGuia: StateFlow<Map<String, String>> = fotoRepository.observarRutasPorGuia()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    init {
        loadMensajes()
    }

    fun loadMensajes() {
        if (_isSaving.value) return

        loadJob?.cancel()

        _isLoading.value = true
        _errorMessage.value = null

        loadJob = viewModelScope.launch {
            try {
                _mensajes.value = repository.getMensajes()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = mensajeDeErrorApi(e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun onFiltroChange(estado: EstadoMensaje?) {
        _filtro.value = estado
    }

    fun seleccionar(mensaje: Mensaje) {
        _seleccionadoId.value = mensaje.id
    }

    fun cerrarDetalle() {
        if (_isSaving.value) return
        _seleccionadoId.value = null
    }

    /** Cambia el estado y guarda la respuesta (PUT). */
    fun guardarAtencion(mensaje: Mensaje, estado: EstadoMensaje, respuesta: String) {
        executeOperation {
            // Se parte del mensaje actual en la API para no pisar un cambio hecho mientras tanto
            val actual = repository.getMensaje(mensaje.id)
            repository.updateMensaje(
                actual.copy(
                    estado = estado,
                    respuesta = respuesta.trim()
                )
            )
        }
    }

    fun eliminarMensaje(mensaje: Mensaje) {
        executeOperation {
            repository.deleteMensaje(mensaje.id)
        }
    }

    /** Como executeOperation de TaskFlow: bloquea mientras guarda o carga y luego recarga la lista. */
    private fun executeOperation(
        operation: suspend () -> Unit
    ) {
        if (_isSaving.value || _isLoading.value) return

        _isSaving.value = true
        _errorMessage.value = null

        operationJob = viewModelScope.launch {
            try {
                operation()
                // Listo: se cierra el detalle y se recarga desde la API
                _seleccionadoId.value = null
                _mensajes.value = repository.getMensajes()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = mensajeDeErrorApi(e)
            } finally {
                _isSaving.value = false
            }
        }
    }
}

class MensajesAdminViewModelFactory(
    private val repository: MensajeRepository,
    private val fotoRepository: FotoEnvioRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        require(
            modelClass.isAssignableFrom(
                MensajesAdminViewModel::class.java
            )
        )

        return MensajesAdminViewModel(repository, fotoRepository) as T
    }
}
