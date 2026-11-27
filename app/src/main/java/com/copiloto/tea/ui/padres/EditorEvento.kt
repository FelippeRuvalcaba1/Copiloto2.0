package com.copiloto.tea.ui.padres

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.copiloto.tea.data.Evento
import com.copiloto.tea.data.TipoEvento
import com.copiloto.tea.data.nuevoId
import com.copiloto.tea.ui.comun.Seccion
import com.copiloto.tea.ui.comun.elegirFecha
import com.copiloto.tea.ui.comun.elegirHora
import com.copiloto.tea.ui.comun.hora
import com.copiloto.tea.ui.comun.largo
import java.time.LocalDate
import java.time.LocalTime

private val opcionesAviso = listOf(0, 5, 10, 15, 30, 60)
private val opcionesRepetir = listOf(0, 4, 8, 12)

/**
 * Sirve para crear y para editar. Al crear se puede repetir semanalmente: se generan eventos
 * independientes, así cada uno se puede mover o borrar sin afectar a los demás
 * (por ejemplo, cuando una terapia se cancela una sola semana).
 */
@Composable
fun EditorEvento(
    inicial: Evento?,
    fechaSugerida: LocalDate,
    onGuardar: (List<Evento>) -> Unit,
    onCancelar: () -> Unit,
) {
    val context = LocalContext.current

    var titulo by remember { mutableStateOf(inicial?.titulo.orEmpty()) }
    var tipo by remember { mutableStateOf(inicial?.tipo ?: TipoEvento.ESCUELA) }
    var fecha by remember { mutableStateOf(inicial?.fecha ?: fechaSugerida) }
    var inicio by remember { mutableStateOf(inicial?.inicio ?: LocalTime.of(9, 0)) }
    var fin by remember { mutableStateOf(inicial?.fin) }
    var lugar by remember { mutableStateOf(inicial?.lugar.orEmpty()) }
    var nota by remember { mutableStateOf(inicial?.nota.orEmpty()) }
    var aviso by remember { mutableIntStateOf(inicial?.avisoMin ?: 15) }
    var semanas by remember { mutableIntStateOf(0) }

    val horasMal = fin?.let { it <= inicio } == true
    val sePuedeGuardar = titulo.isNotBlank() && !horasMal

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(if (inicial == null) "Nueva actividad" else "Editar actividad") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text("Actividad") },
                    placeholder = { Text("Ej. Terapia de lenguaje") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )

                Seccion("Tipo")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    TipoEvento.entries.forEach { t ->
                        FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(t.etiqueta) })
                    }
                }

                Seccion("Cuándo")
                OutlinedButton(
                    onClick = { elegirFecha(context, fecha) { fecha = it } },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(fecha.largo()) }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { elegirHora(context, inicio) { inicio = it } },
                        modifier = Modifier.weight(1f),
                    ) { Text("De ${inicio.hora()}") }
                    OutlinedButton(
                        onClick = { elegirHora(context, fin ?: inicio.plusHours(1)) { fin = it } },
                        modifier = Modifier.weight(1f),
                    ) { Text(fin?.let { "A ${it.hora()}" } ?: "Hora de fin") }
                }
                if (fin != null) {
                    TextButton(onClick = { fin = null }) { Text("Quitar hora de fin") }
                }
                if (horasMal) {
                    Text(
                        "La hora de fin tiene que ser después de la de inicio.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = lugar,
                    onValueChange = { lugar = it },
                    label = { Text("Lugar (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = nota,
                    onValueChange = { nota = it },
                    label = { Text("Qué necesita saber o llevar") },
                    placeholder = { Text("Ej. Llevar el cuaderno azul. Habrá música fuerte.") },
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )

                Seccion("Avisar antes")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    opcionesAviso.forEach { m ->
                        FilterChip(
                            selected = aviso == m,
                            onClick = { aviso = m },
                            label = { Text(if (m == 0) "No" else "$m min") },
                        )
                    }
                }

                if (inicial == null) {
                    Seccion("Repetir cada semana")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        opcionesRepetir.forEach { n ->
                            FilterChip(
                                selected = semanas == n,
                                onClick = { semanas = n },
                                label = { Text(if (n == 0) "No repetir" else "$n semanas") },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = sePuedeGuardar,
                onClick = {
                    val base = (inicial ?: Evento(titulo = "", fecha = fecha, inicio = inicio)).copy(
                        titulo = titulo.trim(),
                        tipo = tipo,
                        fecha = fecha,
                        inicio = inicio,
                        fin = fin,
                        lugar = lugar.trim(),
                        nota = nota.trim(),
                        avisoMin = aviso,
                    )
                    val repetidos = (1 until semanas).map { i ->
                        base.copy(id = nuevoId(), fecha = fecha.plusWeeks(i.toLong()))
                    }
                    onGuardar(listOf(base) + repetidos)
                },
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    )
}
