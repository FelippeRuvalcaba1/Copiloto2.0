package com.copiloto.tea.data

import android.content.Context
import android.util.Log
import com.copiloto.tea.avisos.Avisos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.concurrent.Executors

/**
 * Todo vive en un solo archivo JSON dentro de la app. Para una sola persona es más que
 * suficiente y se puede respaldar o migrar fácilmente si después se agrega sincronización.
 */
class Almacen(private val context: Context) {

    private val archivo = File(context.filesDir, "copiloto.json")

    // Un solo hilo para escribir: así nunca se pisan dos guardados.
    private val disco = CoroutineScope(
        SupervisorJob() + Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    )

    private val _datos = MutableStateFlow(leer())
    val datos: StateFlow<Datos> = _datos.asStateFlow()

    // ---- Tareas

    fun guardarTarea(tarea: Tarea) {
        cambiar { d ->
            val antes = d.tareas.firstOrNull { it.id == tarea.id }
            d.copy(tareas = d.tareas.poner(tarea) { it.id == tarea.id }).registrarTarea(antes, tarea)
        }
        Avisos.programar(context, tarea)
    }

    fun borrarTarea(id: String) {
        cambiar { it.copy(tareas = it.tareas.filterNot { t -> t.id == id }) }
        Avisos.cancelarTarea(context, id)
    }

    fun marcarPasoTarea(id: String, indice: Int) = cambiarTarea(id) { t ->
        val pasos = t.pasos.alternar(indice)
        t.copy(pasos = pasos, terminada = pasos.isNotEmpty() && pasos.all { it.hecho })
    }

    fun marcarTerminada(id: String, terminada: Boolean) = cambiarTarea(id) { t ->
        t.copy(terminada = terminada, pasos = if (terminada) t.pasos.map { it.copy(hecho = true) } else t.pasos)
    }

    private fun cambiarTarea(id: String, f: (Tarea) -> Tarea) {
        cambiar { d ->
            val antes = d.tareas.firstOrNull { it.id == id } ?: return@cambiar d
            val despues = f(antes)
            d.copy(tareas = d.tareas.map { if (it.id == id) despues else it }).registrarTarea(antes, despues)
        }
        // Una tarea terminada ya no avisa; si se regresa a pendiente, vuelve a avisar.
        _datos.value.tareas.firstOrNull { it.id == id }?.let { Avisos.programar(context, it) }
    }

    // ---- Rutinas

    fun guardarRutina(rutina: Rutina) = cambiar { it.copy(rutinas = it.rutinas.poner(rutina) { r -> r.id == rutina.id }) }

    fun borrarRutina(id: String) = cambiar { it.copy(rutinas = it.rutinas.filterNot { r -> r.id == id }) }

    fun marcarPasoRutina(id: String, indice: Int, hoy: LocalDate = LocalDate.now()) = cambiar { d ->
        val antes = d.rutinas.firstOrNull { it.id == id }?.paraHoy(hoy) ?: return@cambiar d
        val despues = antes.copy(pasos = antes.pasos.alternar(indice))
        val registros = when {
            despues.completa && !antes.completa ->
                d.registros + Registro(hoy, TipoRegistro.RUTINA, id, despues.nombre)
            !despues.completa && antes.completa ->
                d.registros.filterNot { it.tipo == TipoRegistro.RUTINA && it.refId == id && it.fecha == hoy }
            else -> d.registros
        }
        d.copy(rutinas = d.rutinas.map { if (it.id == id) despues else it }, registros = registros)
    }

    // ---- Calendario de padres

    fun guardarEventos(eventos: List<Evento>) {
        cambiar { d ->
            var lista = d.eventos
            eventos.forEach { e -> lista = lista.poner(e) { it.id == e.id } }
            d.copy(eventos = lista)
        }
        eventos.forEach { Avisos.programar(context, it) }
    }

    fun borrarEvento(id: String) {
        cambiar { it.copy(eventos = it.eventos.filterNot { e -> e.id == id }) }
        Avisos.cancelarEvento(context, id)
    }

    // ---- Perfil

    fun actualizarPerfil(f: (Perfil) -> Perfil) = cambiar { it.copy(perfil = f(it.perfil)) }

    fun contarPausa(ejercicio: String) = cambiar { d ->
        d.copy(
            perfil = d.perfil.copy(pausasTomadas = d.perfil.pausasTomadas + 1),
            registros = d.registros + Registro(LocalDate.now(), TipoRegistro.PAUSA, "", ejercicio),
        )
    }

    // ---- Disco

    private fun cambiar(f: (Datos) -> Datos) {
        _datos.updateAndGet(f)
        disco.launch { escribir(_datos.value) }
    }

    private fun leer(): Datos {
        if (!archivo.exists()) return Datos(rutinas = rutinasDeEjemplo())
        return try {
            val datos = datosDesdeJson(JSONObject(archivo.readText()))
            // Un año de historial es suficiente; así el archivo no crece para siempre.
            val limite = LocalDate.now().minusYears(1)
            datos.copy(registros = datos.registros.filter { it.fecha.isAfter(limite) })
        } catch (e: JSONException) {
            // Mejor no perder el archivo dañado: lo dejamos a un lado por si hay que revisarlo.
            Log.e(TAG, "No se pudo leer copiloto.json, se respalda y se empieza de cero", e)
            archivo.renameTo(File(context.filesDir, "copiloto.danado.json"))
            Datos(rutinas = rutinasDeEjemplo())
        }
    }

    private fun escribir(datos: Datos) {
        val temporal = File(context.filesDir, "copiloto.json.tmp")
        temporal.writeText(datos.aJson().toString())
        if (!temporal.renameTo(archivo)) {
            archivo.delete()
            temporal.renameTo(archivo)
        }
    }

    private companion object {
        const val TAG = "Almacen"
    }
}

/** Si la tarea se acaba de terminar, queda en el registro; si se desmarca, se quita. */
private fun Datos.registrarTarea(antes: Tarea?, despues: Tarea): Datos {
    val yaEstaba = antes?.terminada == true
    return when {
        despues.terminada && !yaEstaba ->
            copy(registros = registros + Registro(LocalDate.now(), TipoRegistro.TAREA, despues.id, despues.titulo))
        !despues.terminada && yaEstaba ->
            copy(registros = registros.filterNot { it.tipo == TipoRegistro.TAREA && it.refId == despues.id })
        else -> this
    }
}

private inline fun <T> List<T>.poner(nuevo: T, esElMismo: (T) -> Boolean): List<T> =
    if (any(esElMismo)) map { if (esElMismo(it)) nuevo else it } else this + nuevo

private fun List<Paso>.alternar(indice: Int): List<Paso> =
    mapIndexed { i, p -> if (i == indice) p.copy(hecho = !p.hecho) else p }
