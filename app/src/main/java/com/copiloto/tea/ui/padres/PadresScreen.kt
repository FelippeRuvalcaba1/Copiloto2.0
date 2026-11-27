package com.copiloto.tea.ui.padres

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.copiloto.tea.data.Almacen
import com.copiloto.tea.data.Evento
import com.copiloto.tea.ui.comun.ConfirmarBorrado
import com.copiloto.tea.ui.comun.Pantalla
import com.copiloto.tea.ui.comun.Seccion
import com.copiloto.tea.ui.comun.es
import com.copiloto.tea.ui.comun.hora
import com.copiloto.tea.ui.comun.largo
import com.copiloto.tea.ui.comun.mayuscula
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as EstiloFecha

@Composable
fun PadresScreen(almacen: Almacen) {
    val datos by almacen.datos.collectAsStateWithLifecycle()

    // `remember` y no `rememberSaveable`: al salir de la pestaña se vuelve a cerrar con PIN.
    var abierto by remember { mutableStateOf(false) }

    if (datos.perfil.pinPadres.isNotEmpty() && !abierto) {
        Pantalla(titulo = "Padres") { padding ->
            Candado(pin = datos.perfil.pinPadres, onAbrir = { abierto = true }, modifier = Modifier.padding(padding))
        }
        return
    }

    val hoy = LocalDate.now()
    var mes by rememberSaveable { mutableStateOf(YearMonth.from(hoy)) }
    var dia by rememberSaveable { mutableStateOf(hoy) }

    var editando by remember { mutableStateOf<Evento?>(null) }
    var creando by remember { mutableStateOf(false) }
    var porBorrar by remember { mutableStateOf<Evento?>(null) }
    var ajustes by remember { mutableStateOf(false) }

    val delDia = datos.eventos.filter { it.fecha == dia }.sortedBy { it.inicio }

    Pantalla(
        titulo = "Calendario para padres",
        acciones = {
            IconButton(onClick = { ajustes = true }) { Icon(Icons.Filled.Settings, contentDescription = "Ajustes") }
        },
        boton = {
            ExtendedFloatingActionButton(
                onClick = { creando = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Agregar") },
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(padding),
        ) {
            item {
                Calendario(
                    mes = mes,
                    hoy = hoy,
                    seleccionado = dia,
                    eventos = datos.eventos,
                    onMes = { mes = it },
                    onDia = { dia = it },
                )
            }
            item { Seccion(dia.largo()) }
            if (delDia.isEmpty()) {
                item {
                    Text(
                        "No hay nada este día.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(delDia, key = { it.id }) { e ->
                TarjetaEvento(e, onEditar = { editando = e }, onBorrar = { porBorrar = e })
            }
        }
    }

    if (creando) {
        EditorEvento(
            inicial = null,
            fechaSugerida = dia,
            onGuardar = { lista ->
                almacen.guardarEventos(lista)
                creando = false
            },
            onCancelar = { creando = false },
        )
    }

    editando?.let { e ->
        EditorEvento(
            inicial = e,
            fechaSugerida = e.fecha,
            onGuardar = { lista ->
                almacen.guardarEventos(lista)
                editando = null
            },
            onCancelar = { editando = null },
        )
    }

    porBorrar?.let { e ->
        ConfirmarBorrado(
            que = e.titulo,
            onSi = { almacen.borrarEvento(e.id); porBorrar = null },
            onNo = { porBorrar = null },
        )
    }

    if (ajustes) {
        Ajustes(
            perfil = datos.perfil,
            onGuardar = { nuevo ->
                almacen.actualizarPerfil { nuevo }
                abierto = true // si se acaba de poner PIN, que no lo pida en ese mismo momento
                ajustes = false
            },
            onCerrar = { ajustes = false },
        )
    }
}

@Composable
private fun Candado(pin: String, onAbrir: () -> Unit, modifier: Modifier = Modifier) {
    var escrito by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxSize().padding(32.dp),
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text("Espacio para mamá y papá", style = MaterialTheme.typography.titleLarge)
        Text("Escribe el PIN para entrar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = escrito,
            onValueChange = { v ->
                val limpio = v.filter(Char::isDigit).take(4)
                escrito = limpio
                error = false
                if (limpio.length == 4) {
                    if (limpio == pin) onAbrir() else {
                        error = true
                        escrito = ""
                    }
                }
            },
            singleLine = true,
            isError = error,
            supportingText = { if (error) Text("PIN incorrecto") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.width(180.dp),
        )
    }
}

@Composable
private fun Calendario(
    mes: YearMonth,
    hoy: LocalDate,
    seleccionado: LocalDate,
    eventos: List<Evento>,
    onMes: (YearMonth) -> Unit,
    onDia: (LocalDate) -> Unit,
) {
    val porDia = remember(eventos, mes) {
        eventos.filter { YearMonth.from(it.fecha) == mes }.groupBy { it.fecha }
    }
    // En México la semana del calendario escolar empieza en lunes.
    val hueco = mes.atDay(1).dayOfWeek.value - 1
    val totalDias = mes.lengthOfMonth()
    val semanas = (hueco + totalDias + 6) / 7

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onMes(mes.minusMonths(1)) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior")
                }
                Text(
                    "${mes.month.getDisplayName(EstiloFecha.FULL, es).mayuscula()} ${mes.year}",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clickable {
                        onMes(YearMonth.from(hoy))
                        onDia(hoy)
                    },
                )
                IconButton(onClick = { onMes(mes.plusMonths(1)) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente")
                }
            }
            Row {
                listOf("L", "M", "M", "J", "V", "S", "D").forEach {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            for (semana in 0 until semanas) {
                Row {
                    for (col in 0 until 7) {
                        val n = semana * 7 + col - hueco + 1
                        if (n in 1..totalDias) {
                            val fecha = mes.atDay(n)
                            Dia(
                                numero = n,
                                esHoy = fecha == hoy,
                                elegido = fecha == seleccionado,
                                colores = porDia[fecha].orEmpty().map { Color(it.tipo.color) }.distinct().take(3),
                                onClick = { onDia(fecha) },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Dia(
    numero: Int,
    esHoy: Boolean,
    elegido: Boolean,
    colores: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val esquema = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(CircleShape)
            .then(if (elegido) Modifier.background(esquema.primary) else Modifier)
            .then(if (esHoy && !elegido) Modifier.border(1.5.dp, esquema.primary, CircleShape) else Modifier)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            "$numero",
            color = if (elegido) esquema.onPrimary else esquema.onSurface,
            fontWeight = if (esHoy) FontWeight.Bold else FontWeight.Normal,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(6.dp)) {
            colores.forEach { c ->
                Box(
                    Modifier
                        .size(5.dp)
                        .background(if (elegido) esquema.onPrimary else c, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun TarjetaEvento(e: Evento, onEditar: () -> Unit, onBorrar: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(Color(e.tipo.color))
            )
            Column(Modifier.weight(1f).padding(start = 12.dp, top = 12.dp, bottom = 12.dp)) {
                Text(
                    buildString {
                        append(e.inicio.hora())
                        e.fin?.let { append(" – ").append(it.hora()) }
                        append("  ·  ").append(e.tipo.etiqueta)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(e.titulo, style = MaterialTheme.typography.titleMedium)
                if (e.lugar.isNotBlank()) Text(e.lugar, style = MaterialTheme.typography.bodyMedium)
                if (e.nota.isNotBlank()) {
                    Text(
                        e.nota,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    if (e.avisoMin > 0) "Aviso ${e.avisoMin} min antes" else "Sin aviso",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column {
                IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar ${e.titulo}") }
                IconButton(onClick = onBorrar) { Icon(Icons.Filled.Delete, contentDescription = "Borrar ${e.titulo}") }
            }
        }
    }
}
