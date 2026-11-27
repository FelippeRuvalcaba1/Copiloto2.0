package com.copiloto.tea.ui.rutinas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.copiloto.tea.data.Almacen
import com.copiloto.tea.data.Momento
import com.copiloto.tea.data.Rutina
import com.copiloto.tea.data.paraHoy
import com.copiloto.tea.ui.comun.ConfirmarBorrado
import com.copiloto.tea.ui.comun.EditorPasos
import com.copiloto.tea.ui.comun.Pantalla
import com.copiloto.tea.ui.comun.Seccion
import com.copiloto.tea.ui.comun.armarPasos
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun RutinasScreen(almacen: Almacen) {
    val datos by almacen.datos.collectAsStateWithLifecycle()
    val hoy = LocalDate.now()
    val momentoActual = Momento.de(LocalTime.now())

    var editando by remember { mutableStateOf<Rutina?>(null) }
    var porBorrar by remember { mutableStateOf<Rutina?>(null) }

    val porMomento = datos.rutinas.map { it.paraHoy(hoy) }.groupBy { it.momento }

    Pantalla(
        titulo = "Rutinas",
        boton = {
            ExtendedFloatingActionButton(
                onClick = { editando = Rutina(nombre = "", momento = momentoActual, pasos = emptyList()) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nueva rutina") },
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(padding),
        ) {
            item {
                Text(
                    "Los pasos se desmarcan solos cada día.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Momento.entries.forEach { m ->
                val lista = porMomento[m].orEmpty()
                if (lista.isNotEmpty()) {
                    item(key = "titulo-${m.name}") {
                        Seccion(if (m == momentoActual) "${m.etiqueta} (ahora)" else m.etiqueta)
                    }
                    items(lista, key = { it.id }) { r ->
                        TarjetaRutina(
                            rutina = r,
                            onPaso = { i -> almacen.marcarPasoRutina(r.id, i, hoy) },
                            onEditar = { editando = r },
                            onBorrar = { porBorrar = r },
                        )
                    }
                }
            }
        }
    }

    editando?.let { r ->
        EditorRutina(
            inicial = r,
            onGuardar = { almacen.guardarRutina(it); editando = null },
            onCancelar = { editando = null },
        )
    }

    porBorrar?.let { r ->
        ConfirmarBorrado(
            que = r.nombre,
            onSi = { almacen.borrarRutina(r.id); porBorrar = null },
            onNo = { porBorrar = null },
        )
    }
}

@Composable
private fun TarjetaRutina(rutina: Rutina, onPaso: (Int) -> Unit, onEditar: () -> Unit, onBorrar: () -> Unit) {
    val hechos = rutina.pasos.count { it.hecho }
    val siguiente = rutina.pasos.indexOfFirst { !it.hecho }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(rutina.nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar rutina") }
                IconButton(onClick = onBorrar) { Icon(Icons.Filled.Delete, contentDescription = "Borrar rutina") }
            }
            if (rutina.pasos.isNotEmpty()) {
                LinearProgressIndicator(
                    progress = { hechos / rutina.pasos.size.toFloat() },
                    modifier = Modifier.fillMaxWidth().padding(end = 12.dp),
                )
                Spacer(Modifier.height(6.dp))
            }
            rutina.pasos.forEachIndexed { i, paso ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { onPaso(i) },
                ) {
                    Checkbox(checked = paso.hecho, onCheckedChange = { onPaso(i) })
                    Text(
                        paso.texto,
                        style = if (i == siguiente) MaterialTheme.typography.titleMedium
                        else MaterialTheme.typography.bodyLarge,
                        textDecoration = if (paso.hecho) TextDecoration.LineThrough else null,
                        color = if (paso.hecho) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorRutina(inicial: Rutina, onGuardar: (Rutina) -> Unit, onCancelar: () -> Unit) {
    val esNueva = inicial.nombre.isEmpty()
    var nombre by rememberSaveable { mutableStateOf(inicial.nombre) }
    var momento by remember { mutableStateOf(inicial.momento) }
    var pasos by remember { mutableStateOf(inicial.pasos.map { it.texto }.ifEmpty { listOf("") }) }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(if (esNueva) "Nueva rutina" else "Editar rutina") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre") },
                    placeholder = { Text("Ej. Regresar de la escuela") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                Seccion("¿Cuándo?")
                Row {
                    Momento.entries.forEach { m ->
                        FilterChip(
                            selected = momento == m,
                            onClick = { momento = m },
                            label = { Text(m.etiqueta) },
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                }
                Seccion("Pasos, en orden")
                EditorPasos(pasos) { pasos = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = nombre.isNotBlank(),
                onClick = {
                    onGuardar(inicial.copy(nombre = nombre.trim(), momento = momento, pasos = armarPasos(pasos, inicial.pasos)))
                },
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    )
}
