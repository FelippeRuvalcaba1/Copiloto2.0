package com.copiloto.tea.ui.mas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.copiloto.tea.data.Almacen
import com.copiloto.tea.data.TipoRegistro
import com.copiloto.tea.ui.comun.Pantalla
import com.copiloto.tea.ui.comun.Seccion
import com.copiloto.tea.ui.comun.es
import com.copiloto.tea.ui.comun.hora
import com.copiloto.tea.ui.comun.largo
import com.copiloto.tea.ui.comun.rememberAhora
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/** Una cosa hecha en la semana, ya lista para mostrarse en la lista del día. */
private class Hecho(val fecha: LocalDate, val icono: ImageVector, val texto: String)

private val fmtDiaMes = DateTimeFormatter.ofPattern("d 'de' MMMM", es)

@Composable
fun MiSemanaScreen(almacen: Almacen, onAtras: () -> Unit) {
    val datos by almacen.datos.collectAsStateWithLifecycle()
    val ahora by rememberAhora()
    val hoy = ahora.toLocalDate()

    // La semana va de lunes a domingo, igual que el calendario de padres.
    val lunesActual = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    var lunes by rememberSaveable { mutableStateOf(lunesActual) }
    val domingo = lunes.plusDays(6)
    val dias = List(7) { lunes.plusDays(it.toLong()) }
    fun enLaSemana(f: LocalDate) = !f.isBefore(lunes) && !f.isAfter(domingo)

    val registros = datos.registros.filter { enLaSemana(it.fecha) }
    val tareas = registros.count { it.tipo == TipoRegistro.TAREA }
    val rutinas = registros.count { it.tipo == TipoRegistro.RUTINA }
    val pausas = registros.count { it.tipo == TipoRegistro.PAUSA }

    val eventosSemana = datos.eventos.filter { enLaSemana(it.fecha) }
    // Una actividad del calendario cuenta como hecha cuando ya pasó su hora de fin.
    val eventosHechos = eventosSemana.filter { LocalDateTime.of(it.fecha, it.finEstimado) <= ahora }

    // Cuántas rutinas se podían completar: las rutinas que existen por cada día que ya llegó.
    val diasTranscurridos = dias.count { !it.isAfter(hoy) }
    val rutinasPosibles = datos.rutinas.count { it.pasos.isNotEmpty() } * diasTranscurridos

    val hechos = registros.map { r ->
        when (r.tipo) {
            TipoRegistro.TAREA -> Hecho(r.fecha, Icons.Filled.CheckCircle, "Tarea: ${r.texto}")
            TipoRegistro.RUTINA -> Hecho(r.fecha, Icons.Filled.Refresh, "Rutina completa: ${r.texto}")
            TipoRegistro.PAUSA -> Hecho(r.fecha, Icons.Filled.FavoriteBorder, "Pausa: ${r.texto}")
        }
    } + eventosHechos.sortedBy { it.inicio }.map {
        Hecho(it.fecha, Icons.Filled.DateRange, "${it.titulo} · ${it.inicio.hora()}")
    }
    val porDia = hechos.groupBy { it.fecha }
    val total = hechos.size

    Pantalla(titulo = "Mi semana", onAtras = onAtras) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { lunes = lunes.minusWeeks(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Semana anterior")
                    }
                    Text(
                        textoSemana(lunes, domingo, esActual = lunes == lunesActual),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { lunes = lunes.plusWeeks(1) },
                        enabled = lunes < lunesActual,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Semana siguiente")
                    }
                }
            }

            item {
                Text(
                    when {
                        total == 0 && lunes == lunesActual -> "Todavía no hay nada registrado esta semana. Cada cosa que termines aparecerá aquí."
                        total == 0 -> "No hay nada registrado en esta semana."
                        total == 1 -> "Completaste 1 cosa."
                        else -> "Completaste $total cosas."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Cifra("$tareas", "Tareas terminadas", Modifier.weight(1f))
                        Cifra(
                            "$rutinas",
                            if (rutinasPosibles > 0) "Rutinas completas de $rutinasPosibles" else "Rutinas completas",
                            Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Cifra(
                            "${eventosHechos.size}",
                            "Actividades del calendario de ${eventosSemana.size}",
                            Modifier.weight(1f),
                        )
                        Cifra("$pausas", "Pausas tomadas", Modifier.weight(1f))
                    }
                }
            }

            item { Seccion("Día por día") }
            item {
                BarrasPorDia(
                    dias = dias,
                    cuenta = { d -> porDia[d]?.size ?: 0 },
                    hoy = hoy,
                )
            }

            dias.filter { porDia[it] != null }.forEach { d ->
                item(key = "dia-$d") { Seccion(d.largo()) }
                items(porDia.getValue(d)) { h ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            h.icono,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(h.texto, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun Cifra(numero: String, etiqueta: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = modifier,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(numero, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text(etiqueta, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Siete barras sencillas, una por día. Sin ejes ni decimales: solo cuánto se hizo cada día. */
@Composable
private fun BarrasPorDia(dias: List<LocalDate>, cuenta: (LocalDate) -> Int, hoy: LocalDate) {
    val maximo = dias.maxOf(cuenta).coerceAtLeast(1)
    val alto = 96.dp
    val letras = listOf("L", "M", "M", "J", "V", "S", "D")
    val esquema = MaterialTheme.colorScheme

    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
        dias.forEachIndexed { i, d ->
            val n = cuenta(d)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (n > 0) "$n" else "", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .width(22.dp)
                        .height(if (n == 0) 4.dp else alto * (n / maximo.toFloat()))
                        .background(
                            if (n == 0) esquema.outlineVariant else esquema.primary,
                            RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
                        )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    letras[i],
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (d == hoy) FontWeight.Bold else FontWeight.Normal,
                    color = if (d == hoy) esquema.primary else esquema.onSurfaceVariant,
                )
            }
        }
    }
}

private fun textoSemana(lunes: LocalDate, domingo: LocalDate, esActual: Boolean): String {
    val rango = if (lunes.month == domingo.month) {
        "${lunes.dayOfMonth} al ${domingo.format(fmtDiaMes)}"
    } else {
        "${lunes.format(fmtDiaMes)} al ${domingo.format(fmtDiaMes)}"
    }
    return if (esActual) "Esta semana\n$rango" else rango
}
