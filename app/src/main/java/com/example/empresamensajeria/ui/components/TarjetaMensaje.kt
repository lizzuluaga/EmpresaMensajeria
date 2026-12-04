package com.example.empresamensajeria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.empresamensajeria.data.model.EstadoMensaje
import com.example.empresamensajeria.data.model.Mensaje
import com.example.empresamensajeria.data.model.TipoMensaje

@Composable
fun colorEstadoMensaje(estado: EstadoMensaje): Color = when (estado) {
    // Naranja: todavía nadie lo ha revisado
    EstadoMensaje.ABIERTO -> MaterialTheme.colorScheme.secondary
    EstadoMensaje.EN_REVISION -> MaterialTheme.colorScheme.primary
    EstadoMensaje.RESUELTO -> Color(0xFF43A047)
}

@Composable
fun EtiquetaEstadoMensaje(
    estado: EstadoMensaje,
    modifier: Modifier = Modifier
) {
    val color = colorEstadoMensaje(estado)
    Box(
        modifier = modifier
            .background(color.copy(alpha = 0.15f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = estado.etiqueta,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

fun emojiTipoMensaje(tipo: TipoMensaje): String = when (tipo) {
    TipoMensaje.CONSULTA -> "💬"
    TipoMensaje.RECLAMO -> "⚠️"
    TipoMensaje.SUGERENCIA -> "💡"
}

/**
 * Tarjeta de un mensaje: tipo, guía, fecha, estado y, si existe, la respuesta de EnviaYa destacada.
 * [acciones] se dibuja abajo (por ejemplo "Editar" y "Cancelar").
 */
@Composable
fun TarjetaMensaje(
    mensaje: Mensaje,
    modifier: Modifier = Modifier,
    mostrarRemitente: Boolean = false,
    onClick: (() -> Unit)? = null,
    acciones: (@Composable RowScope.() -> Unit)? = null
) {
    val contenido: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${emojiTipoMensaje(mensaje.tipo)} ${mensaje.tipo.etiqueta}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                EtiquetaEstadoMensaje(mensaje.estado)
            }
            Text(
                text = buildString {
                    append(if (mensaje.guia.isBlank()) "Sin guía" else "Guía ${mensaje.guia}")
                    if (mensaje.fecha > 0L) append(" · ${formatearFechaHora(mensaje.fecha)}")
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            if (mostrarRemitente) {
                Text(
                    text = "${mensaje.nombre} · ${mensaje.contacto}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = mensaje.mensaje,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (onClick != null) 3 else Int.MAX_VALUE
            )

            if (mensaje.respuesta.isNotBlank()) {
                RespuestaEnviaYa(mensaje.respuesta)
            }

            if (acciones != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    content = acciones
                )
            }
        }
    }

    val colores = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = colores
        ) { contenido() }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = colores
        ) { contenido() }
    }
}

/** La respuesta de EnviaYa, destacada con el color principal. */
@Composable
fun RespuestaEnviaYa(respuesta: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Respuesta de EnviaYa",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = respuesta,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

/** Lista vacía de mensajes. */
@Composable
fun EstadoVacioMensajes(
    texto: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = "📭", style = MaterialTheme.typography.displaySmall)
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}

/** Error al hablar con la API: texto y botón "Reintentar". */
@Composable
fun ErrorConReintentar(
    errorMessage: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            OutlinedButton(
                onClick = onRetry,
                enabled = habilitado,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Reintentar")
            }
        }
    }
}
