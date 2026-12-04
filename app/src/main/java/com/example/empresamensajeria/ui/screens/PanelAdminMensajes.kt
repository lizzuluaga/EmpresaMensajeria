package com.example.empresamensajeria.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.empresamensajeria.data.model.EstadoMensaje
import com.example.empresamensajeria.data.model.Mensaje
import com.example.empresamensajeria.data.model.TipoMensaje
import com.example.empresamensajeria.ui.components.DialogoFotoAmpliada
import com.example.empresamensajeria.ui.components.ErrorConReintentar
import com.example.empresamensajeria.ui.components.EstadoVacioMensajes
import com.example.empresamensajeria.ui.components.EtiquetaEstadoMensaje
import com.example.empresamensajeria.ui.components.ImagenFotoPaquete
import com.example.empresamensajeria.ui.components.RespuestaEnviaYa
import com.example.empresamensajeria.ui.components.SeccionTitulo
import com.example.empresamensajeria.ui.components.TarjetaMensaje
import com.example.empresamensajeria.ui.components.emojiTipoMensaje
import com.example.empresamensajeria.ui.components.formatearFechaHora
import com.example.empresamensajeria.ui.viewmodel.MensajesAdminViewModel
import com.example.empresamensajeria.ui.viewmodel.MensajesAdminViewModelFactory

// ---------- Pestaña Mensajes (API propia en MockAPI) ----------

@Composable
internal fun PestanaMensajes(
    factory: MensajesAdminViewModelFactory,
    viewModel: MensajesAdminViewModel = viewModel(factory = factory)
) {
    val mensajes by viewModel.mensajes.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val filtro by viewModel.filtro.collectAsStateWithLifecycle()
    val seleccionadoId by viewModel.seleccionadoId.collectAsStateWithLifecycle()
    val fotosPorGuia by viewModel.fotosPorGuia.collectAsStateWithLifecycle()

    val filtrados = remember(mensajes, filtro) {
        if (filtro == null) mensajes else mensajes.filter { it.estado == filtro }
    }
    val abiertos = mensajes.count { it.estado == EstadoMensaje.ABIERTO }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (abiertos == 1) "1 mensaje abierto" else "$abiertos mensajes abiertos",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (abiertos > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = viewModel::loadMensajes,
                enabled = !isLoading && !isSaving
            ) {
                Text("Actualizar")
            }
        }

        FiltrosEstadoMensaje(filtro, viewModel::onFiltroChange)

        ListaMensajesAdmin(
            mensajes = filtrados,
            isLoading = isLoading,
            isSaving = isSaving,
            errorMessage = errorMessage,
            hayFiltro = filtro != null,
            onRetry = viewModel::loadMensajes,
            onClick = viewModel::seleccionar
        )
    }

    val seleccionado = mensajes.find { it.id == seleccionadoId }
    if (seleccionado != null) {
        HojaDetalleMensaje(
            mensaje = seleccionado,
            rutaFoto = seleccionado.guia.takeIf { it.isNotBlank() }?.let { fotosPorGuia[it.uppercase()] },
            isSaving = isSaving,
            errorMessage = errorMessage,
            onGuardar = { estado, respuesta -> viewModel.guardarAtencion(seleccionado, estado, respuesta) },
            onEliminar = { viewModel.eliminarMensaje(seleccionado) },
            onCerrar = viewModel::cerrarDetalle
        )
    }
}

@Composable
private fun FiltrosEstadoMensaje(filtro: EstadoMensaje?, onFiltroChange: (EstadoMensaje?) -> Unit) {
    // null = Todos
    val opciones: List<EstadoMensaje?> = listOf(null) + EstadoMensaje.entries
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(opciones) { opcion ->
            FilterChip(
                selected = filtro == opcion,
                onClick = { onFiltroChange(opcion) },
                label = { Text(opcion?.etiqueta ?: "Todos") }
            )
        }
    }
}

