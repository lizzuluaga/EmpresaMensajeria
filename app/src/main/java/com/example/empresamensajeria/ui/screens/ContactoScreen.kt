package com.example.empresamensajeria.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.empresamensajeria.data.listaContactos
import com.example.empresamensajeria.data.listaHorarios
import com.example.empresamensajeria.data.model.EstadoMensaje
import com.example.empresamensajeria.data.model.Mensaje
import com.example.empresamensajeria.data.model.TipoMensaje
import com.example.empresamensajeria.data.session.Sesion
import com.example.empresamensajeria.ui.components.BarraSuperior
import com.example.empresamensajeria.ui.components.EstadoVacioMensajes
import com.example.empresamensajeria.ui.components.ErrorConReintentar
import com.example.empresamensajeria.ui.components.SeccionTitulo
import com.example.empresamensajeria.ui.components.TarjetaContacto
import com.example.empresamensajeria.ui.components.TarjetaMensaje
import com.example.empresamensajeria.ui.viewmodel.ContactoViewModel
import com.example.empresamensajeria.ui.viewmodel.FormularioMensaje
import com.example.empresamensajeria.ui.viewmodel.MAXIMO_CARACTERES_MENSAJE
import com.example.empresamensajeria.ui.viewmodel.MINIMO_CARACTERES_MENSAJE
import com.example.empresamensajeria.ui.viewmodel.contactoValido
import com.example.empresamensajeria.ui.viewmodel.nombreMensajeValido
import com.example.empresamensajeria.ui.viewmodel.textoMensajeValido

private fun abrirEnlace(contexto: Context, enlace: String) {
    val accion = when {
        enlace.startsWith("tel:") -> Intent.ACTION_DIAL
        enlace.startsWith("mailto:") -> Intent.ACTION_SENDTO
        else -> Intent.ACTION_VIEW
    }
    try {
        contexto.startActivity(Intent(accion, Uri.parse(enlace)))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(
            contexto,
            "No hay una aplicación disponible para esta acción",
            Toast.LENGTH_SHORT
        ).show()
    }
}

