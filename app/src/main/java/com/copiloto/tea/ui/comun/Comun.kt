package com.copiloto.tea.ui.comun

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.copiloto.tea.data.Paso
import com.copiloto.tea.data.Tarea
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

val es: Locale = Locale.forLanguageTag("es-MX")

private val fmtDia = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", es)
private val fmtDiaCorto = DateTimeFormatter.ofPattern("EEE d MMM", es)
private val fmtHora = DateTimeFormatter.ofPattern("h:mm a", es)

fun LocalDate.largo(): String = format(fmtDia).mayuscula()
fun LocalDate.corto(): String = format(fmtDiaCorto).mayuscula()
fun LocalTime.hora(): String = format(fmtHora)
fun Tarea.textoHorario(): String? {
    val i = inicio ?: return null
    val f = fin
    return if (f != null) "${i.hora()} a ${f.hora()}" else "A las ${i.hora()}"
}

fun String.mayuscula(): String = replaceFirstChar { it.titlecase(es) }

/** La hora actual, refrescada cada medio minuto. Suficiente para "Ahora / Después". */
@Composable
fun rememberAhora(): State<LocalDateTime> = produceState(LocalDateTime.now()) {
    while (true) {
        delay(30_000)
        value = LocalDateTime.now()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Pantalla(
    titulo: String,
    onAtras: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {},
    boton: @Composable () -> Unit = {},
    contenido: @Composable (PaddingValues) -> Unit,
) {
    // Los insets de abajo ya los maneja la barra de navegación de afuera.
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = {
                    if (onAtras != null) {
                        IconButton(onClick = onAtras) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                        }
                    }
                },
                actions = acciones,
            )
        },
        floatingActionButton = boton,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        content = contenido,
    )
}

@Composable
fun EditorPasos(pasos: List<String>, onCambio: (List<String>) -> Unit) {
    Column {
        pasos.forEachIndexed { i, texto ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                Text("${i + 1}.", modifier = Modifier.width(28.dp))
                OutlinedTextField(
                    value = texto,
                    onValueChange = { nuevo -> onCambio(pasos.toMutableList().also { it[i] = nuevo }) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onCambio(pasos.filterIndexed { j, _ -> j != i }) }) {
                    Icon(Icons.Filled.Close, contentDescription = "Quitar paso ${i + 1}")
                }
            }
        }
        TextButton(onClick = { onCambio(pasos + "") }) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Agregar paso")
        }
    }
}

/**
 * Convierte los textos del editor en pasos. Si un paso no cambió de texto ni de lugar,
 * conserva si ya estaba hecho; así editar una tarea no borra el avance.
 */
fun armarPasos(textos: List<String>, anteriores: List<Paso>): List<Paso> =
    textos.map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapIndexed { i, t -> Paso(t, hecho = anteriores.getOrNull(i)?.takeIf { it.texto == t }?.hecho ?: false) }

@Composable
fun ConfirmarBorrado(que: String, onSi: () -> Unit, onNo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNo,
        title = { Text("¿Borrar?") },
        text = { Text("Se va a borrar \"$que\". Esto no se puede deshacer.") },
        confirmButton = { TextButton(onClick = onSi) { Text("Borrar") } },
        dismissButton = { TextButton(onClick = onNo) { Text("Cancelar") } },
    )
}

@Composable
fun Seccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
    )
}

/** Una hora grande con un botón para cambiarla. Se usa en la bienvenida y en Configuración. */
@Composable
fun CampoHora(etiqueta: String, hora: LocalTime, onCambio: (LocalTime) -> Unit) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(etiqueta, style = MaterialTheme.typography.labelLarge)
            Text(hora.hora(), style = MaterialTheme.typography.headlineSmall)
        }
        OutlinedButton(onClick = { elegirHora(context, hora, onCambio) }) { Text("Cambiar") }
    }
}

/** Solo números, máximo 3 cifras. Vacío o de 1 a 120 se considera válido. */
fun limpiarEdad(texto: String): String = texto.filter(Char::isDigit).take(3)

fun edadValida(texto: String): Boolean = texto.toIntOrNull()?.let { it in 1..120 } == true

// Los selectores nativos de Android: conocidos, accesibles y se ven bien en Samsung.

fun elegirFecha(context: Context, inicial: LocalDate, onElegir: (LocalDate) -> Unit) {
    DatePickerDialog(
        context,
        { _, anio, mes, dia -> onElegir(LocalDate.of(anio, mes + 1, dia)) },
        inicial.year, inicial.monthValue - 1, inicial.dayOfMonth,
    ).show()
}

fun elegirHora(context: Context, inicial: LocalTime, onElegir: (LocalTime) -> Unit) {
    TimePickerDialog(
        context,
        { _, h, m -> onElegir(LocalTime.of(h, m)) },
        inicial.hour, inicial.minute, false,
    ).show()
}