@Composable
private fun ListaMensajesAdmin(
    mensajes: List<Mensaje>,
    isLoading: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    hayFiltro: Boolean,
    onRetry: () -> Unit,
    onClick: (Mensaje) -> Unit
) {
    when {
        isLoading && mensajes.isEmpty() -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (errorMessage != null) {
                item {
                    ErrorConReintentar(
                        errorMessage = errorMessage,
                        onRetry = onRetry,
                        habilitado = !isLoading && !isSaving
                    )
                }
            }
            if (isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                    }
                }
            }
            if (mensajes.isEmpty() && errorMessage == null && !isLoading) {
                item {
                    EstadoVacioMensajes(
                        if (hayFiltro) "No hay mensajes con este estado." else "Aún no hay mensajes de clientes."
                    )
                }
            }
            items(mensajes, key = { it.id }) { mensaje ->
                TarjetaMensaje(
                    mensaje = mensaje,
                    mostrarRemitente = true,
                    onClick = { onClick(mensaje) }
                )
            }
        }
    }
}

// ---------- Detalle: estado, respuesta y eliminar ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaDetalleMensaje(
    mensaje: Mensaje,
    rutaFoto: String?,
    isSaving: Boolean,
    errorMessage: String?,
    onGuardar: (EstadoMensaje, String) -> Unit,
    onEliminar: () -> Unit,
    onCerrar: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Borradores del admin; se conservan al girar la pantalla (uno por mensaje)
    var estado by rememberSaveable(mensaje.id) { mutableStateOf(mensaje.estado) }
    var respuesta by rememberSaveable(mensaje.id) { mutableStateOf(mensaje.respuesta) }
    var confirmarEliminar by rememberSaveable(mensaje.id) { mutableStateOf(false) }
    var fotoAmpliada by rememberSaveable(mensaje.id) { mutableStateOf(false) }

    val hayCambios = estado != mensaje.estado || respuesta.trim() != mensaje.respuesta.trim()

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = sheetState,
        // Los insets se aplican en el contenido para que el formulario suba con el teclado
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${emojiTipoMensaje(mensaje.tipo)} ${mensaje.tipo.etiqueta}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                EtiquetaEstadoMensaje(mensaje.estado)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DatoMensaje("Guía", mensaje.guia.ifBlank { "Sin guía" })
                    DatoMensaje("Fecha", if (mensaje.fecha > 0L) formatearFechaHora(mensaje.fecha) else "—")
                    DatoMensaje("Nombre", mensaje.nombre)
                    DatoMensaje("Contacto", mensaje.contacto)
                    DatoMensaje("Cuenta", mensaje.usuarioId.ifBlank { "Sin sesión" })
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text(text = mensaje.mensaje, style = MaterialTheme.typography.bodyMedium)
                }
            }

            // Reclamo con guía que tiene foto del paquete: se muestra la miniatura
            if (mensaje.tipo == TipoMensaje.RECLAMO && rutaFoto != null) {
                SeccionTitulo("Foto del paquete")
                ImagenFotoPaquete(
                    ruta = rutaFoto,
                    ladoMaximoPx = 400,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { fotoAmpliada = true }
                )
            }

            if (mensaje.respuesta.isNotBlank()) {
                RespuestaEnviaYa(mensaje.respuesta)
            }

            SeccionTitulo("Atender")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (opcion in EstadoMensaje.entries) {
                    FilterChip(
                        selected = estado == opcion,
                        onClick = { estado = opcion },
                        enabled = !isSaving,
                        label = { Text(opcion.etiqueta) }
                    )
                }
            }
            OutlinedTextField(
                value = respuesta,
                onValueChange = { if (it.length <= 500) respuesta = it },
                label = { Text("Respuesta de EnviaYa") },
                minLines = 3,
                maxLines = 6,
                enabled = !isSaving,
                supportingText = { Text("${respuesta.length}/500 · el cliente la verá en \"Mis mensajes\"") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            errorMessage?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { confirmarEliminar = true },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Eliminar")
                }
                Button(
                    onClick = { onGuardar(estado, respuesta) },
                    enabled = hayCambios && !isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Guardar")
                    }
                }
            }
        }
    }

    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("Eliminar mensaje") },
            text = {
                Text(
                    "Se eliminará el ${mensaje.tipo.etiqueta.lowercase()} de ${mensaje.nombre} " +
                        "de la API. Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmarEliminar = false
                        onEliminar()
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") }
            }
        )
    }

    if (fotoAmpliada && rutaFoto != null) {
        DialogoFotoAmpliada(
            ruta = rutaFoto,
            titulo = "Paquete ${mensaje.guia}",
            onCerrar = { fotoAmpliada = false }
        )
    }
}

@Composable
private fun DatoMensaje(etiqueta: String, valor: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = etiqueta, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
