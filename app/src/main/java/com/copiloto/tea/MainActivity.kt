package com.copiloto.tea

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.copiloto.tea.avisos.Avisos
import com.copiloto.tea.ui.bienvenida.BienvenidaScreen
import com.copiloto.tea.ui.Navegacion
import com.copiloto.tea.ui.theme.TemaCopiloto

class MainActivity : ComponentActivity() {

    private val pedirNotificaciones =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* si dice que no, la app sigue funcionando */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pedirNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val datos by almacen.datos.collectAsStateWithLifecycle()
            val perfil = datos.perfil
            TemaCopiloto(escalaTexto = perfil.tamanoTexto.escala) {
                if (perfil.configurado) {
                    Navegacion(almacen)
                } else {
                    BienvenidaScreen(
                        perfilActual = perfil,
                        onListo = { nuevo -> almacen.actualizarPerfil { nuevo } },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Por si cambió la hora del teléfono o se dio permiso de alarmas exactas mientras tanto.
        Avisos.reprogramarTodo(this, almacen.datos.value)
    }
}
