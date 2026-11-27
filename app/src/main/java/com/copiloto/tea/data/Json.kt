package com.copiloto.tea.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

// Serialización a mano con org.json. Son pocos modelos y así no dependemos de plugins extra.

private const val VERSION = 1

internal fun Datos.aJson(): JSONObject = JSONObject()
    .put("version", VERSION)
    .put("perfil", perfil.aJson())
    .put("tareas", JSONArray(tareas.map { it.aJson() }))
    .put("rutinas", JSONArray(rutinas.map { it.aJson() }))
    .put("eventos", JSONArray(eventos.map { it.aJson() }))
    .put("registros", JSONArray(registros.map { it.aJson() }))

internal fun datosDesdeJson(o: JSONObject) = Datos(
    perfil = o.optJSONObject("perfil")?.let(::perfilDesdeJson) ?: Perfil(),
    tareas = o.optJSONArray("tareas").lista(::tareaDesdeJson),
    rutinas = o.optJSONArray("rutinas").lista(::rutinaDesdeJson),
    eventos = o.optJSONArray("eventos").lista(::eventoDesdeJson),
    registros = o.optJSONArray("registros").lista(::registroDesdeJson),
)

private fun Registro.aJson() = JSONObject()
    .put("fecha", fecha.toString())
    .put("tipo", tipo.name)
    .put("refId", refId)
    .put("texto", texto)

private fun registroDesdeJson(o: JSONObject) = Registro(
    fecha = LocalDate.parse(o.getString("fecha")),
    tipo = enumO(o.optString("tipo"), TipoRegistro.TAREA),
    refId = o.optString("refId"),
    texto = o.optString("texto"),
)

private fun Paso.aJson() = JSONObject().put("texto", texto).put("hecho", hecho)

private fun pasosDesdeJson(a: JSONArray?) = a.lista { Paso(it.getString("texto"), it.optBoolean("hecho")) }

private fun Tarea.aJson() = JSONObject()
    .put("id", id)
    .put("titulo", titulo)
    .put("fecha", fecha?.toString())
    .put("pasos", JSONArray(pasos.map { it.aJson() }))
    .put("terminada", terminada)
    .put("inicio", inicio?.toString())
    .put("fin", fin?.toString())
    .put("lugar", lugar)
    .put("llevar", llevar)
    .put("queVaAPasar", queVaAPasar)
    .put("conQuien", conQuien)

private fun tareaDesdeJson(o: JSONObject) = Tarea(
    id = o.getString("id"),
    titulo = o.getString("titulo"),
    fecha = o.fechaOpcional("fecha"),
    pasos = pasosDesdeJson(o.optJSONArray("pasos")),
    terminada = o.optBoolean("terminada"),
    inicio = o.horaOpcional("inicio"),
    fin = o.horaOpcional("fin"),
    lugar = o.optString("lugar"),
    llevar = o.optString("llevar"),
    queVaAPasar = o.optString("queVaAPasar"),
    conQuien = o.optString("conQuien"),
)

private fun Rutina.aJson() = JSONObject()
    .put("id", id)
    .put("nombre", nombre)
    .put("momento", momento.name)
    .put("pasos", JSONArray(pasos.map { it.aJson() }))
    .put("dia", dia?.toString())

private fun rutinaDesdeJson(o: JSONObject) = Rutina(
    id = o.getString("id"),
    nombre = o.getString("nombre"),
    momento = enumO(o.optString("momento"), Momento.MANANA),
    pasos = pasosDesdeJson(o.optJSONArray("pasos")),
    dia = o.fechaOpcional("dia"),
)

private fun Evento.aJson() = JSONObject()
    .put("id", id)
    .put("titulo", titulo)
    .put("fecha", fecha.toString())
    .put("inicio", inicio.toString())
    .put("fin", fin?.toString())
    .put("tipo", tipo.name)
    .put("lugar", lugar)
    .put("nota", nota)
    .put("avisoMin", avisoMin)

private fun eventoDesdeJson(o: JSONObject) = Evento(
    id = o.getString("id"),
    titulo = o.getString("titulo"),
    fecha = LocalDate.parse(o.getString("fecha")),
    inicio = LocalTime.parse(o.getString("inicio")),
    fin = o.horaOpcional("fin"),
    tipo = enumO(o.optString("tipo"), TipoEvento.OTRO),
    lugar = o.optString("lugar"),
    nota = o.optString("nota"),
    avisoMin = o.optInt("avisoMin", 15),
)

private fun Perfil.aJson() = JSONObject()
    .put("nombre", nombre)
    .put("edad", edad)
    .put("despierta", despierta.toString())
    .put("duerme", duerme.toString())
    .put("tamanoTexto", tamanoTexto.name)
    .put("configurado", configurado)
    .put("modoAviso", modoAviso.name)
    .put("avisarAlEmpezar", avisarAlEmpezar)
    .put("avisarAlTerminar", avisarAlTerminar)
    .put("pinPadres", pinPadres)
    .put("vibrarEnPausa", vibrarEnPausa)
    .put("pausasTomadas", pausasTomadas)

private fun perfilDesdeJson(o: JSONObject) = Perfil(
    nombre = o.optString("nombre"),
    edad = if (o.has("edad")) o.optInt("edad") else null,
    despierta = o.horaOpcional("despierta") ?: LocalTime.of(7, 0),
    duerme = o.horaOpcional("duerme") ?: LocalTime.of(21, 0),
    tamanoTexto = enumO(o.optString("tamanoTexto"), TamanoTexto.NORMAL),
    configurado = o.optBoolean("configurado"),
    modoAviso = enumO(o.optString("modoAviso"), ModoAviso.SONIDO_Y_VIBRACION),
    avisarAlEmpezar = o.optBoolean("avisarAlEmpezar", true),
    avisarAlTerminar = o.optBoolean("avisarAlTerminar", true),
    pinPadres = o.optString("pinPadres"),
    vibrarEnPausa = o.optBoolean("vibrarEnPausa", true),
    pausasTomadas = o.optInt("pausasTomadas"),
)

private inline fun <T> JSONArray?.lista(convertir: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    return List(length()) { i -> convertir(getJSONObject(i)) }
}

private fun JSONObject.fechaOpcional(clave: String): LocalDate? =
    optString(clave).takeIf { it.isNotEmpty() }?.let(LocalDate::parse)

private fun JSONObject.horaOpcional(clave: String): LocalTime? =
    optString(clave).takeIf { it.isNotEmpty() }?.let(LocalTime::parse)

private inline fun <reified E : Enum<E>> enumO(nombre: String, porDefecto: E): E =
    enumValues<E>().firstOrNull { it.name == nombre } ?: porDefecto
