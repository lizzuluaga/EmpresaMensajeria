package com.example.empresamensajeria

import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.empresamensajeria.navigation.AppNavegacion
import com.example.empresamensajeria.ui.theme.EmpresaMensajeriaTheme
import com.example.empresamensajeria.ui.viewmodel.ContactoViewModelFactory
import com.example.empresamensajeria.ui.viewmodel.EntregaEstimadaViewModelFactory
import com.example.empresamensajeria.ui.viewmodel.MensajesAdminViewModelFactory
import com.example.empresamensajeria.ui.viewmodel.FotoPaqueteViewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as EnviaYaApplication

        // CONFIGURACIÓN RETROFIT (festivos de Colombia, Nager.Date)
        // El repositorio vive en EnviaYaApplication para conservar su caché de años.
        val festivosRepository = app.festivosRepository

        val entregaFactory = EntregaEstimadaViewModelFactory(festivosRepository)

        // CONFIGURACIÓN CÁMARA (foto del paquete)
        val fotoFactory = FotoPaqueteViewModelFactory()

        // CONFIGURACIÓN RETROFIT (API propia en MockAPI: consultas, reclamos y sugerencias)
        val mensajeRepository = app.mensajeRepository

        val contactoFactory = ContactoViewModelFactory(mensajeRepository, app.envioRepository)

        val mensajesFactory = MensajesAdminViewModelFactory(mensajeRepository, app.fotoEnvioRepository)

        // Al abrir la app desde cero, se borran las fotos que quedaron sin asociar a un envío
        // (por ejemplo, si la app se cerró en medio de una cotización)
        if (savedInstanceState == null) {
            lifecycleScope.launch {
                try {
                    app.fotoEnvioRepository.eliminarFotosHuerfanas(
                        getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Es solo limpieza: si falla, se intenta la próxima vez que se abra la app
                }
            }
        }

        setContent {
            EmpresaMensajeriaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    AppNavegacion(
                        entregaFactory = entregaFactory,
                        fotoFactory = fotoFactory,
                        contactoFactory = contactoFactory,
                        mensajesFactory = mensajesFactory
                    )
                }

            }
        }
    }
}
