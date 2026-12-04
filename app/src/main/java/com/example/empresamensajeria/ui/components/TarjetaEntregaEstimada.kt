package com.example.empresamensajeria.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.empresamensajeria.data.entrega.CalculadoraEntrega
import com.example.empresamensajeria.data.entrega.EntregaCalculada
import com.example.empresamensajeria.data.model.Festivo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val ESPANOL = Locale.forLanguageTag("es-CO")
private val ZONA_COLOMBIA = TimeZone.getTimeZone("America/Bogota")

/** "martes 9 de diciembre" */
private fun formatearDiaEntrega(milisegundos: Long): String =
    SimpleDateFormat("EEEE d 'de' MMMM", ESPANOL)
        .apply { timeZone = ZONA_COLOMBIA }
        .format(Date(milisegundos))

/** "8 dic" a partir de "2026-12-08" */
private fun formatearFestivo(festivo: Festivo): String {
    val entrada = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = ZONA_COLOMBIA }
    val salida = SimpleDateFormat("d MMM", ESPANOL).apply { timeZone = ZONA_COLOMBIA }
    val fecha = runCatching { entrada.parse(festivo.fecha) }.getOrNull() ?: return festivo.fecha
    return salida.format(fecha).replace(".", "")
}

/**
 * Tarjeta con la fecha estimada de entrega de la cotización (sin estado propio).
 * - isLoading: indicador mientras se consultan los festivos.
 * - entrega sin errorMessage: fecha verificada y festivos omitidos.
 * - entrega con errorMessage (error o respuesta vacía): fecha solo sin fines de semana,
 *   advertencia y botón "Reintentar". La cotización nunca se bloquea.
 * - Sin carga ni entrega: no se muestra nada.
 */
@Composable
fun TarjetaEntregaEstimada(
    entrega: EntregaCalculada?,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isLoading && entrega == null) return

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Calculando la fecha de entrega…",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else if (entrega != null) {
                ContenidoEntrega(entrega, errorMessage, onRetry)
            }
        }
    }
}

@Composable
private fun ContenidoEntrega(
    entrega: EntregaCalculada,
    errorMessage: String?,
    onRetry: () -> Unit
) {
    // Verificada = se pudieron consultar los festivos
    val verificada = errorMessage == null
    val esHoy = CalculadoraEntrega.esMismoDia(entrega.fechaEntrega, System.currentTimeMillis())
    val dia = formatearDiaEntrega(entrega.fechaEntrega)

    Text(
        text = "📅 Entrega estimada",
        style = MaterialTheme.typography.labelLarge
    )
    Text(
        text = if (esHoy) "Hoy, $dia" else dia.replaceFirstChar { it.uppercase() },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
    Text(
        text = when (entrega.diasHabiles) {
            0 -> "Entrega el mismo día hábil"
            1 -> "1 día hábil · sin contar fines de semana" + if (verificada) " ni festivos" else ""
            else -> "${entrega.diasHabiles} días hábiles · sin contar fines de semana" +
                if (verificada) " ni festivos" else ""
        },
        style = MaterialTheme.typography.bodySmall
    )

    for (festivo in entrega.festivosOmitidos) {
        Text(
            text = "Se omitió el festivo ${formatearFestivo(festivo)} – ${festivo.nombre}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }

    if (!verificada) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "⚠️ Fecha sin verificar festivos",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = "$errorMessage " +
                        "Solo se omitieron los fines de semana; la entrega podría tardar un día más si hay un festivo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Reintentar")
                }
            }
        }
    }
}
