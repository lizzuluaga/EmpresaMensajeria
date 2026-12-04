package com.example.empresamensajeria.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Lee la foto reducida (para que quepa en [ladoMaximoPx]) y girada según su orientación EXIF.
 * Devuelve null si el archivo no existe o no se puede leer. Debe llamarse fuera del hilo principal.
 */
fun cargarFotoReducida(ruta: String, ladoMaximoPx: Int): Bitmap? {
    val archivo = File(ruta)
    if (!archivo.exists()) return null

    // 1. Solo las medidas, sin cargar la imagen en memoria
    val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(ruta, medidas)
    if (medidas.outWidth <= 0 || medidas.outHeight <= 0) return null

    // 2. inSampleSize: potencia de 2 que deja el lado mayor cerca de ladoMaximoPx
    var muestra = 1
    while (maxOf(medidas.outWidth, medidas.outHeight) / (muestra * 2) >= ladoMaximoPx) {
        muestra *= 2
    }
    val bitmap = BitmapFactory.decodeFile(
        ruta,
        BitmapFactory.Options().apply { inSampleSize = muestra }
    ) ?: return null

    // 3. La cámara guarda la orientación en EXIF en lugar de girar los píxeles
    val orientacion = try {
        ExifInterface(ruta).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
    } catch (e: Exception) {
        ExifInterface.ORIENTATION_NORMAL
    }
    val matriz = Matrix()
    when (orientacion) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matriz.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matriz.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matriz.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matriz.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matriz.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matriz.postRotate(90f)
            matriz.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matriz.postRotate(270f)
            matriz.postScale(-1f, 1f)
        }
        else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)
}

/** Estado de la carga: null mientras carga; luego la imagen o el aviso de que no está disponible. */
private class FotoCargada(val imagen: ImageBitmap?)

/**
 * Muestra la foto guardada en [ruta]. Mientras carga se ve un indicador;
 * si el archivo no existe, el texto "Foto no disponible".
 */
@Composable
fun ImagenFotoPaquete(
    ruta: String,
    modifier: Modifier = Modifier,
    ladoMaximoPx: Int = 1080,
    contentScale: ContentScale = ContentScale.Crop,
    textoNoDisponible: String = "Foto no disponible"
) {
    val foto by produceState<FotoCargada?>(initialValue = null, ruta, ladoMaximoPx) {
        value = FotoCargada(
            try {
                withContext(Dispatchers.IO) {
                    cargarFotoReducida(ruta, ladoMaximoPx)?.asImageBitmap()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        )
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        val cargada = foto
        val imagen = cargada?.imagen
        when {
            cargada == null -> CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp
            )

            imagen == null -> Text(
                text = textoNoDisponible,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(4.dp)
            )

            else -> Image(
                bitmap = imagen,
                contentDescription = "Foto del paquete",
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** La foto en pantalla completa, sobre fondo oscuro. Se cierra con el botón o con "atrás". */
@Composable
fun DialogoFotoAmpliada(
    ruta: String,
    titulo: String,
    onCerrar: () -> Unit
) {
    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            ImagenFotoPaquete(
                ruta = ruta,
                ladoMaximoPx = 2048,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
            )
            TextButton(onClick = onCerrar, modifier = Modifier.padding(top = 8.dp)) {
                Text("Cerrar", color = Color.White)
            }
        }
    }
}
