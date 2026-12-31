package com.fabiobassi.famigliab.wear.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.dynamicColorScheme

// Curated warm FamigliAB Wear OS Material 3 fallback color scheme (OLED black background)
private val FamigliABWearColorScheme = ColorScheme(
    primary = Color(0xFFFFB691),
    primaryDim = Color(0xFFD68D6A),
    primaryContainer = Color(0xFF703716),
    onPrimary = Color(0xFF532203),
    onPrimaryContainer = Color(0xFFFFDBCB),
    secondary = Color(0xFFE6BEAB),
    secondaryDim = Color(0xFFC29C8A),
    secondaryContainer = Color(0xFF5C4032),
    onSecondary = Color(0xFF432B1E),
    onSecondaryContainer = Color(0xFFFFDBCB),
    tertiary = Color(0xFFCFC890),
    tertiaryDim = Color(0xFFADA671),
    tertiaryContainer = Color(0xFF4C481C),
    onTertiary = Color(0xFF353107),
    onTertiaryContainer = Color(0xFFECE4AA),
    surfaceContainerLow = Color(0xFF1D1714),
    surfaceContainer = Color(0xFF271E19),
    surfaceContainerHigh = Color(0xFF322823),
    onSurface = Color(0xFFF0DFD8),
    onSurfaceVariant = Color(0xFFD7C2B9),
    outline = Color(0xFFA08D85),
    outlineVariant = Color(0xFF52443D),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF0DFD8),
    error = Color(0xFFFFB4AB),
    errorDim = Color(0xFFD98980),
    errorContainer = Color(0xFF93000A),
    onError = Color(0xFF690005),
    onErrorContainer = Color(0xFFFFDAD6),
)

val WearPositiveColor = Color(0xFF81C784)

val WearCategoryColors: Map<String, Color> = mapOf(
    "ABBIGLIAMENTO" to Color(0xFF6495ED),
    "BOLLETTE" to Color(0xFFFF984F),
    "CASA" to Color(0xFFBDBDBD),
    "CIBO" to Color(0xFFFFCA28),
    "MACCHINA" to Color(0xFF64B5F6),
    "SALUTE" to Color(0xFF81C784),
    "SPORT" to Color(0xFF5C7AEA),
    "SVAGO" to Color(0xFFD47A3E),
    "REGALI" to Color(0xFFE19BFF),
    "TURISMO" to Color(0xFFFF8A80),
    "RISTORAZIONE" to Color(0xFFC0CA33),
    "INVESTIMENTI" to Color(0xFFEF5350),
    "VARIE" to Color(0xFF9E9E9E),
)

@Composable
fun FamigliABWearTheme(
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = androidx.compose.runtime.remember(context, useDynamicColor) {
        if (useDynamicColor) {
            dynamicColorScheme(context) ?: FamigliABWearColorScheme
        } else {
            FamigliABWearColorScheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
