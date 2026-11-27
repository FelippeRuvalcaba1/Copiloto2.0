package com.copiloto.tea.ui.padres

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.copiloto.tea.avisos.Avisos
import com.copiloto.tea.data.Perfil
import com.copiloto.tea.ui.comun.Seccion

@Composable
fun Ajustes(perfil: Perfil, onGuardar: (Perfil) -> Unit, onCerrar: () -> Unit) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf(perfil.pinPadres) }
    var vibrar by remember { mutableStateOf(perfil.vibrarEnPausa) }

    val pinValido = pin.isEmpty() || pin.length == 4

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Ajustes") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "El nombre, la edad y el horario se cambian en Más \u2192 Configuración.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(4) },
                    label = { Text("PIN de padres (4 números)") },
                    supportingText = { Text("Déjalo vacío para no pedir PIN.") },
                    isError = !pinValido,
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )

                Seccion("Pausa")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Vibrar suave al cambiar de fase", modifier = Modifier.weight(1f))
                    Switch(checked = vibrar, onCheckedChange = { vibrar = it })
                }
                Text(
                    "Pausas tomadas hasta hoy: ${perfil.pausasTomadas}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (!Avisos.puedeSerExacto(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Seccion("Avisos")
                    Text(
                        "Los avisos pueden llegar con unos minutos de retraso. Para que lleguen a la hora exacta, " +
                            "activa \"Alarmas y recordatorios\" para esta app.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                        )
                    }) { Text("Abrir ajustes") }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = pinValido,
                onClick = { onGuardar(perfil.copy(pinPadres = pin, vibrarEnPausa = vibrar)) },
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    )
}
