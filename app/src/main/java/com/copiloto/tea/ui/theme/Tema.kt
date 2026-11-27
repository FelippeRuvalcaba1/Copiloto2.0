package com.copiloto.tea.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

// Colores apagados a propósito: nada brillante ni saturado para no sobrecargar visualmente.
// No usamos los colores dinámicos de Android (Material You) para que la app se vea igual
// siempre; la previsibilidad también cuenta en lo visual.

private val Claro = lightColorScheme(
    primary = Color(0xFF3F6E68),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE6DF),
    onPrimaryContainer = Color(0xFF102E29),
    secondary = Color(0xFF5B6B88),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE2F0),
    onSecondaryContainer = Color(0xFF18233A),
    tertiary = Color(0xFF85698F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF0E2F3),
    onTertiaryContainer = Color(0xFF2E1A35),
    background = Color(0xFFF7F6F2),
    onBackground = Color(0xFF20211E),
    surface = Color(0xFFF7F6F2),
    onSurface = Color(0xFF20211E),
    surfaceVariant = Color(0xFFE3E2DA),
    onSurfaceVariant = Color(0xFF494A44),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F1EC),
    surfaceContainer = Color(0xFFEDECE6),
    surfaceContainerHigh = Color(0xFFE8E7E1),
    surfaceContainerHighest = Color(0xFFE2E1DB),
    outline = Color(0xFF7A7B73),
    outlineVariant = Color(0xFFCAC9C0),
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFF9DCFC5),
    onPrimary = Color(0xFF0A2F2A),
    primaryContainer = Color(0xFF26514B),
    onPrimaryContainer = Color(0xFFCDE6DF),
    secondary = Color(0xFFBBC6DD),
    onSecondary = Color(0xFF253047),
    secondaryContainer = Color(0xFF3C475E),
    onSecondaryContainer = Color(0xFFDCE2F0),
    tertiary = Color(0xFFD6BEDD),
    onTertiary = Color(0xFF3B2943),
    tertiaryContainer = Color(0xFF53405B),
    onTertiaryContainer = Color(0xFFF0E2F3),
    background = Color(0xFF171916),
    onBackground = Color(0xFFE3E3DD),
    surface = Color(0xFF171916),
    onSurface = Color(0xFFE3E3DD),
    surfaceVariant = Color(0xFF454741),
    onSurfaceVariant = Color(0xFFC6C7BE),
    surfaceContainerLowest = Color(0xFF121411),
    surfaceContainerLow = Color(0xFF1D1F1B),
    surfaceContainer = Color(0xFF21231F),
    surfaceContainerHigh = Color(0xFF2B2D29),
    surfaceContainerHighest = Color(0xFF363833),
    outline = Color(0xFF90918A),
    outlineVariant = Color(0xFF454741),
)

private val base = Typography()

// Letra un poco más grande que la de fábrica: se lee con menos esfuerzo.
private val Letras = base.copy(
    bodyLarge = base.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = base.bodyMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
    titleMedium = base.titleMedium.copy(fontSize = 18.sp),
)

private fun TextStyle.por(f: Float) = copy(
    fontSize = fontSize * f,
    lineHeight = if (lineHeight.isSpecified) lineHeight * f else lineHeight,
)

/** Agranda todos los estilos por igual. Se suma al tamaño de letra que ya tenga el teléfono. */
private fun Typography.escalada(f: Float): Typography = if (f == 1f) this else Typography(
    displayLarge = displayLarge.por(f),
    displayMedium = displayMedium.por(f),
    displaySmall = displaySmall.por(f),
    headlineLarge = headlineLarge.por(f),
    headlineMedium = headlineMedium.por(f),
    headlineSmall = headlineSmall.por(f),
    titleLarge = titleLarge.por(f),
    titleMedium = titleMedium.por(f),
    titleSmall = titleSmall.por(f),
    bodyLarge = bodyLarge.por(f),
    bodyMedium = bodyMedium.por(f),
    bodySmall = bodySmall.por(f),
    labelLarge = labelLarge.por(f),
    labelMedium = labelMedium.por(f),
    labelSmall = labelSmall.por(f),
)

@Composable
fun TemaCopiloto(
    escalaTexto: Float = 1f,
    oscuro: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (oscuro) Oscuro else Claro,
        typography = Letras.escalada(escalaTexto),
        content = content,
    )
}
