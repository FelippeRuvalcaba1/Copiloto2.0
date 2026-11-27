package com.copiloto.tea.data

import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

fun nuevoId(): String = UUID.randomUUID().toString().substring(0, 8)

data class Paso(val texto: String, val hecho: Boolean = false)

data class Tarea(
    val id: String = nuevoId(),
    val titulo: String,
    val fecha: LocalDate? = null,
    val pasos: List<Paso> = emptyList(),
    val terminada: Boolean = false,
    // Horario y lo que conviene saber antes de empezar. Todo es opcional.
    val inicio: LocalTime? = null,
    val fin: LocalTime? = null,
    val lugar: String = "",
    val llevar: String = "",
    val queVaAPasar: String = "",
    val conQuien: String = "",
) {
    val progreso: Float
        get() = when {
            pasos.isEmpty() -> if (terminada) 1f else 0f
            else -> pasos.count { it.hecho } / pasos.size.toFloat()
        }

    val siguientePaso: Paso? get() = pasos.firstOrNull { !it.hecho }
}

enum class Momento(val etiqueta: String) {
    MANANA("Mañana"),
    TARDE("Tarde"),
    NOCHE("Noche");

    companion object {
        fun de(hora: LocalTime): Momento = when (hora.hour) {
            in 0..11 -> MANANA
            in 12..18 -> TARDE
            else -> NOCHE
        }
    }
}

data class Rutina(
    val id: String = nuevoId(),
    val nombre: String,
    val momento: Momento,
    val pasos: List<Paso>,
    // Día en que se marcaron los pasos. Si no es hoy, la rutina empieza de cero.
    val dia: LocalDate? = null,
)

val Rutina.completa: Boolean get() = pasos.isNotEmpty() && pasos.all { it.hecho }

fun Rutina.paraHoy(hoy: LocalDate = LocalDate.now()): Rutina =
    if (dia == hoy) this
    else copy(pasos = pasos.map { it.copy(hecho = false) }, dia = hoy)

enum class TipoEvento(val etiqueta: String, val color: Long) {
    ESCUELA("Escuela", 0xFF7FA7C9),
    TERAPIA("Terapia", 0xFF8FBF9F),
    MEDICO("Médico", 0xFFE0A387),
    FAMILIA("Familia", 0xFFC2A3D1),
    OTRO("Otro", 0xFFB3B0A8),
}

data class Evento(
    val id: String = nuevoId(),
    val titulo: String,
    val fecha: LocalDate,
    val inicio: LocalTime,
    val fin: LocalTime? = null,
    val tipo: TipoEvento = TipoEvento.OTRO,
    val lugar: String = "",
    val nota: String = "",
    val avisoMin: Int = 15,
) {
    // Si los papás no ponen hora de fin, asumimos una hora de duración.
    val finEstimado: LocalTime get() = fin ?: inicio.plusHours(1)
}

/** Horas del reloj que ocupa la actividad. Si termina a las 5:00 en punto, la hora de las 5 queda libre. */
fun Evento.horasQueOcupa(): IntRange {
    val fin = finEstimado
    val ultima = if (fin <= inicio) 23 else fin.minusMinutes(1).hour
    return inicio.hour..ultima
}

enum class TamanoTexto(val etiqueta: String, val escala: Float) {
    NORMAL("Normal", 1f),
    GRANDE("Grande", 1.15f),
    MUY_GRANDE("Muy grande", 1.3f),
}

enum class ModoAviso(val etiqueta: String) {
    SONIDO_Y_VIBRACION("Sonido y vibración"),
    SOLO_VIBRACION("Solo vibración"),
}

data class Perfil(
    val nombre: String = "",
    val edad: Int? = null,
    val despierta: LocalTime = LocalTime.of(7, 0),
    val duerme: LocalTime = LocalTime.of(21, 0),
    val tamanoTexto: TamanoTexto = TamanoTexto.NORMAL,
    // Falso hasta terminar la bienvenida; mientras tanto la app muestra las preguntas iniciales.
    val configurado: Boolean = false,
    val modoAviso: ModoAviso = ModoAviso.SONIDO_Y_VIBRACION,
    val avisarAlEmpezar: Boolean = true,
    val avisarAlTerminar: Boolean = true,
    val pinPadres: String = "",
    val vibrarEnPausa: Boolean = true,
    val pausasTomadas: Int = 0,
)

enum class TipoRegistro { TAREA, RUTINA, PAUSA }

/**
 * Lo que se completó y cuándo. Las rutinas se desmarcan cada día, así que sin este registro
 * no habría forma de armar el resumen de la semana.
 */
data class Registro(
    val fecha: LocalDate,
    val tipo: TipoRegistro,
    val refId: String,
    val texto: String,
)

data class Datos(
    val tareas: List<Tarea> = emptyList(),
    val rutinas: List<Rutina> = emptyList(),
    val eventos: List<Evento> = emptyList(),
    val perfil: Perfil = Perfil(),
    val registros: List<Registro> = emptyList(),
)

/** Lo que aparece la primera vez que se abre la app, para que no se vea vacía. */
internal fun rutinasDeEjemplo(): List<Rutina> = listOf(
    Rutina(
        nombre = "Empezar el día",
        momento = Momento.MANANA,
        pasos = listOf("Levantarme", "Ir al baño", "Vestirme", "Desayunar", "Lavarme los dientes", "Revisar la mochila")
            .map { Paso(it) },
    ),
    Rutina(
        nombre = "Prepararme para dormir",
        momento = Momento.NOCHE,
        pasos = listOf("Cenar", "Bañarme", "Ponerme la pijama", "Lavarme los dientes", "Leer un rato", "Apagar la luz")
            .map { Paso(it) },
    ),
)
