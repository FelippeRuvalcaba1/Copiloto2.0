package com.copiloto.tea.avisos

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.copiloto.tea.almacen

class AvisoReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Las alarmas de versiones anteriores no traen tipo; esas simplemente se ignoran.
        val tipo = intent.getStringExtra(Avisos.EXTRA_TIPO) ?: return
        val id = intent.getStringExtra(Avisos.EXTRA_ID) ?: return
        val cuando = Avisos.Cuando.entries.firstOrNull { it.name == intent.getStringExtra(Avisos.EXTRA_CUANDO) } ?: return
        Avisos.avisar(context, context.almacen.datos.value, tipo, id, cuando)
    }
}

/** Android borra las alarmas al reiniciar el teléfono, hay que volver a ponerlas. */
class ArranqueReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        Avisos.reprogramarTodo(context, context.almacen.datos.value)
    }
}
