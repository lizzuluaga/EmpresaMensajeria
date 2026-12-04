package com.example.empresamensajeria.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.empresamensajeria.data.correoValido
import com.example.empresamensajeria.data.model.EstadoMensaje
import com.example.empresamensajeria.data.model.Mensaje
import com.example.empresamensajeria.data.model.TipoMensaje
import com.example.empresamensajeria.data.model.ValidacionGuia
import com.example.empresamensajeria.data.repository.EnvioRepository
import com.example.empresamensajeria.data.repository.MensajeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Campos del formulario de Contáctanos. editandoId != null cuando se edita un mensaje ABIERTO. */
data class FormularioMensaje(
    val tipo: TipoMensaje = TipoMensaje.CONSULTA,
    val guia: String = "",
    val nombre: String = "",
    val contacto: String = "",
    val mensaje: String = "",
    val editandoId: String? = null
)

// ---------- Validaciones del formulario (los errores se muestran cuando el campo ya tiene algo) ----------

const val MINIMO_CARACTERES_MENSAJE = 10
const val MAXIMO_CARACTERES_MENSAJE = 300

fun nombreMensajeValido(nombre: String) = nombre.trim().count { it.isLetter() } >= 3

fun contactoValido(contacto: String): Boolean {
    val limpio = contacto.trim()
    val telefono = limpio.filter { it.isDigit() }
    return correoValido(limpio) ||
        (telefono.length == 10 && limpio.all { it.isDigit() || it == ' ' })
}

fun textoMensajeValido(mensaje: String) = mensaje.trim().length >= MINIMO_CARACTERES_MENSAJE

/**
 * Contáctanos: crear, ver, editar y cancelar consultas, reclamos y sugerencias en la API propia.
 * - Con sesión: los mensajes se guardan con usuarioId y "Mis mensajes" muestra los de ese usuario.
 * - Sin sesión: la guía es obligatoria y "Mis mensajes" muestra los de la guía que se escriba.
 */
