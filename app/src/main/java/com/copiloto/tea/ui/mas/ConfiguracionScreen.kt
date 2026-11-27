package com.copiloto.tea.ui.mas

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.app.NotificationManagerCompat
import com.copiloto.tea.avisos.Avisos
import com.copiloto.tea.data.Almacen
import com.copiloto.tea.data.ModoAviso
import com.copiloto.tea.data.TamanoTexto
import com.copiloto.tea.ui.comun.CampoHora
import com.copiloto.tea.ui.comun.Pantalla
import com.copiloto.tea.ui.comun.Seccion
import com.copiloto.tea.ui.comun.edadValida
import com.copiloto.tea.ui.comun.limpiarEdad

/**
 * Los mismos datos de la bienvenida, para cambiarlos después. Nada se guarda hasta tocar
 * "Guardar cambios", así un cambio a medias no mueve el horario de Mi día.
 */
@Composable
fun ConfiguracionScreen(almacen: Almacen, onAtras: () -> Unit) {
    val datos by almacen.datos.collectAsStateWithLifecycle()
    val perfil = datos.perfil
    val context = LocalContext.current
    // Se revisa en cada composición: si la persona vuelve de Ajustes de Android, ya se ve el cambio.
    val notificacionesActivas = NotificationManagerCompat.from(context).areNotificationsEnabled()

    var nombre by remember { mutableStateOf(perfil.nombre) }
    var edad by remember { mutableStateOf(perfil.edad?.toString().orEmpty()) }
    var despierta by remember { mutableStateOf(perfil.despierta) }
    var duerme by remember { mutableStateOf(perfil.duerme) }
    var tamano by remember { mutableStateOf(perfil.tamanoTexto) }
    var modo by remember { mutableStateOf(perfil.modoAviso) }
    var alEmpezar by remember { mutableStateOf(perfil.avisarAlEmpezar) }
    var alTerminar by remember { mutableStateOf(perfil.avisarAlTerminar) }
    var guardado by remember { mutableStateOf(false) }

    val edadOk = edad.isEmpty() || edadValida(edad)
    val hayCambios = nombre.trim() != perfil.nombre ||
        edad.toIntOrNull() != perfil.edad ||
        despierta != perfil.despierta ||
        duerme != perfil.duerme ||
        tamano != perfil.tamanoTexto ||
        modo != perfil.modoAviso ||
        alEmpezar != perfil.avisarAlEmpezar ||
        alTerminar != perfil.avisarAlTerminar
    val sePuedeGuardar = hayCambios && nombre.isNotBlank() && edadOk

    Pantalla(titulo = "Configuración", onAtras = onAtras) { padding ->
        Column(
            Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Seccion("Sobre ti")
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it; guardado = false },
                label = { Text("Nombre") },
                singleLine = true,
                isError = nombre.isBlank(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = edad,
                onValueChange = { edad = limpiarEdad(it); guardado = false },
                label = { Text("Edad") },
                suffix = { Text("años") },
                singleLine = true,
                isError = !edadOk,
                supportingText = { if (!edadOk) Text("Escribe un número del 1 al 120.") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )

            Seccion("Mi horario")
            Text(
                "Mi día muestra las horas entre que te despiertas y te duermes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            CampoHora("Me despierto", despierta) { despierta = it; guardado = false }
            Spacer(Modifier.height(16.dp))
            CampoHora("Me duermo", duerme) { duerme = it; guardado = false }

            Seccion("Tamaño del texto")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TamanoTexto.entries.forEach { t ->
                    FilterChip(
                        selected = tamano == t,
                        onClick = { tamano = t; guardado = false },
                        label = { Text(t.etiqueta) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            // La vista previa se calcula contra el tamaño que ya está aplicado en la app.
            val base = MaterialTheme.typography.bodyLarge
            val factor = tamano.escala / perfil.tamanoTexto.escala
            Card(Modifier.fillMaxWidth()) {
                Text(
                    "Así se verá el texto en la app.",
                    style = base.copy(fontSize = base.fontSize * factor, lineHeight = base.lineHeight * factor),
                    modifier = Modifier.padding(16.dp),
                )
            }

            Seccion("Avisos de actividades")
            Text(
                "Avisan cuando empieza y cuando termina una actividad del calendario o una tarea con hora.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModoAviso.entries.forEach { m ->
                    FilterChip(
                        selected = modo == m,
                        onClick = { modo = m; guardado = false },
                        label = { Text(m.etiqueta) },
                    )
                }
            }
            Interruptor("Avisar cuando empieza", alEmpezar) { alEmpezar = it; guardado = false }
            Interruptor("Avisar cuando termina", alTerminar) { alTerminar = it; guardado = false }
            Text(
                "El aviso de \"terminó\" solo llega si la actividad tiene hora de fin, y dice qué sigue después.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            if (notificacionesActivas) {
                OutlinedButton(onClick = {
                    Avisos.mostrar(
                        context, ID_PRUEBA,
                        "Empieza ahora: Ejemplo",
                        "Así se ve y se siente un aviso con \"${modo.etiqueta.lowercase()}\".",
                        modo,
                    )
                }) { Text("Probar aviso") }
            } else {
                Text(
                    "Las notificaciones de la app están desactivadas, así que no llegará ningún aviso.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                OutlinedButton(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }) { Text("Activar notificaciones") }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    almacen.actualizarPerfil {
                        it.copy(
                            nombre = nombre.trim(),
                            edad = edad.toIntOrNull(),
                            despierta = despierta,
                            duerme = duerme,
                            tamanoTexto = tamano,
                            modoAviso = modo,
                            avisarAlEmpezar = alEmpezar,
                            avisarAlTerminar = alTerminar,
                        )
                    }
                    guardado = true
                },
                enabled = sePuedeGuardar,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text("Guardar cambios") }
            if (guardado && !hayCambios) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Cambios guardados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private const val ID_PRUEBA = 4242

@Composable
private fun Interruptor(texto: String, valor: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Text(texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = valor, onCheckedChange = onCambio)
    }
}
