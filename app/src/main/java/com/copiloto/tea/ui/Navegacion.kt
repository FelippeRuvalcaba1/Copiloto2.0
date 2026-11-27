package com.copiloto.tea.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.copiloto.tea.data.Almacen
import com.copiloto.tea.ui.mas.ConfiguracionScreen
import com.copiloto.tea.ui.mas.MasScreen
import com.copiloto.tea.ui.mas.MiSemanaScreen
import com.copiloto.tea.ui.midia.MiDiaScreen
import com.copiloto.tea.ui.padres.PadresScreen
import com.copiloto.tea.ui.pausa.PausaScreen
import com.copiloto.tea.ui.rutinas.RutinasScreen
import com.copiloto.tea.ui.tareas.TareasScreen

private enum class Destino(val ruta: String, val etiqueta: String, val icono: ImageVector) {
    MI_DIA("mi_dia", "Mi día", Icons.Filled.Home),
    TAREAS("tareas", "Tareas", Icons.Filled.CheckCircle),
    RUTINAS("rutinas", "Rutinas", Icons.Filled.Refresh),
    PADRES("padres", "Padres", Icons.Filled.DateRange),
    PAUSA("pausa", "Pausa", Icons.Filled.FavoriteBorder),
    MAS("mas", "Más", Icons.Filled.Menu),
}

// Pantallas que se abren desde "Más": la pestaña Más sigue marcada mientras están abiertas.
private const val RUTA_MI_SEMANA = "mi_semana"
private const val RUTA_CONFIGURACION = "configuracion"
private val rutasDeMas = setOf(RUTA_MI_SEMANA, RUTA_CONFIGURACION)

@Composable
fun Navegacion(almacen: Almacen) {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                Destino.entries.forEach { d ->
                    NavigationBarItem(
                        selected = rutaActual == d.ruta || (d == Destino.MAS && rutaActual in rutasDeMas),
                        onClick = { nav.irA(d.ruta) },
                        icon = { Icon(d.icono, contentDescription = null) },
                        label = { Text(d.etiqueta, maxLines = 1) },
                    )
                }
            }
        },
    ) { padding ->
        // Solo el padding de abajo: cada pantalla tiene su propia barra superior.
        NavHost(
            navController = nav,
            startDestination = Destino.MI_DIA.ruta,
            modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
        ) {
            composable(Destino.MI_DIA.ruta) {
                MiDiaScreen(
                    almacen = almacen,
                    irAPausa = { nav.irA(Destino.PAUSA.ruta) },
                    irATareas = { nav.irA(Destino.TAREAS.ruta) },
                    irARutinas = { nav.irA(Destino.RUTINAS.ruta) },
                )
            }
            composable(Destino.TAREAS.ruta) { TareasScreen(almacen) }
            composable(Destino.RUTINAS.ruta) { RutinasScreen(almacen) }
            composable(Destino.PADRES.ruta) { PadresScreen(almacen) }
            composable(Destino.PAUSA.ruta) { PausaScreen(almacen) }
            composable(Destino.MAS.ruta) {
                MasScreen(
                    irAMiSemana = { nav.navigate(RUTA_MI_SEMANA) },
                    irAConfiguracion = { nav.navigate(RUTA_CONFIGURACION) },
                )
            }
            composable(RUTA_CONFIGURACION) { ConfiguracionScreen(almacen, onAtras = { nav.popBackStack() }) }
            composable(RUTA_MI_SEMANA) { MiSemanaScreen(almacen, onAtras = { nav.popBackStack() }) }
        }
    }
}

private fun NavHostController.irA(ruta: String) {
    navigate(ruta) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
