package com.copiloto.tea.avisos

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.copiloto.tea.MainActivity
import com.copiloto.tea.R
import com.copiloto.tea.data.Datos
import com.copiloto.tea.data.Evento
import com.copiloto.tea.data.ModoAviso
import com.copiloto.tea.data.Tarea
import com.copiloto.tea.ui.comun.hora
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Avisos de las actividades del calendario y de las tareas con hora: unos minutos antes
 * (solo calendario), al empezar y al terminar. Los cambios de actividad sin previo aviso
 * suelen ser lo más difícil del día, por eso el aviso de "terminó" dice también qué sigue.
 *
 * Las alarmas solo guardan qué avisar y cuándo; el texto se arma al momento de mostrarse
 * con los datos de ese momento. Así, si algo se editó o se borró, el aviso no sale viejo.
 */
object Avisos {

    enum class Cuando { ANTES, INICIO, FIN }

    internal const val TIPO_EVENTO = "evento"
    internal const val TIPO_TAREA = "tarea"
    internal const val EXTRA_TIPO = "tipo"
    internal const val EXTRA_ID = "id"
    internal const val EXTRA_CUANDO = "cuando"

    // Android no deja cambiar el sonido de un canal después de crearlo, así que hay dos
    // canales y se elige uno al mostrar el aviso, según lo que diga Configuración.
    private const val CANAL_SONIDO = "actividades_sonido"
    private const val CANAL_VIBRACION = "actividades_vibracion"
    private const val CANAL_VIEJO = "transiciones"
    private val PATRON = longArrayOf(0, 400, 250, 400)

    fun crearCanales(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.deleteNotificationChannel(CANAL_VIEJO)

        val conSonido = NotificationChannel(CANAL_SONIDO, "Avisos con sonido y vibración", NotificationManager.IMPORTANCE_HIGH)
        conSonido.description = "Antes, al empezar y al terminar cada actividad"
        conSonido.enableVibration(true)
        conSonido.vibrationPattern = PATRON

        val soloVibracion = NotificationChannel(CANAL_VIBRACION, "Avisos solo con vibración", NotificationManager.IMPORTANCE_HIGH)
        soloVibracion.description = "Antes, al empezar y al terminar cada actividad, sin sonido"
        soloVibracion.setSound(null, null)
        soloVibracion.enableVibration(true)
        soloVibracion.vibrationPattern = PATRON

        nm.createNotificationChannels(listOf(conSonido, soloVibracion))
    }

    // ---- Programar

    fun programar(context: Context, evento: Evento) {
        val empieza = LocalDateTime.of(evento.fecha, evento.inicio)
        poner(context, TIPO_EVENTO, evento.id, Cuando.ANTES,
            if (evento.avisoMin > 0) empieza.minusMinutes(evento.avisoMin.toLong()) else null)
        poner(context, TIPO_EVENTO, evento.id, Cuando.INICIO, empieza)
        poner(context, TIPO_EVENTO, evento.id, Cuando.FIN, terminaEn(evento.fecha, evento.inicio, evento.fin))
    }

    fun programar(context: Context, tarea: Tarea) {
        val fecha = tarea.fecha
        val inicio = tarea.inicio
        if (tarea.terminada || fecha == null || inicio == null) {
            cancelarTarea(context, tarea.id)
            return
        }
        poner(context, TIPO_TAREA, tarea.id, Cuando.INICIO, LocalDateTime.of(fecha, inicio))
        poner(context, TIPO_TAREA, tarea.id, Cuando.FIN, terminaEn(fecha, inicio, tarea.fin))
    }

    fun cancelarEvento(context: Context, id: String) = cancelar(context, TIPO_EVENTO, id)

    fun cancelarTarea(context: Context, id: String) = cancelar(context, TIPO_TAREA, id)

    fun reprogramarTodo(context: Context, datos: Datos) {
        datos.eventos.forEach { programar(context, it) }
        datos.tareas.forEach { programar(context, it) }
    }

