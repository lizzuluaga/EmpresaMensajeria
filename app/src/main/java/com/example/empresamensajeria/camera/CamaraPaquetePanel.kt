package com.example.empresamensajeria.camera

import android.content.Context
import android.hardware.Sensor
import android.os.Environment
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.TorchState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.empresamensajeria.data.repository.FotoEnvioRepository
import com.example.empresamensajeria.sensors.NivelLuz
import com.example.empresamensajeria.sensors.rememberSensorReading
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Vista previa de la cámara trasera para fotografiar el paquete.
 * - Botón de flash (linterna) solo si la cámara tiene flash.
 * - Sensor de luz: con poca luz muestra un aviso fijo, resalta el flash y,
 *   al capturar con la linterna apagada, pregunta antes de tomar la foto.
 * Al salir se apaga la linterna y se libera la cámara (unbindAll).
 */
@Composable
fun CamaraPaquetePanel(
    onFotoGuardada: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    var camera by remember { mutableStateOf<Camera?>(null) }
    var isReady by remember { mutableStateOf(false) }
    var isInit by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var linternaEncendida by remember { mutableStateOf(false) }
    var mostrarDialogoLuz by remember { mutableStateOf(false) }

    // Si el panel se cierra mientras se guarda una foto, ese archivo se borra al terminar
    val panelActivo = remember { booleanArrayOf(true) }

    val tieneFlash = camera?.cameraInfo?.hasFlashUnit() == true

    // ---------- Sensor de luz ----------
    val luz = rememberSensorReading(Sensor.TYPE_LIGHT)
    val lux = luz.values.firstOrNull()
    // Antes de la primera lectura no se asume poca luz; solo cambia cuando llega un valor real
    var pocaLuz by remember { mutableStateOf(NivelLuz.POCA_LUZ_INICIAL) }
    LaunchedEffect(lux) {
        if (lux != null) pocaLuz = NivelLuz.hayPocaLuz(pocaLuz, lux)
    }
    // Con poca luz y la linterna apagada se sugiere encender el flash
    val sugerirFlash = pocaLuz && !linternaEncendida && tieneFlash

    DisposableEffect(context, lifecycleOwner, previewView, imageCapture) {

        var disposed = false
        var cameraProvider: ProcessCameraProvider? = null
        var boundCamera: Camera? = null

        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)

        providerFuture.addListener({
            if (!disposed) {
                try {
                    val provider = providerFuture.get()

                    if (!disposed) {
                        cameraProvider = provider

                        val preview = Preview.Builder().build()
                        preview.setSurfaceProvider(previewView.surfaceProvider)

                        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                        if (provider.hasCamera(cameraSelector)) {
                            provider.unbindAll()
                            val nueva = provider.bindToLifecycle(
                                lifecycleOwner,
                                cameraSelector,
                                preview,
                                imageCapture
                            )
                            boundCamera = nueva
                            camera = nueva

                            // La linterna se apaga sola al pausar la cámara: el botón sigue su estado real
                            nueva.cameraInfo.torchState.observe(lifecycleOwner) { estado ->
                                linternaEncendida = estado == TorchState.ON
                            }

                            errorMessage = null
                            isReady = true
                        } else {
                            errorMessage = "No hay cámara trasera disponible"
                            isReady = false
                        }
                    }
                } catch (exception: Exception) {
                    errorMessage = "Error al iniciar la cámara: " +
                        (exception.message ?: "error desconocido")
                    isReady = false
                }

                isInit = false
            }
        }, executor)

        onDispose {
            disposed = true
            panelActivo[0] = false
            boundCamera?.let {
                it.cameraInfo.torchState.removeObservers(lifecycleOwner)
                it.cameraControl.enableTorch(false)
            }
            cameraProvider?.unbindAll()
            camera = null
        }
    }

    fun cambiarLinterna(encender: Boolean) {
        val actual = camera ?: return
        actual.cameraControl.enableTorch(encender)
        linternaEncendida = encender
    }

    fun capturar() {
        if (!isReady || isSaving) return
        isSaving = true
        errorMessage = null

        capturePhoto(
            context = context,
            imageCapture = imageCapture,
            onSaved = { archivo ->
                isSaving = false
                if (panelActivo[0]) {
                    onFotoGuardada(archivo.absolutePath)
                } else {
                    archivo.delete()
                }
            },
            onError = { mensaje ->
                isSaving = false
                errorMessage = mensaje
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {

        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        if (!isReady && isInit) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        // ---------- Avisos sobre la vista previa ----------
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Fijo: solo desaparece cuando el sensor vuelve a detectar buena luz o se enciende la linterna.
            // El sensor está adelante y la linterna atrás, por eso con la linterna encendida
            // la lectura no cambia: se confía en el flash y se muestra un indicador positivo.
            if (pocaLuz && linternaEncendida) {
                AvisoCamara(
                    texto = "Flash encendido · listo para la foto",
                    fondo = MaterialTheme.colorScheme.primaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onPrimaryContainer,
                    discreto = true
                )
            } else if (pocaLuz) {
                AvisoCamara(
                    texto = if (tieneFlash) {
                        "💡 Iluminación baja · enciende el flash o busca más luz"
                    } else {
                        "💡 Iluminación baja · busca un lugar con más luz"
                    },
                    detalle = "El sensor está en la parte superior frontal del teléfono",
                    fondo = MaterialTheme.colorScheme.secondary,
                    colorTexto = MaterialTheme.colorScheme.onSecondary
                )
            }
            // Lectura en vivo del sensor, discreta
            if (luz.available) {
                AvisoCamara(
                    texto = if (lux != null) "Luz: ${lux.roundToInt()} lx" else "Luz: midiendo…",
                    fondo = Color.Black.copy(alpha = 0.45f),
                    colorTexto = Color.White.copy(alpha = 0.85f),
                    discreto = true
                )
            } else {
                AvisoCamara(
                    texto = "Sensor de luz no disponible",
                    fondo = Color.Black.copy(alpha = 0.45f),
                    colorTexto = Color.White.copy(alpha = 0.85f),
                    discreto = true
                )
            }
            errorMessage?.let {
                AvisoCamara(
                    texto = it,
                    fondo = MaterialTheme.colorScheme.errorContainer,
                    colorTexto = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        // ---------- Controles ----------
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Botón de flash (se oculta si la cámara no tiene flash)
            Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                if (tieneFlash) {
                    BotonFlash(
                        encendido = linternaEncendida,
                        resaltado = sugerirFlash,
                        onClick = { cambiarLinterna(!linternaEncendida) }
                    )
                }
            }

            Button(
                onClick = {
                    if (pocaLuz && !linternaEncendida) mostrarDialogoLuz = true else capturar()
                },
                enabled = isReady && !isSaving,
                shape = CircleShape,
                border = BorderStroke(4.dp, Color.White),
                contentPadding = ButtonDefaults.TextButtonContentPadding,
                modifier = Modifier.size(80.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = "Tomar foto del paquete",
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            // Mantiene el botón de captura centrado
            Spacer(modifier = Modifier.size(64.dp))
        }
    }

    if (mostrarDialogoLuz) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoLuz = false },
            title = { Text("Poca luz") },
            text = { Text("Hay poca luz, la foto puede quedar oscura.") },
            confirmButton = {
                if (tieneFlash) {
                    Button(
                        onClick = {
                            mostrarDialogoLuz = false
                            cambiarLinterna(true)
                        }
                    ) { Text("Encender flash") }
                } else {
                    Button(
                        onClick = {
                            mostrarDialogoLuz = false
                            capturar()
                        }
                    ) { Text("Tomar así") }
                }
            },
            dismissButton = {
                if (tieneFlash) {
                    TextButton(
                        onClick = {
                            mostrarDialogoLuz = false
                            capturar()
                        }
                    ) { Text("Tomar así") }
                } else {
                    TextButton(onClick = { mostrarDialogoLuz = false }) { Text("Cancelar") }
                }
            }
        )
    }
}

@Composable
private fun AvisoCamara(
    texto: String,
    fondo: Color,
    colorTexto: Color,
    discreto: Boolean = false,
    // Línea pequeña opcional debajo del texto principal
    detalle: String? = null
) {
    Surface(
        color = fondo,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 14.dp,
                vertical = if (discreto) 6.dp else 10.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = texto,
                color = colorTexto,
                style = if (discreto) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
                fontWeight = if (discreto) FontWeight.Normal else FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            if (detalle != null) {
                Text(
                    text = detalle,
                    color = colorTexto.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** Flash: encendido = color principal; con poca luz = color de acento con un pulso suave. */
@Composable
private fun BotonFlash(
    encendido: Boolean,
    resaltado: Boolean,
    onClick: () -> Unit
) {
    val color by animateColorAsState(
        targetValue = when {
            encendido -> MaterialTheme.colorScheme.primary
            resaltado -> MaterialTheme.colorScheme.secondary
            else -> Color.Black.copy(alpha = 0.45f)
        },
        label = "colorFlash"
    )
    val pulso = rememberInfiniteTransition(label = "pulsoFlash")
    val escalaPulso by pulso.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "escalaFlash"
    )

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = color,
        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.8f)),
        modifier = Modifier
            .size(56.dp)
            .scale(if (resaltado) escalaPulso else 1f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (encendido) Icons.Default.FlashOn else Icons.Default.FlashOff,
                contentDescription = if (encendido) "Apagar flash" else "Encender flash",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/** Archivo EnviaYa_<fecha>.jpg en la carpeta de fotos privada de la app. */
private fun createPhotoFile(context: Context): File {
    val directory =
        context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            ?: File(context.filesDir, "Pictures")

    if (!directory.exists()) {
        check(directory.mkdirs()) {
            "No se pudo crear la carpeta de fotos"
        }
    }

    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())

    return File(directory, "${FotoEnvioRepository.PREFIJO_FOTO}$timestamp.jpg")
}

private fun capturePhoto(
    context: Context,
    imageCapture: ImageCapture,
    onSaved: (File) -> Unit,
    onError: (String) -> Unit
) {
    val photoFile = try {
        createPhotoFile(context)
    } catch (exception: Exception) {
        onError(
            "No se pudo preparar el archivo: " +
                (exception.message ?: "error desconocido")
        )
        return
    }

    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {

            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                onSaved(photoFile)
            }

            override fun onError(exception: ImageCaptureException) {
                photoFile.delete()
                onError("No se pudo tomar la foto. Intenta de nuevo.")
            }
        }
    )
}
