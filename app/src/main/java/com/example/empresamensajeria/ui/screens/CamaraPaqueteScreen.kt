package com.example.empresamensajeria.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.empresamensajeria.camera.CamaraPaquetePanel
import com.example.empresamensajeria.ui.components.ImagenFotoPaquete

/**
 * Pantalla completa para fotografiar el paquete (sin estado propio de la foto):
 * - Sin permiso: explicación y botón para pedirlo (o para abrir los ajustes si se negó para siempre).
 * - Con permiso y sin foto: la cámara.
 * - Con una foto recién tomada [fotoPendiente]: la foto con "Repetir" y "Usar foto".
 */
@Composable
fun PantallaCamaraPaquete(
    fotoPendiente: String?,
    onFotoCapturada: (String) -> Unit,
    onUsarFoto: () -> Unit,
    onRepetirFoto: () -> Unit,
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
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCerrar) {
                    Text("✕", color = Color.White, style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = if (fotoPendiente == null) "Foto del paquete" else "¿Usar esta foto?",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (fotoPendiente != null) {
                    RevisionFoto(
                        ruta = fotoPendiente,
                        onUsarFoto = onUsarFoto,
                        onRepetirFoto = onRepetirFoto
                    )
                } else {
                    CamaraConPermiso(onFotoCapturada = onFotoCapturada)
                }
            }
        }
    }
}

@Composable
private fun RevisionFoto(
    ruta: String,
    onUsarFoto: () -> Unit,
    onRepetirFoto: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ImagenFotoPaquete(
            ruta = ruta,
            ladoMaximoPx = 2048,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onRepetirFoto,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("Repetir")
            }
            Button(
                onClick = onUsarFoto,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("Usar foto")
            }
        }
    }
}

@Composable
private fun CamaraConPermiso(onFotoCapturada: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = remember(context) { context.buscarActivity() }

    var hasPermission by remember { mutableStateOf(tienePermisoCamara(context)) }
    // Se pide automáticamente solo la primera vez que se abre la pantalla
    var permisoSolicitado by rememberSaveable { mutableStateOf(false) }
    // Negado con "No volver a preguntar": solo se puede activar desde los ajustes
    var negadoPermanente by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        permisoSolicitado = true
        negadoPermanente = !granted && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
    }

    LaunchedEffect(Unit) {
        if (!hasPermission && !permisoSolicitado) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Al volver de los ajustes de la app se revisa otra vez el permiso
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = tienePermisoCamara(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (hasPermission) {
        CamaraPaquetePanel(onFotoGuardada = onFotoCapturada)
    } else if (permisoSolicitado) {
        PermisoCamaraNegado(
            negadoPermanente = negadoPermanente,
            onPermitir = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onAbrirAjustes = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        )
    }
}

@Composable
private fun PermisoCamaraNegado(
    negadoPermanente: Boolean,
    onPermitir: () -> Unit,
    onAbrirAjustes: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("📷", style = MaterialTheme.typography.displaySmall)
                Text(
                    text = "Necesitamos acceso a la cámara",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (negadoPermanente) {
                        "El permiso de cámara está desactivado. Actívalo en los ajustes de la app " +
                            "(Permisos → Cámara) para fotografiar el paquete."
                    } else {
                        "La foto del paquete es obligatoria para solicitar el envío: sirve como " +
                            "constancia de cómo lo entregaste. Solo se usa para eso."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = if (negadoPermanente) onAbrirAjustes else onPermitir,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(if (negadoPermanente) "Abrir ajustes" else "Permitir acceso a la cámara")
                }
            }
        }
    }
}

private fun tienePermisoCamara(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private tailrec fun Context.buscarActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActivity()
    else -> null
}
