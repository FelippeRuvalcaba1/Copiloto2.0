package com.copiloto.tea

import android.app.Application
import android.content.Context
import com.copiloto.tea.avisos.Avisos
import com.copiloto.tea.data.Almacen

class CopilotoApp : Application() {

    lateinit var almacen: Almacen
        private set

    override fun onCreate() {
        super.onCreate()
        almacen = Almacen(this)
        Avisos.crearCanales(this)
    }
}

val Context.almacen: Almacen
    get() = (applicationContext as CopilotoApp).almacen
