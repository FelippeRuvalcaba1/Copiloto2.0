package com.copiloto.tea.ui.mas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.copiloto.tea.ui.comun.Pantalla

@Composable
fun MasScreen(irAMiSemana: () -> Unit, irAConfiguracion: () -> Unit) {
    Pantalla(titulo = "Más") { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(padding).padding(16.dp),
        ) {
            Opcion(
                titulo = "Mi semana",
                descripcion = "Resumen de lo que completaste esta semana",
                icono = Icons.Filled.DateRange,
                onClick = irAMiSemana,
            )
            Opcion(
                titulo = "Configuración",
                descripcion = "Nombre, edad, horario y tamaño del texto",
                icono = Icons.Filled.Settings,
                onClick = irAConfiguracion,
            )
        }
    }
}

@Composable
private fun Opcion(titulo: String, descripcion: String, icono: ImageVector, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        ListItem(
            headlineContent = { Text(titulo) },
            supportingContent = { Text(descripcion) },
            leadingContent = { Icon(icono, contentDescription = null) },
            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