    fun puedeSerExacto(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    // Sin hora de fin no hay aviso de "terminó": sería adivinar.
    private fun terminaEn(fecha: LocalDate, inicio: LocalTime, fin: LocalTime?): LocalDateTime? {
        if (fin == null) return null
        val dia = if (fin <= inicio) fecha.plusDays(1) else fecha
        return LocalDateTime.of(dia, fin)
    }

    private fun poner(context: Context, tipo: String, id: String, cuando: Cuando, momento: LocalDateTime?) {
        val alarmas = context.getSystemService(AlarmManager::class.java)
        val pi = intentDe(context, tipo, id, cuando)
        alarmas.cancel(pi)
        if (momento == null) return

        val millis = momento.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (millis <= System.currentTimeMillis()) return

        // Desde Android 12 la alarma exacta necesita permiso. Sin él, la inexacta puede
        // llegar unos minutos tarde con el teléfono en reposo, pero llega.
        val exacta = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmas.canScheduleExactAlarms()
        try {
            if (exacta) alarmas.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            else alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        } catch (e: SecurityException) {
            alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        }
    }

    private fun cancelar(context: Context, tipo: String, id: String) {
        val alarmas = context.getSystemService(AlarmManager::class.java)
        Cuando.entries.forEach { alarmas.cancel(intentDe(context, tipo, id, it)) }
    }

    // El PendingIntent se distingue por la acción; los extras no cuentan para cancelar.
    private fun intentDe(context: Context, tipo: String, id: String, cuando: Cuando): PendingIntent {
        val accion = "aviso.$tipo.$id.${cuando.name}"
        val intent = Intent(context, AvisoReceiver::class.java)
            .setAction(accion)
            .putExtra(EXTRA_TIPO, tipo)
            .putExtra(EXTRA_ID, id)
            .putExtra(EXTRA_CUANDO, cuando.name)
        return PendingIntent.getBroadcast(
            context, accion.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    // ---- Mostrar

    internal fun avisar(context: Context, datos: Datos, tipo: String, id: String, cuando: Cuando) {
        val perfil = datos.perfil
        if (cuando == Cuando.INICIO && !perfil.avisarAlEmpezar) return
        if (cuando == Cuando.FIN && !perfil.avisarAlTerminar) return

        val contenido = when (tipo) {
            TIPO_EVENTO -> datos.eventos.firstOrNull { it.id == id }?.let { textoEvento(it, cuando, datos) }
            TIPO_TAREA -> datos.tareas.firstOrNull { it.id == id && !it.terminada }?.let { textoTarea(it, cuando, datos) }
            else -> null
        } ?: return

        mostrar(context, "$tipo.$id.$cuando".hashCode(), contenido.first, contenido.second, perfil.modoAviso)
    }

    fun mostrar(context: Context, id: Int, titulo: String, texto: String, modo: ModoAviso) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val abrirApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val canal = if (modo == ModoAviso.SOLO_VIBRACION) CANAL_VIBRACION else CANAL_SONIDO
        val notificacion = NotificationCompat.Builder(context, canal)
            .setSmallIcon(R.drawable.ic_aviso)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(abrirApp)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notificacion)
    }

    private fun textoEvento(e: Evento, cuando: Cuando, datos: Datos): Pair<String, String> = when (cuando) {
        Cuando.ANTES -> "En ${e.avisoMin} min: ${e.titulo}" to lineas(
            "Empieza a las ${e.inicio.hora()}" + (if (e.lugar.isNotBlank()) " en ${e.lugar}." else "."),
            e.nota,
        )
        Cuando.INICIO -> "Empieza ahora: ${e.titulo}" to lineas(
            e.fin?.let { "Termina a las ${it.hora()}." },
            e.lugar.takeIf { it.isNotBlank() }?.let { "Lugar: $it" },
            e.nota,
        )
        Cuando.FIN -> "Terminó: ${e.titulo}" to
            (loQueSigue(datos, e.fecha, e.fin ?: e.inicio, e.id) ?: "Ya no hay más actividades por hoy.")
    }

    private fun textoTarea(t: Tarea, cuando: Cuando, datos: Datos): Pair<String, String> = when (cuando) {
        Cuando.INICIO -> "Es hora de empezar: ${t.titulo}" to lineas(
            t.siguientePaso?.let { "Primer paso: ${it.texto}" },
            t.lugar.takeIf { it.isNotBlank() }?.let { "Lugar: $it" },
            t.llevar.takeIf { it.isNotBlank() }?.let { "Llevar: $it" },
            t.conQuien.takeIf { it.isNotBlank() }?.let { "Con: $it" },
        )
        Cuando.FIN -> "Es hora de terminar: ${t.titulo}" to
            (loQueSigue(datos, t.fecha ?: LocalDate.now(), t.fin ?: LocalTime.MIDNIGHT, t.id)
                ?: "Ya no hay más actividades por hoy.")
        Cuando.ANTES -> t.titulo to ""
    }

    /** La siguiente actividad o tarea con hora del mismo día, para anticipar el cambio. */
    private fun loQueSigue(datos: Datos, fecha: LocalDate, desde: LocalTime, sinId: String): String? {
        val eventos = datos.eventos
            .filter { it.fecha == fecha && it.id != sinId && it.inicio >= desde }
            .map { it.inicio to it.titulo }
        val tareas = datos.tareas
            .filter { !it.terminada && it.fecha == fecha && it.id != sinId }
            .mapNotNull { t -> t.inicio?.takeIf { it >= desde }?.let { it to t.titulo } }
        val siguiente = (eventos + tareas).minByOrNull { it.first } ?: return null
        return "Después sigue: ${siguiente.second} a las ${siguiente.first.hora()}."
    }

    private fun lineas(vararg partes: String?): String =
        partes.filterNotNull().filter { it.isNotBlank() }.joinToString("\n")
}
