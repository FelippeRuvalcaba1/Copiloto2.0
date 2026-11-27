package com.copiloto.tea.ui.bienvenida

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.copiloto.tea.data.Perfil
import com.copiloto.tea.ui.comun.CampoHora
import com.copiloto.tea.ui.comun.edadValida
import com.copiloto.tea.ui.comun.hora
import com.copiloto.tea.ui.comun.limpiarEdad

private const val PREGUNTAS = 4

/**
 * Se muestra la primera vez que se abre la app. Una pregunta por pantalla, siempre con
 * "Paso N de 4" arriba, para que se sepa cuánto falta.
 */
@Composable
fun BienvenidaScreen(perfilActual: Perfil, onListo: (Perfil) -> Unit) {
    var paso by rememberSaveable { mutableIntStateOf(0) }
    var nombre by rememberSaveable { mutableStateOf(perfilActual.nombre) }
    var despierta by rememberSaveable { mutableStateOf(perfilActual.despierta) }
    var duerme by rememberSaveable { mutableStateOf(perfilActual.duerme) }
    var edad by rememberSaveable { mutableStateOf(perfilActual.edad?.toString().orEmpty()) }

    val puedeSeguir = when (paso) {
        0 -> nombre.isNotBlank()
        3 -> edadValida(edad)
        else -> true
    }
    val siguiente = { if (puedeSeguir) paso++ }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .padding(24.dp)
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                if (paso < PREGUNTAS) {
                    Text(
                        "Paso ${paso + 1} de $PREGUNTAS",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (paso + 1) / PREGUNTAS.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(32.dp))
                }

                when (paso) {
                    0 -> {
                        Text("Hola", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Antes de empezar, unas preguntas para conocerte. Las puede contestar " +
                                "quien va a usar la app o alguien que le ayude.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Spacer(Modifier.height(24.dp))
                        Pregunta("¿Cómo te llamas?")
                        OutlinedTextField(
                            value = nombre,
                            onValueChange = { nombre = it },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next,
                            ),
                            keyboardActions = KeyboardActions(onNext = { siguiente() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    1 -> {
                        Pregunta("¿A qué hora te despiertas normalmente?")
                        Explicacion("Con esto empieza tu horario en Mi día.")
                        CampoHora("Me despierto", despierta) { despierta = it }
                    }

                    2 -> {
                        Pregunta("¿A qué hora te vas a dormir normalmente?")
                        Explicacion("Con esto termina tu horario en Mi día.")
                        CampoHora("Me duermo", duerme) { duerme = it }
                    }

                    3 -> {
                        Pregunta("¿Cuántos años tienes?")
                        OutlinedTextField(
                            value = edad,
                            onValueChange = { edad = limpiarEdad(it) },
                            singleLine = true,
                            suffix = { Text("años") },
                            isError = edad.isNotEmpty() && !edadValida(edad),
                            supportingText = {
                                if (edad.isNotEmpty() && !edadValida(edad)) Text("Escribe un número del 1 al 120.")
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { siguiente() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    else -> {
                        Text("Listo, ${nombre.trim()}", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(24.dp))
                        Resumen("Me despierto", despierta.hora())
                        Resumen("Me duermo", duerme.hora())
                        Resumen("Edad", "$edad años")
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Puedes cambiar estos datos cuando quieras en Más → Configuración.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                if (paso > 0) {
                    OutlinedButton(
                        onClick = { paso-- },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text("Atrás") }
                }
                if (paso < PREGUNTAS) {
                    Button(
                        onClick = siguiente,
                        enabled = puedeSeguir,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text("Siguiente") }
                } else {
                    Button(
                        onClick = {
                            onListo(
                                perfilActual.copy(
                                    nombre = nombre.trim(),
                                    despierta = despierta,
                                    duerme = duerme,
                                    edad = edad.toIntOrNull(),
                                    configurado = true,
                                )
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text("Empezar") }
                }
            }
        }
    }
}

@Composable
private fun Pregunta(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun Explicacion(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun Resumen(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.titleMedium)
    }
}
