package com.example.empresamensajeria.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Foto del paquete en la pantalla Cotizar.
 * - fotoPendiente: recién tomada, esperando "Usar foto" o "Repetir".
 * - fotoConfirmada: la que se asociará al envío al solicitarlo.
 * Las fotos que no terminan asociadas a un envío se borran (al repetir, al cerrar la cámara
 * o al abandonar la cotización), así no quedan archivos huérfanos.
 */
class FotoPaqueteViewModel : ViewModel() {

    private val _fotoPendiente =
        MutableStateFlow<String?>(null)

    val fotoPendiente: StateFlow<String?> =
        _fotoPendiente.asStateFlow()

    private val _fotoConfirmada =
        MutableStateFlow<String?>(null)

    val fotoConfirmada: StateFlow<String?> =
        _fotoConfirmada.asStateFlow()

    /** La cámara guardó una foto: se muestra para que el usuario la revise. */
    fun onFotoCapturada(ruta: String) {
        _fotoPendiente.value?.let(::borrarArchivo)
        _fotoPendiente.value = ruta
    }

    /** "Usar foto": reemplaza la foto anterior (si había) y borra su archivo. */
    fun usarFoto() {
        val nueva = _fotoPendiente.value ?: return
        val anterior = _fotoConfirmada.value
        if (anterior != null && anterior != nueva) borrarArchivo(anterior)
        _fotoConfirmada.value = nueva
        _fotoPendiente.value = null
    }

    /** "Repetir": borra la foto recién tomada y vuelve a la cámara. */
    fun repetirFoto() {
        _fotoPendiente.value?.let(::borrarArchivo)
        _fotoPendiente.value = null
    }

    /** Se cerró la cámara sin elegir "Usar foto": la foto sin revisar se descarta. */
    fun cerrarCamara() {
        repetirFoto()
    }

    /**
     * La solicitud se registró y la foto ya quedó asociada a su guía en Room:
     * deja de ser responsabilidad de esta pantalla (no se borra).
     * Para un nuevo envío hace falta una nueva foto.
     */
    fun fotoAsociada() {
        _fotoConfirmada.value = null
    }

    // Se borra fuera del hilo principal. Si falla, el archivo se limpia al abrir la app
    // (FotoEnvioRepository.eliminarFotosHuerfanas), por eso no se muestra ningún error.
    private fun borrarArchivo(ruta: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                File(ruta).delete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Sin acción: ver comentario arriba
            }
        }
    }

    /**
     * Se abandonó la cotización (se salió de Cotizar) sin solicitar el envío:
     * se borran las fotos que quedaron sin asociar.
     * viewModelScope ya está cancelado aquí, por eso se borra directamente (son archivos pequeños).
     */
    override fun onCleared() {
        listOfNotNull(_fotoPendiente.value, _fotoConfirmada.value).forEach { ruta ->
            runCatching { File(ruta).delete() }
        }
        super.onCleared()
    }
}

class FotoPaqueteViewModelFactory : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        require(
            modelClass.isAssignableFrom(
                FotoPaqueteViewModel::class.java
            )
        )

        return FotoPaqueteViewModel() as T
    }
}
