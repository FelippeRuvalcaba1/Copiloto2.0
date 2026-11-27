package com.copiloto.tea.ui.tareas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.copiloto.tea.data.Almacen
import com.copiloto.tea.data.Tarea
import com.copiloto.tea.ui.comun.ConfirmarBorrado
import com.copiloto.tea.ui.comun.EditorPasos
import com.copiloto.tea.ui.comun.Pantalla
import com.copiloto.tea.ui.comun.Seccion
import com.copiloto.tea.ui.comun.armarPasos
import com.copiloto.tea.ui.comun.corto
import com.copiloto.tea.ui.comun.elegirFecha
import com.copiloto.tea.ui.comun.elegirHora
import com.copiloto.tea.ui.comun.hora
import com.copiloto.tea.ui.comun.textoHorario
import com.copiloto.tea.ui.comun.largo
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun TareasScreen(almacen: Almacen) {
    val datos by almacen.datos.collectAsStateWithLifecycle()
    val hoy = LocalDate.now()

    // null = cerrado, Tarea con titulo vacío = nueva
    var editando by remember { mutableStateOf<Tarea?>(null) }
    var porBorrar by remember { mutableStateOf<Tarea?>(null) }
    var enFoco by rememberSaveable { mutableStateOf<String?>(null) }
    var verTerminadas by rememberSaveable { mutableStateOf(false) }

    val pendientes = datos.tareas.filter { !it.terminada }
        .sortedWith(compareBy({ it.fecha ?: LocalDate.MAX }, { it.inicio ?: LocalTime.MAX }))
    val terminadas = datos.tareas.filter { it.terminada }

    Pantalla(
        titulo = "Tareas",
        boton = {
            ExtendedFloatingActionButton(
                onClick = { editando = Tarea(titulo = "") },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nueva tarea") },
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(padding),
        ) {
            if (pendientes.isEmpty()) {
                item {
                    Text(
                        "No hay tareas pendientes. Para agregar una, toca \"Nueva tarea\".",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
            items(pendientes, key = { it.id }) { t ->
                TarjetaTarea(
                    tarea = t,
                    hoy = hoy,
                    onPaso = { i -> almacen.marcarPasoTarea(t.id, i) },
                    onTerminar = { almacen.marcarTerminada(t.id, true) },
                    onEmpezar = { enFoco = t.id },
                    onEditar = { editando = t },
                    onBorrar = { porBorrar = t },
                )
            }

            if (terminadas.isNotEmpty()) {
                item {
                    TextButton(onClick = { verTerminadas = !verTerminadas }) {
                        Text("Terminadas (${terminadas.size})")
                        Icon(
                            if (verTerminadas) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                        )
                    }
                }
                if (verTerminadas) {
                    items(terminadas, key = { it.id }) { t ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = true, onCheckedChange = { almacen.marcarTerminada(t.id, false) })
                            Text(
                                t.titulo,
                                textDecoration = TextDecoration.LineThrough,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { porBorrar = t }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Borrar ${t.titulo}")
                            }
                        }
                    }
                }
            }
        }
    }

    editando?.let { t ->
        EditorTarea(
            inicial = t,
            onGuardar = { almacen.guardarTarea(it); editando = null },
            onCancelar = { editando = null },
        )
    }

    porBorrar?.let { t ->
        ConfirmarBorrado(
            que = t.titulo,
            onSi = { almacen.borrarTarea(t.id); porBorrar = null },
            onNo = { porBorrar = null },
        )
    }

    val tareaEnFoco = enFoco?.let { id -> datos.tareas.firstOrNull { it.id == id } }
    if (tareaEnFoco != null) {
        UnPasoALaVez(
            tarea = tareaEnFoco,
            onListo = { i -> almacen.marcarPasoTarea(tareaEnFoco.id, i) },
            onSalir = { enFoco = null },
        )
    }
}

@Composable
private fun TarjetaTarea(
    tarea: Tarea,
    hoy: LocalDate,
    onPaso: (Int) -> Unit,
    onTerminar: () -> Unit,
    onEmpezar: () -> Unit,
    onEditar: () -> Unit,
    onBorrar: () -> Unit,
) {
    var abierta by rememberSaveable(tarea.id) { mutableStateOf(false) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.clickable { abierta = !abierta }.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tarea.titulo, style = MaterialTheme.typography.titleMedium)
                    tarea.fecha?.let { f ->
                        val atrasada = f < hoy
                        Text(
                            when {
                                f == hoy -> "Hoy"
                                atrasada -> "Pendiente desde ${f.corto()}"
                                else -> f.corto()
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (atrasada) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    tarea.textoHorario()?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Icon(
                    if (abierta) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (abierta) "Cerrar" else "Ver pasos",
                )
            }

            if (tarea.pasos.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(progress = { tarea.progreso }, modifier = Modifier.fillMaxWidth())
                if (!abierta) {
                    tarea.siguientePaso?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Siguiente: ${it.texto}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (abierta) {
                Spacer(Modifier.height(8.dp))
                DetallesTarea(tarea)
                tarea.pasos.forEachIndexed { i, paso ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { onPaso(i) },
                    ) {
                        Checkbox(checked = paso.hecho, onCheckedChange = { onPaso(i) })
                        Text(
                            paso.texto,
                            textDecoration = if (paso.hecho) TextDecoration.LineThrough else null,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (tarea.pasos.isNotEmpty()) {
                        Button(onClick = onEmpezar) { Text("Un paso a la vez") }
                    } else {
                        Button(onClick = onTerminar) { Text("Ya la terminé") }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar") }
                    IconButton(onClick = onBorrar) { Icon(Icons.Filled.Delete, contentDescription = "Borrar") }
                }
            }
        }
    }
}

/**
 * Pantalla completa con un solo paso a la vista. Ver la lista entera de golpe puede ser
 * abrumador; aquí solo existe lo que toca hacer ahora.
 */
@Composable
private fun UnPasoALaVez(tarea: Tarea, onListo: (Int) -> Unit, onSalir: () -> Unit) {
    val indice = tarea.pasos.indexOfFirst { !it.hecho }

    Dialog(onDismissRequest = onSalir, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(32.dp),
            ) {
                Text(tarea.titulo, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                val donde = listOfNotNull(tarea.textoHorario(), tarea.lugar.takeIf { it.isNotBlank() })
                if (donde.isNotEmpty()) {
                    Text(
                        donde.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(32.dp))

                if (indice == -1) {
                    Text("Terminaste todos los pasos.", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(32.dp))
                    Button(onClick = onSalir, modifier = Modifier.heightIn(min = 56.dp)) { Text("Cerrar") }
                } else {
                    Text(
                        "Paso ${indice + 1} de ${tarea.pasos.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        tarea.pasos[indice].texto,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(40.dp))
                    Button(
                        onClick = { onListo(indice) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                    ) {
                        Text("Listo", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = onSalir) { Text("Salir por ahora") }
                }
            }
        }
    }
}

/** Las respuestas que se llenaron al crear la tarea. Las preguntas vacías no se muestran. */
@Composable
private fun DetallesTarea(tarea: Tarea) {
    val filas = listOf(
        "¿Dónde es?" to tarea.lugar,
        "¿Qué tengo que llevar?" to tarea.llevar,
        "¿Qué va a pasar?" to tarea.queVaAPasar,
        "¿Con quién voy a ir?" to tarea.conQuien,
    ).filter { it.second.isNotBlank() }
    if (filas.isEmpty()) return

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        filas.forEach { (pregunta, respuesta) ->
            Column {
                Text(
                    pregunta,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(respuesta, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun EditorTarea(inicial: Tarea, onGuardar: (Tarea) -> Unit, onCancelar: () -> Unit) {
    val context = LocalContext.current
    val esNueva = inicial.titulo.isEmpty()
    var titulo by rememberSaveable { mutableStateOf(inicial.titulo) }
    var fecha by remember { mutableStateOf(inicial.fecha ?: if (esNueva) LocalDate.now() else null) }
    var inicio by remember { mutableStateOf(inicial.inicio) }
    var fin by remember { mutableStateOf(inicial.fin) }
    var lugar by rememberSaveable { mutableStateOf(inicial.lugar) }
    var llevar by rememberSaveable { mutableStateOf(inicial.llevar) }
    var queVaAPasar by rememberSaveable { mutableStateOf(inicial.queVaAPasar) }
    var conQuien by rememberSaveable { mutableStateOf(inicial.conQuien) }
    var pasos by remember { mutableStateOf(inicial.pasos.map { it.texto }.ifEmpty { listOf("") }) }

    val i = inicio
    val f = fin
    val horasMal = i != null && f != null && f <= i

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(if (esNueva) "Nueva tarea" else "Editar tarea") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text("¿Qué hay que hacer?") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(fecha?.largo() ?: "Sin fecha", modifier = Modifier.weight(1f))
                    TextButton(onClick = { elegirFecha(context, fecha ?: LocalDate.now()) { fecha = it } }) {
                        Text("Cambiar")
                    }
                    if (fecha != null) TextButton(onClick = { fecha = null }) { Text("Quitar") }
                }

                Seccion("Horario")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { elegirHora(context, i ?: siguienteHoraEnPunto()) { inicio = it } },
                        modifier = Modifier.weight(1f),
                    ) { Text(i?.let { "Empieza ${it.hora()}" } ?: "Hora de inicio") }
                    OutlinedButton(
                        onClick = { elegirHora(context, f ?: (i ?: siguienteHoraEnPunto()).plusHours(1)) { fin = it } },
                        enabled = i != null,
                        modifier = Modifier.weight(1f),
                    ) { Text(f?.let { "Termina ${it.hora()}" } ?: "Hora de fin") }
                }
                if (i != null) {
                    TextButton(onClick = { inicio = null; fin = null }) { Text("Quitar horario") }
                }
                if (horasMal) {
                    Text(
                        "La hora de fin tiene que ser después de la de inicio.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Seccion("Antes de empezar (opcional)")
                CampoDetalle("¿Dónde es?", "Ej. En el salón de música", lugar) { lugar = it }
                CampoDetalle("¿Qué tengo que llevar?", "Ej. La flauta y el cuaderno", llevar) { llevar = it }
                CampoDetalle("¿Qué va a pasar?", "Ej. Vamos a ensayar la canción para el festival", queVaAPasar) { queVaAPasar = it }
                CampoDetalle("¿Con quién voy a ir?", "Ej. Con mamá", conQuien) { conQuien = it }

                Seccion("Pasos pequeños")
                Text(
                    "Divide la tarea en pasos cortos que se puedan hacer uno por uno.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                EditorPasos(pasos) { pasos = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = titulo.isNotBlank() && !horasMal,
                onClick = {
                    val nuevosPasos = armarPasos(pasos, inicial.pasos)
                    onGuardar(
                        inicial.copy(
                            titulo = titulo.trim(),
                            fecha = fecha,
                            pasos = nuevosPasos,
                            terminada = nuevosPasos.isNotEmpty() && nuevosPasos.all { it.hecho },
                            inicio = inicio,
                            fin = if (inicio == null) null else fin,
                            lugar = lugar.trim(),
                            llevar = llevar.trim(),
                            queVaAPasar = queVaAPasar.trim(),
                            conQuien = conQuien.trim(),
                        )
                    )
                },
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    )
}

@Composable
private fun CampoDetalle(pregunta: String, ejemplo: String, valor: String, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(pregunta) },
        placeholder = { Text(ejemplo) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    )
}

private fun siguienteHoraEnPunto(): LocalTime =
    LocalTime.now().withMinute(0).withSecond(0).withNano(0).plusHours(1)