@Composable
fun ContactoScreen(
    onMenuClick: () -> Unit,
    // Sesión de EnviaYa (null si no hay): define usuarioId y si la guía es obligatoria
    sesion: Sesion?,
    // Se crea con ContactoViewModelFactory (MainActivity)
    viewModel: ContactoViewModel
) {
    val contexto = LocalContext.current

    val mensajes by viewModel.mensajes.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val formulario by viewModel.formulario.collectAsStateWithLifecycle()
    val errorGuia by viewModel.errorGuia.collectAsStateWithLifecycle()
    val formErrorMessage by viewModel.formErrorMessage.collectAsStateWithLifecycle()
    val confirmacion by viewModel.confirmacion.collectAsStateWithLifecycle()
    val guiaConsulta by viewModel.guiaConsulta.collectAsStateWithLifecycle()
    val guiaConsultada by viewModel.guiaConsultada.collectAsStateWithLifecycle()

    // Al iniciar o cerrar sesión (o cambiar de usuario) se limpia la lista del usuario anterior
    LaunchedEffect(sesion?.identificador) {
        viewModel.setUsuario(sesion?.identificador, sesion?.nombre)
    }

    // Id del mensaje que se quiere cancelar (diálogo de confirmación)
    var mensajeACancelar by rememberSaveable { mutableStateOf<String?>(null) }

    // Al tocar "Editar" la pantalla sube hasta el formulario
    val estadoScroll = rememberScrollState()
    var posicionFormulario by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(formulario.editandoId) {
        if (formulario.editandoId != null) {
            estadoScroll.animateScrollTo(posicionFormulario.toInt())
        }
    }

    Scaffold(
        topBar = {
            BarraSuperior(titulo = "Contáctanos", onMenuClick = onMenuClick)
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .imePadding()
                .verticalScroll(estadoScroll)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = "Estamos para ayudarte",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Elige el canal que prefieras o escríbenos un mensaje.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            SeccionTitulo("Canales de atención")
            for (medio in listaContactos) {
                TarjetaContacto(
                    medio = medio,
                    onClick = { abrirEnlace(contexto, medio.enlace) }
                )
            }

            SeccionTitulo("Horario de atención")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    listaHorarios.forEachIndexed { indice, horario ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = horario.dias,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = horario.horas,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (indice != listaHorarios.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }
                }
            }

            Box(modifier = Modifier.onGloballyPositioned { posicionFormulario = it.positionInParent().y }) {
                SeccionTitulo("Escríbenos")
            }

            val textoConfirmacion = confirmacion
            if (textoConfirmacion != null) {
                TarjetaConfirmacion(
                    texto = textoConfirmacion,
                    onEnviarOtro = viewModel::cerrarConfirmacion
                )
            } else {
                FormularioContacto(
                    datos = formulario,
                    conSesion = sesion != null,
                    guiaObligatoria = viewModel.guiaObligatoria(formulario.tipo),
                    errorGuia = errorGuia,
                    errorMessage = formErrorMessage,
                    isSaving = isSaving,
                    puedeEnviar = viewModel.formularioValido(formulario) && !isSaving && !isLoading,
                    onTipoChange = viewModel::onTipoChange,
                    onGuiaChange = viewModel::onGuiaChange,
                    onNombreChange = viewModel::onNombreChange,
                    onContactoChange = viewModel::onContactoChange,
                    onMensajeChange = viewModel::onMensajeChange,
                    onEnviar = viewModel::enviar,
                    onCancelarEdicion = viewModel::cancelarEdicion
                )
            }

            SeccionTitulo("Mis mensajes")
            if (sesion == null) {
                ConsultaPorGuia(
                    guia = guiaConsulta,
                    habilitado = !isLoading && !isSaving,
                    onGuiaChange = viewModel::onGuiaConsultaChange,
                    onConsultar = viewModel::consultarPorGuia
                )
            } else {
                Text(
                    text = "Mensajes enviados con tu cuenta, ${sesion.nombre.ifBlank { sesion.identificador }}.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Sin sesión, la lista aparece después de consultar una guía
            if (sesion != null || guiaConsultada != null) {
                ListaMisMensajes(
                    mensajes = mensajes,
                    isLoading = isLoading,
                    isSaving = isSaving,
                    errorMessage = errorMessage,
                    textoVacio = if (sesion != null) {
                        "Aún no tienes mensajes"
                    } else {
                        "Aún no tienes mensajes con la guía $guiaConsultada"
                    },
                    editandoId = formulario.editandoId,
                    onRetry = viewModel::loadMensajes,
                    onEditar = viewModel::editar,
                    onCancelar = { mensajeACancelar = it.id }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    // Confirmación antes de cancelar (DELETE)
    val aCancelar = mensajes.find { it.id == mensajeACancelar }
    if (aCancelar != null) {
        AlertDialog(
            onDismissRequest = { mensajeACancelar = null },
            title = { Text("Cancelar ${aCancelar.tipo.etiqueta.lowercase()}") },
            text = { Text("Se eliminará tu mensaje y EnviaYa ya no lo verá. Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelarMensaje(aCancelar)
                        mensajeACancelar = null
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Sí, cancelar") }
            },
            dismissButton = {
                TextButton(onClick = { mensajeACancelar = null }) { Text("No") }
            }
        )
    }
}

@Composable
private fun FormularioContacto(
    datos: FormularioMensaje,
    conSesion: Boolean,
    guiaObligatoria: Boolean,
    errorGuia: String?,
    errorMessage: String?,
    isSaving: Boolean,
    puedeEnviar: Boolean,
    onTipoChange: (TipoMensaje) -> Unit,
    onGuiaChange: (String) -> Unit,
    onNombreChange: (String) -> Unit,
    onContactoChange: (String) -> Unit,
    onMensajeChange: (String) -> Unit,
    onEnviar: () -> Unit,
    onCancelarEdicion: () -> Unit
) {
    val editando = datos.editandoId != null
    val nombreInvalido = datos.nombre.isNotEmpty() && !nombreMensajeValido(datos.nombre)
    val contactoInvalido = datos.contacto.isNotEmpty() && !contactoValido(datos.contacto)
    val mensajeCorto = datos.mensaje.isNotEmpty() && !textoMensajeValido(datos.mensaje)

    if (editando) {
        Text(
            text = "✏️ Editando tu ${datos.tipo.etiqueta.lowercase()}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }

    Text(text = "Tipo de mensaje", style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (tipo in TipoMensaje.entries) {
            FilterChip(
                selected = datos.tipo == tipo,
                onClick = { onTipoChange(tipo) },
                enabled = !isSaving,
                label = { Text(tipo.etiqueta) }
            )
        }
    }

    OutlinedTextField(
        value = datos.guia,
        onValueChange = onGuiaChange,
        label = { Text(if (guiaObligatoria) "Número de guía" else "Número de guía (opcional)") },
        placeholder = { Text("EY1001") },
        singleLine = true,
        enabled = !isSaving,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Ascii,
            capitalization = KeyboardCapitalization.Characters
        ),
        isError = errorGuia != null,
        supportingText = {
            Text(
                errorGuia ?: when {
                    !conSesion -> "Obligatoria si no has iniciado sesión"
                    guiaObligatoria -> "Obligatoria para los reclamos"
                    else -> "Opcional para consultas y sugerencias"
                }
            )
        },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = datos.nombre,
        onValueChange = onNombreChange,
        label = { Text("Nombre") },
        singleLine = true,
        enabled = !isSaving,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        isError = nombreInvalido,
        supportingText = {
            if (nombreInvalido) Text("Escribe al menos 3 letras")
        },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = datos.contacto,
        onValueChange = onContactoChange,
        label = { Text("Correo o teléfono") },
        singleLine = true,
        enabled = !isSaving,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        isError = contactoInvalido,
        supportingText = {
            Text(
                if (contactoInvalido) {
                    "Escribe un correo válido o un teléfono de 10 dígitos"
                } else {
                    "Para responderte, por ejemplo nombre@correo.com o 3001234567"
                }
            )
        },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = datos.mensaje,
        onValueChange = onMensajeChange,
        label = { Text("Mensaje") },
        minLines = 4,
        maxLines = 6,
        enabled = !isSaving,
        isError = mensajeCorto,
        supportingText = {
            Text(
                if (mensajeCorto) {
                    "Escribe al menos $MINIMO_CARACTERES_MENSAJE caracteres " +
                        "(${datos.mensaje.length}/$MAXIMO_CARACTERES_MENSAJE)"
                } else {
                    "${datos.mensaje.length}/$MAXIMO_CARACTERES_MENSAJE"
                }
            )
        },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )

    errorMessage?.let {
        Text(
            text = it,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (editando) {
            OutlinedButton(
                onClick = onCancelarEdicion,
                enabled = !isSaving,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("Descartar")
            }
        }
        Button(
            onClick = onEnviar,
            enabled = puedeEnviar,
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
        ) {
            if (isSaving) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Text(if (editando) "Guardar cambios" else "Enviar mensaje")
            }
        }
    }
}

@Composable
private fun TarjetaConfirmacion(texto: String, onEnviarOtro: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "✅ ¡Mensaje enviado!",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = texto,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Puedes ver su estado y nuestra respuesta en \"Mis mensajes\".",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = onEnviarOtro,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Enviar otro mensaje")
            }
        }
    }
}

@Composable
private fun ConsultaPorGuia(
    guia: String,
    habilitado: Boolean,
    onGuiaChange: (String) -> Unit,
    onConsultar: () -> Unit
) {
    Text(
        text = "Escribe tu número de guía para ver los mensajes que enviaste con ella.",
        style = MaterialTheme.typography.bodySmall
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = guia,
            onValueChange = onGuiaChange,
            label = { Text("Número de guía") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                capitalization = KeyboardCapitalization.Characters
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = onConsultar,
            enabled = habilitado && guia.isNotBlank(),
            modifier = Modifier.height(50.dp)
        ) {
            Text("Ver")
        }
    }
}

@Composable
private fun ListaMisMensajes(
    mensajes: List<Mensaje>,
    isLoading: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    textoVacio: String,
    editandoId: String?,
    onRetry: () -> Unit,
    onEditar: (Mensaje) -> Unit,
    onCancelar: (Mensaje) -> Unit
) {
    errorMessage?.let {
        ErrorConReintentar(
            errorMessage = it,
            onRetry = onRetry,
            habilitado = !isLoading && !isSaving
        )
    }

    when {
        isLoading -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        // Con error y sin datos no se muestra "vacío": el error ya explica qué pasó
        mensajes.isEmpty() && errorMessage == null -> EstadoVacioMensajes(textoVacio)

        else -> for (mensaje in mensajes) {
            TarjetaMensaje(
                mensaje = mensaje,
                acciones = if (mensaje.estado == EstadoMensaje.ABIERTO) {
                    {
                        OutlinedButton(
                            onClick = { onEditar(mensaje) },
                            enabled = !isSaving && editandoId != mensaje.id
                        ) {
                            Text(if (editandoId == mensaje.id) "Editando…" else "Editar")
                        }
                        TextButton(
                            onClick = { onCancelar(mensaje) },
                            enabled = !isSaving,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("Cancelar")
                        }
                    }
                } else {
                    {
                        Text(
                            text = "En atención por EnviaYa: ya no se puede editar ni cancelar.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            )
        }
    }
}
