package com.copiloto.tea.ui.midia

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.copiloto.tea.data.Almacen
import com.copiloto.tea.data.Evento
import com.copiloto.tea.data.Momento
import com.copiloto.tea.data.Rutina
import com.copiloto.tea.data.horasQueOcupa
import com.copiloto.tea.data.paraHoy
import com.copiloto.tea.ui.comun.Pantalla
import com.copiloto.tea.ui.comun.Seccion
import com.copiloto.tea.ui.comun.hora
import com.copiloto.tea.ui.comun.largo
import com.copiloto.tea.ui.comun.rememberAhora
import com.copiloto.tea.ui.comun.textoHorario
import java.time.Duration
import java.time.LocalTime

@Composable
fun MiDiaScreen(
    almacen: Almacen,
    irAPausa: () -> Unit,
    irATareas: () -> Unit,
    irARutinas: () -> Unit,
) {
    val datos by almacen.datos.collectAsStateWithLifecycle()
    val ahora by rememberAhora()
    val hoy = ahora.toLocalDate()
    val hora = ahora.toLocalTime()

    val eventosHoy = datos.eventos.filter { it.fecha == hoy }.sortedBy { it.inicio }
    val actual = eventosHoy.lastOrNull { it.inicio <= hora && it.finEstimado > hora }
    val siguiente = eventosHoy.firstOrNull { it.inicio > hora }

    val momento = Momento.de(hora)
    val rutina = datos.rutinas.firstOrNull { it.momento == momento }?.paraHoy(hoy)

    val tareas = datos.tareas
        .filter { !it.terminada && (it.fecha == null || it.fecha <= hoy) }
        .sortedBy { it.fecha ?: hoy }

    val nombre = datos.perfil.nombre.trim()

    // Las tareas de hoy que tienen hora también entran al horario, junto al calendario.
    val tareasConHora = datos.tareas
        .filter { !it.terminada && it.fecha == hoy }
        .mapNotNull { t ->
            val inicio = t.inicio ?: return@mapNotNull null
            Evento(
                id = "tarea-${t.id}",
                titulo = "Tarea: ${t.titulo}",
                fecha = hoy,
                inicio = inicio,
                fin = t.fin,
                lugar = t.lugar,
                nota = if (t.llevar.isNotBlank()) "Llevar: ${t.llevar}" else "",
                avisoMin = 0,
            )
        }
    val enHorario = (eventosHoy + tareasConHora).sortedBy { it.inicio }

    // Horario visible: de la hora en que se despierta a la hora en que se duerme
    // (lo que se contestó en la bienvenida), o más si hay actividades fuera de ese rango.
    val despierta = datos.perfil.despierta.hour
    val duerme = datos.perfil.duerme.let { if (it <= datos.perfil.despierta) 23 else it.hour }
    val primeraHora = minOf(despierta, enHorario.minOfOrNull { it.inicio.hour } ?: despierta)
    val ultimaHora = maxOf(duerme, enHorario.maxOfOrNull { it.horasQueOcupa().last } ?: duerme)
    val horaActual = hora.hour
    val horasPasadas = (primeraHora until horaActual.coerceIn(primeraHora, ultimaHora + 1)).toList()
    val horasPorVenir = (maxOf(primeraHora, horaActual)..ultimaHora).toList()
    var verPasadas by rememberSaveable { mutableStateOf(false) }

    Pantalla(titulo = "Mi día") { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding),
        ) {
            item {
                Text(
                    if (nombre.isEmpty()) hoy.largo() else "Hola, $nombre · ${hoy.largo()}",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            item {
                AhoraDespues(
                    actual = actual,
                    siguiente = siguiente,
                    minutosParaSiguiente = siguiente?.let { Duration.between(hora, it.inicio).toMinutes() },
                )
            }

            if (rutina != null && rutina.pasos.isNotEmpty()) {
                item {
                    TarjetaRutina(
                        rutina = rutina,
                        onListo = { i -> almacen.marcarPasoRutina(rutina.id, i, hoy) },
                        onVerTodo = irARutinas,
                    )
                }
            }

            item { Seccion("Hora por hora") }
            // Las horas que ya pasaron se esconden para no llenar la pantalla; se pueden abrir.
            if (horasPasadas.isNotEmpty()) {
                item {
                    TextButton(onClick = { verPasadas = !verPasadas }) {
                        Text(
                            if (verPasadas) "Ocultar las horas que ya pasaron"
                            else "Ver las horas que ya pasaron (${LocalTime.of(horasPasadas.first(), 0).hora()} a ${LocalTime.of(horasPasadas.last(), 0).hora()})"
                        )
                    }
                }
                if (verPasadas) {
                    items(horasPasadas, key = { "h$it" }) { h ->
                        FilaHora(h, enHorario, esAhora = false, yaPaso = true)
                    }
                }
            }
            if (horasPorVenir.isEmpty()) {
                item {
                    Text(
                        "Por hoy ya no hay más horas en el horario. Mañana empieza otra vez.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(horasPorVenir, key = { "h$it" }) { h ->
                FilaHora(h, enHorario, esAhora = h == horaActual, yaPaso = false)
            }

            item { Seccion("Pendientes") }
            if (tareas.isEmpty()) {
                item {
                    Text(
                        "No hay pendientes para hoy.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(tareas.take(4), key = { it.id }) { t ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = irATareas),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(t.titulo, style = MaterialTheme.typography.titleMedium)
                            t.textoHorario()?.let {
                                Text(
                                    if (t.lugar.isNotBlank()) "$it · ${t.lugar}" else it,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            val paso = t.siguientePaso
                            if (paso != null) {
                                Text(
                                    "Siguiente paso: ${paso.texto}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (t.fecha != null && t.fecha < hoy) {
                                Text(
                                    "Se quedó pendiente de otro día",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                    }
                }
                if (tareas.size > 4) {
                    item {
                        TextButton(onClick = irATareas) { Text("Ver las ${tareas.size} tareas") }
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = irAPausa,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                ) {
                    Icon(Icons.Filled.FavoriteBorder, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Tomarme una pausa", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/**
 * Lo más importante de la pantalla: qué está pasando y qué sigue. Saber qué viene
 * después ayuda a prepararse para el cambio de actividad.
 */
@Composable
private fun AhoraDespues(actual: Evento?, siguiente: Evento?, minutosParaSiguiente: Long?) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.weight(1f).heightIn(min = 120.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Ahora", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    actual?.titulo ?: "Tiempo libre",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                actual?.let {
                    Text("Hasta las ${it.finEstimado.hora()}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.weight(1f).heightIn(min = 120.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Después", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                if (siguiente == null) {
                    Text("Nada más en el calendario", style = MaterialTheme.typography.titleMedium)
                } else {
                    Text(
                        siguiente.titulo,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (minutosParaSiguiente != null && minutosParaSiguiente <= 60) "En $minutosParaSiguiente min"
                        else "A las ${siguiente.inicio.hora()}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (siguiente.nota.isNotBlank()) {
                        Text(
                            siguiente.nota,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaRutina(rutina: Rutina, onListo: (Int) -> Unit, onVerTodo: () -> Unit) {
    val indice = rutina.pasos.indexOfFirst { !it.hecho }
    val hechos = rutina.pasos.count { it.hecho }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    rutina.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text("$hechos de ${rutina.pasos.size}", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { hechos / rutina.pasos.size.toFloat() },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            if (indice == -1) {
                Text("Rutina completa. Buen trabajo.", style = MaterialTheme.typography.bodyLarge)
            } else {
                Text("Ahora toca:", style = MaterialTheme.typography.labelLarge)
                Text(rutina.pasos[indice].texto, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { onListo(indice) }) { Text("Listo") }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onVerTodo) { Text("Ver toda la rutina") }
                }
            }
        }
    }
}

/**
 * Una fila por hora. Si una actividad dura varias horas, aparece completa en la hora en que
 * empieza y en las siguientes solo como "Sigue: ...", para que se vea que esa hora está ocupada.
 */
@Composable
private fun FilaHora(hora: Int, eventosHoy: List<Evento>, esAhora: Boolean, yaPaso: Boolean) {
    val empiezan = eventosHoy.filter { it.inicio.hour == hora }
    val siguen = eventosHoy.filter { it.inicio.hour < hora && hora in it.horasQueOcupa() }
    val esquema = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (yaPaso) 0.5f else 1f)
            .background(
                if (esAhora) esquema.primaryContainer else Color.Transparent,
                RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Column(Modifier.width(88.dp)) {
            Text(
                LocalTime.of(hora, 0).hora(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (esAhora) FontWeight.Bold else FontWeight.Normal,
            )
            if (esAhora) {
                Text("Ahora", style = MaterialTheme.typography.labelMedium, color = esquema.primary)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (empiezan.isEmpty() && siguen.isEmpty()) {
                Text("Libre", style = MaterialTheme.typography.bodyMedium, color = esquema.onSurfaceVariant)
            }
            siguen.forEach {
                Text(
                    "Sigue: ${it.titulo}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = esquema.onSurfaceVariant,
                )
            }
            empiezan.forEach { BloqueEvento(it) }
        }
    }
}

@Composable
private fun BloqueEvento(e: Evento) {
    Row(Modifier.height(IntrinsicSize.Min)) {
        Box(
            Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(Color(e.tipo.color), RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(e.titulo, style = MaterialTheme.typography.titleMedium)
            Text(
                "${e.inicio.hora()} a ${e.finEstimado.hora()}" + if (e.lugar.isNotBlank()) " · ${e.lugar}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (e.nota.isNotBlank()) {
                Text(e.nota, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
