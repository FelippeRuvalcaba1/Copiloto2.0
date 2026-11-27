package com.copiloto.tea.ui.pausa

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.copiloto.tea.data.Almacen
import com.copiloto.tea.ui.comun.Pantalla
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private class Fase(val texto: String, val segundos: Int, val tamano: Float)

private const val CHICO = 0.45f
private const val GRANDE = 1f

private enum class Ejercicio(
    val titulo: String,
    val descripcion: String,
    val fases: List<Fase>,
    val guiado: Boolean = true,
) {
    FLOR(
        "Oler la flor, soplar la vela",
        "Inhala despacio como si olieras una flor. Suelta el aire como si apagaras una vela.",
        listOf(Fase("Huele la flor", 3, GRANDE), Fase("Sopla la vela", 4, CHICO)),
    ),
    GLOBO(
        "Respiración de globo",
        "La panza se infla como un globo y luego se desinfla poco a poco.",
        listOf(Fase("Infla el globo", 4, GRANDE), Fase("Desinfla despacio", 6, CHICO)),
    ),
    CUADRADO(
        "Respiración cuadrada",
        "Cuatro tiempos para cada lado: inhalar, sostener, exhalar, sostener.",
        listOf(
            Fase("Inhala", 4, GRANDE),
            Fase("Sostén", 4, GRANDE),
            Fase("Exhala", 4, CHICO),
            Fase("Sostén", 4, CHICO),
        ),
    ),
    DESCANSO(
        "Solo descansar",
        "Sin instrucciones. Una pantalla tranquila para estar un rato.",
        listOf(Fase("Descansa", 8, 0.8f), Fase("Descansa", 8, 0.6f)),
        guiado = false,
    ),
}

private sealed interface Estado {
    data object Eligiendo : Estado
    data class Respirando(val ejercicio: Ejercicio, val minutos: Int) : Estado
    data class Terminado(val ejercicio: Ejercicio, val minutos: Int) : Estado
}

@Composable
fun PausaScreen(almacen: Almacen) {
    val datos by almacen.datos.collectAsStateWithLifecycle()
    var estado by remember { mutableStateOf<Estado>(Estado.Eligiendo) }
    var minutos by remember { mutableIntStateOf(2) }

    Pantalla(titulo = "Tomarme una pausa") { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val e = estado) {
                Estado.Eligiendo -> Elegir(
                    minutos = minutos,
                    onMinutos = { minutos = it },
                    onEmpezar = { estado = Estado.Respirando(it, minutos) },
                )

                is Estado.Respirando -> Respirando(
                    ejercicio = e.ejercicio,
                    minutos = e.minutos,
                    vibrar = datos.perfil.vibrarEnPausa,
                    onTerminar = { estado = Estado.Terminado(e.ejercicio, e.minutos) },
                )

                is Estado.Terminado -> ComoMeSiento(
                    onOtraVez = { estado = Estado.Respirando(e.ejercicio, e.minutos) },
                    onListo = {
                        almacen.contarPausa(e.ejercicio.titulo)
                        estado = Estado.Eligiendo
                    },
                )
            }
        }
    }
}

@Composable
private fun Elegir(minutos: Int, onMinutos: (Int) -> Unit, onEmpezar: (Ejercicio) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            "Puedes dejar la app un momento. Aquí no hay prisa.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(16.dp))
        Text("¿Cuánto tiempo?", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 3, 5).forEach { m ->
                FilterChip(selected = minutos == m, onClick = { onMinutos(m) }, label = { Text("$m min") })
            }
        }
        Spacer(Modifier.height(16.dp))
        Ejercicio.entries.forEach { ej ->
            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clickable { onEmpezar(ej) }
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(ej.titulo, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        ej.descripcion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Respirando(ejercicio: Ejercicio, minutos: Int, vibrar: Boolean, onTerminar: () -> Unit) {
    val tamano = remember { Animatable(CHICO) }
    var fase by remember { mutableStateOf(ejercicio.fases.first()) }
    var segundo by remember { mutableIntStateOf(fase.segundos) }
    var restanteMs by remember { mutableLongStateOf(minutos * 60_000L) }

    val haptic = LocalHapticFeedback.current
    val terminar by rememberUpdatedState(onTerminar)
    val vibrarAhora by rememberUpdatedState(vibrar)

    // Que la pantalla no se apague a media respiración.
    val vista = LocalView.current
    DisposableEffect(vista) {
        vista.keepScreenOn = true
        onDispose { vista.keepScreenOn = false }
    }

    LaunchedEffect(ejercicio, minutos) {
        val fin = SystemClock.elapsedRealtime() + minutos * 60_000L
        // Se revisa el tiempo al empezar cada ciclo: si se acaba a la mitad, se termina el ciclo
        // en lugar de cortar la respiración de golpe.
        while (SystemClock.elapsedRealtime() < fin) {
            for (f in ejercicio.fases) {
                fase = f
                if (vibrarAhora && ejercicio.guiado) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                launch { tamano.animateTo(f.tamano, tween(f.segundos * 1000, easing = FastOutSlowInEasing)) }
                for (s in f.segundos downTo 1) {
                    segundo = s
                    restanteMs = (fin - SystemClock.elapsedRealtime()).coerceAtLeast(0)
                    delay(1000)
                }
            }
        }
        terminar()
    }

    val color = MaterialTheme.colorScheme.primaryContainer

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(24.dp),
    ) {
        Text(
            if (ejercicio.guiado) fase.texto else "Descansa. No tienes que hacer nada.",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.heightIn(min = 72.dp),
        )
        Spacer(Modifier.height(24.dp))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(280.dp)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = tamano.value
                        scaleY = tamano.value
                    }
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.45f))
            )
            Box(
                Modifier
                    .fillMaxSize(0.62f)
                    .graphicsLayer {
                        scaleX = tamano.value
                        scaleY = tamano.value
                    }
                    .clip(CircleShape)
                    .background(color)
            )
            if (ejercicio.guiado) {
                Text("$segundo", style = MaterialTheme.typography.displaySmall)
            }
        }
        Spacer(Modifier.height(24.dp))
        val s = (restanteMs / 1000).toInt()
        Text(
            "Quedan %d:%02d".format(s / 60, s % 60),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = onTerminar) { Text("Terminar") }
    }
}

@Composable
private fun ComoMeSiento(onOtraVez: () -> Unit, onListo: () -> Unit) {
    var respuesta by remember { mutableStateOf<String?>(null) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(24.dp),
    ) {
        if (respuesta == null) {
            Text("¿Cómo te sientes ahora?", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(24.dp))
            BotonGrande("Mejor") { respuesta = "mejor" }
            BotonGrande("Igual") { respuesta = "igual" }
            BotonGrande("Necesito más tiempo", onClick = onOtraVez)
        } else {
            Text(
                if (respuesta == "mejor") "Qué bien. Puedes volver cuando quieras."
                else "Está bien sentirse así. Puedes hacer otra pausa o buscar a alguien de confianza.",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onListo, modifier = Modifier.heightIn(min = 56.dp)) { Text("Volver") }
            if (respuesta == "igual") {
                TextButton(onClick = onOtraVez) { Text("Otra pausa") }
            }
        }
    }
}

@Composable
private fun BotonGrande(texto: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .heightIn(min = 60.dp),
    ) {
        Text(texto, style = MaterialTheme.typography.titleMedium)
    }
}