class ContactoViewModel(
    private val repository: MensajeRepository,
    private val envioRepository: EnvioRepository
) : ViewModel() {

    private var currentUsuarioId: String? = null
    private var inicializado = false

    private var loadJob: Job? = null
    private var operationJob: Job? = null

    // ---------- Mis mensajes ----------

    private val _mensajes =
        MutableStateFlow<List<Mensaje>>(emptyList())

    val mensajes: StateFlow<List<Mensaje>> =
        _mensajes.asStateFlow()

    private val _isLoading =
        MutableStateFlow(false)

    val isLoading: StateFlow<Boolean> =
        _isLoading.asStateFlow()

    private val _isSaving =
        MutableStateFlow(false)

    val isSaving: StateFlow<Boolean> =
        _isSaving.asStateFlow()

    // Error al cargar la lista o al cancelar un mensaje (se muestra con "Reintentar")
    private val _errorMessage =
        MutableStateFlow<String?>(null)

    val errorMessage: StateFlow<String?> =
        _errorMessage.asStateFlow()

    // Sin sesión: guía escrita para consultar y guía cuya lista se está mostrando
    private val _guiaConsulta =
        MutableStateFlow("")

    val guiaConsulta: StateFlow<String> =
        _guiaConsulta.asStateFlow()

    private val _guiaConsultada =
        MutableStateFlow<String?>(null)

    val guiaConsultada: StateFlow<String?> =
        _guiaConsultada.asStateFlow()

    // ---------- Formulario ----------

    private val _formulario =
        MutableStateFlow(FormularioMensaje())

    val formulario: StateFlow<FormularioMensaje> =
        _formulario.asStateFlow()

    // Error de la guía según la regla (no existe / ya no admite solicitudes)
    private val _errorGuia =
        MutableStateFlow<String?>(null)

    val errorGuia: StateFlow<String?> =
        _errorGuia.asStateFlow()

    // Error al enviar (por ejemplo, sin internet)
    private val _formErrorMessage =
        MutableStateFlow<String?>(null)

    val formErrorMessage: StateFlow<String?> =
        _formErrorMessage.asStateFlow()

    // Texto de confirmación después de enviar o actualizar
    private val _confirmacion =
        MutableStateFlow<String?>(null)

    val confirmacion: StateFlow<String?> =
        _confirmacion.asStateFlow()

    /**
     * Sesión actual. Si cambia (inicio o cierre de sesión, otro usuario), se limpia todo
     * para no mostrar los mensajes del usuario anterior.
     */
    fun setUsuario(usuarioId: String?, nombre: String?) {
        if (inicializado && currentUsuarioId == usuarioId) return
        inicializado = true

        loadJob?.cancel()
        operationJob?.cancel()

        currentUsuarioId = usuarioId

        _mensajes.value = emptyList()
        _errorMessage.value = null
        _isLoading.value = false
        _isSaving.value = false
        _guiaConsulta.value = ""
        _guiaConsultada.value = null
        _formulario.value = FormularioMensaje(nombre = if (usuarioId != null) nombre.orEmpty() else "")
        _errorGuia.value = null
        _formErrorMessage.value = null
        _confirmacion.value = null

        if (usuarioId != null) {
            loadMensajes()
        }
    }

    /** Con sesión la guía es opcional, salvo en los reclamos. Sin sesión siempre es obligatoria. */
    fun guiaObligatoria(tipo: TipoMensaje): Boolean =
        currentUsuarioId == null || tipo == TipoMensaje.RECLAMO

    // ---------- Cambios en el formulario ----------

    private fun editarFormulario(cambio: (FormularioMensaje) -> FormularioMensaje) {
        _formulario.update(cambio)
        _formErrorMessage.value = null
    }

    fun onTipoChange(tipo: TipoMensaje) = editarFormulario { it.copy(tipo = tipo) }

    fun onGuiaChange(valor: String) {
        editarFormulario { it.copy(guia = valor.filter { c -> c.isLetterOrDigit() }.take(10).uppercase()) }
        _errorGuia.value = null
    }

    fun onNombreChange(valor: String) = editarFormulario { it.copy(nombre = valor.take(60)) }

    fun onContactoChange(valor: String) = editarFormulario { it.copy(contacto = valor.take(80)) }

    fun onMensajeChange(valor: String) =
        editarFormulario { it.copy(mensaje = valor.take(MAXIMO_CARACTERES_MENSAJE)) }

    fun formularioValido(datos: FormularioMensaje): Boolean =
        nombreMensajeValido(datos.nombre) &&
            contactoValido(datos.contacto) &&
            textoMensajeValido(datos.mensaje) &&
            (!guiaObligatoria(datos.tipo) || datos.guia.isNotBlank())

    fun cerrarConfirmacion() {
        _confirmacion.value = null
    }

    // ---------- Consultar por guía (sin sesión) ----------

    fun onGuiaConsultaChange(valor: String) {
        _guiaConsulta.value = valor.filter { it.isLetterOrDigit() }.take(10).uppercase()
    }

    fun consultarPorGuia() {
        val guia = _guiaConsulta.value.trim()
        if (guia.isBlank() || _isSaving.value) return
        _guiaConsultada.value = guia
        _mensajes.value = emptyList()
        loadMensajes()
    }

    // ---------- GET ----------

    fun loadMensajes() {
        val usuarioId = currentUsuarioId
        val guia = _guiaConsultada.value
        if (usuarioId == null && guia == null) return
        if (_isSaving.value) return

        loadJob?.cancel()

        _isLoading.value = true
        _errorMessage.value = null

        loadJob = viewModelScope.launch {
            try {
                val lista = obtenerLista(usuarioId, guia)
                if (mismoContexto(usuarioId, guia)) {
                    _mensajes.value = lista
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (mismoContexto(usuarioId, guia)) {
                    _errorMessage.value = mensajeDeErrorApi(e)
                }
            } finally {
                if (mismoContexto(usuarioId, guia)) {
                    _isLoading.value = false
                }
            }
        }
    }

    private suspend fun obtenerLista(usuarioId: String?, guia: String?): List<Mensaje> = when {
        usuarioId != null -> repository.getMensajesDeUsuario(usuarioId)
        guia != null -> repository.getMensajesDeGuia(guia)
        else -> emptyList()
    }

    private fun mismoContexto(usuarioId: String?, guia: String?) =
        currentUsuarioId == usuarioId && _guiaConsultada.value == guia

    // ---------- POST / PUT ----------

    /** Envía el formulario: crea un mensaje nuevo (POST) o actualiza el que se está editando (PUT). */
    fun enviar() {
        val datos = _formulario.value
        if (!formularioValido(datos)) return
        val usuarioId = currentUsuarioId

        executeOperation(
            enFormulario = true,
            operacion = {
                val guia = datos.guia.trim().uppercase()
                val editando = datos.editandoId?.let { repository.getMensaje(it) }

                // La guía se valida en Room (si se escribió, aunque sea opcional).
                // Al editar sin cambiar la guía no se vuelve a validar.
                val errorGuia = if (guia.isNotBlank() && guia != editando?.guia?.uppercase()) {
                    validarGuia(guia)
                } else {
                    null
                }

                when {
                    errorGuia != null -> {
                        _errorGuia.value = errorGuia
                        errorGuia
                    }

                    editando != null && editando.estado != EstadoMensaje.ABIERTO ->
                        ERROR_YA_NO_ESTA_ABIERTO

                    editando != null -> {
                        repository.updateMensaje(
                            editando.copy(
                                tipo = datos.tipo,
                                guia = guia,
                                nombre = datos.nombre,
                                contacto = datos.contacto,
                                mensaje = datos.mensaje
                            )
                        )
                        null
                    }

                    else -> {
                        repository.createMensaje(
                            tipo = datos.tipo,
                            guia = guia,
                            usuarioId = usuarioId.orEmpty(),
                            nombre = datos.nombre,
                            contacto = datos.contacto,
                            mensaje = datos.mensaje
                        )
                        null
                    }
                }
            },
            alTerminarBien = {
                val guia = datos.guia.trim().uppercase()
                // Sin sesión, "Mis mensajes" pasa a mostrar los de la guía que se acaba de usar
                if (usuarioId == null && guia.isNotBlank()) {
                    _guiaConsulta.value = guia
                    _guiaConsultada.value = guia
                }
                _confirmacion.value = if (datos.editandoId != null) {
                    "Tu ${datos.tipo.etiqueta.lowercase()} se actualizó correctamente."
                } else {
                    "Recibimos tu ${datos.tipo.etiqueta.lowercase()}. Te responderemos lo antes posible."
                }
                // Se limpia el formulario (el nombre se conserva si hay sesión)
                _formulario.value = FormularioMensaje(nombre = if (usuarioId != null) datos.nombre else "")
                _errorGuia.value = null
            }
        )
    }

    private suspend fun validarGuia(guia: String): String? {
        val envio = envioRepository.buscarEnvio(guia)
        // Los movimientos llegan del más reciente al más antiguo: el primero es la entrega
        val fechaEntrega = envio?.movimientos?.firstOrNull()?.fecha ?: envio?.envio?.fecha ?: 0L
        return ValidacionGuia.validar(
            estado = envio?.envio?.estado,
            fechaEntrega = fechaEntrega,
            ahora = System.currentTimeMillis()
        )
    }

    /** Reabre el formulario con los datos del mensaje (solo si sigue ABIERTO). */
    fun editar(mensaje: Mensaje) {
        if (mensaje.estado != EstadoMensaje.ABIERTO || _isSaving.value) return
        _formulario.value = FormularioMensaje(
            tipo = mensaje.tipo,
            guia = mensaje.guia,
            nombre = mensaje.nombre,
            contacto = mensaje.contacto,
            mensaje = mensaje.mensaje,
            editandoId = mensaje.id
        )
        _errorGuia.value = null
        _formErrorMessage.value = null
        _confirmacion.value = null
    }

    fun cancelarEdicion() {
        if (_isSaving.value) return
        _formulario.value = FormularioMensaje(
            nombre = if (currentUsuarioId != null) _formulario.value.nombre else ""
        )
        _errorGuia.value = null
        _formErrorMessage.value = null
    }

    // ---------- DELETE ----------

    /** Cancela (elimina) el mensaje, solo si sigue ABIERTO en la API. */
    fun cancelarMensaje(mensaje: Mensaje) {
        if (mensaje.estado != EstadoMensaje.ABIERTO) return

        executeOperation(
            enFormulario = false,
            operacion = {
                val actual = repository.getMensaje(mensaje.id)
                if (actual.estado != EstadoMensaje.ABIERTO) {
                    ERROR_YA_NO_ESTA_ABIERTO
                } else {
                    repository.deleteMensaje(mensaje.id)
                    null
                }
            },
            alTerminarBien = {
                // Si se estaba editando ese mismo mensaje, el formulario vuelve a quedar vacío
                if (_formulario.value.editandoId == mensaje.id) {
                    _formulario.value = FormularioMensaje(
                        nombre = if (currentUsuarioId != null) _formulario.value.nombre else ""
                    )
                }
            }
        )
    }

    /**
     * Igual que executeOperation de TaskFlow: bloquea mientras guarda o carga, ejecuta la operación
     * y después recarga la lista desde la API.
     * [operacion] devuelve null si salió bien, o el mensaje de error.
     */
    private fun executeOperation(
        enFormulario: Boolean,
        operacion: suspend () -> String?,
        alTerminarBien: () -> Unit
    ) {
        if (_isSaving.value || _isLoading.value) return
        val usuarioId = currentUsuarioId

        _isSaving.value = true
        _formErrorMessage.value = null
        _errorMessage.value = null

        operationJob = viewModelScope.launch {
            try {
                val error = try {
                    operacion()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    mensajeDeErrorApi(e)
                }

                if (currentUsuarioId != usuarioId) return@launch

                if (error == null) {
                    alTerminarBien()
                } else if (enFormulario) {
                    // El error de la guía ya se muestra debajo de su campo
                    if (error != _errorGuia.value) _formErrorMessage.value = error
                } else {
                    _errorMessage.value = error
                }

                // Después de cada POST/PUT/DELETE se recarga la lista desde la API
                val guia = _guiaConsultada.value
                if (usuarioId != null || guia != null) {
                    try {
                        val lista = obtenerLista(usuarioId, guia)
                        if (mismoContexto(usuarioId, guia)) {
                            _mensajes.value = lista
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (mismoContexto(usuarioId, guia) && _errorMessage.value == null) {
                            _errorMessage.value = mensajeDeErrorApi(e)
                        }
                    }
                }
            } finally {
                if (currentUsuarioId == usuarioId) {
                    _isSaving.value = false
                }
            }
        }
    }
}

class ContactoViewModelFactory(
    private val repository: MensajeRepository,
    private val envioRepository: EnvioRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        require(
            modelClass.isAssignableFrom(
                ContactoViewModel::class.java
            )
        )

        return ContactoViewModel(repository, envioRepository) as T
    }
}
