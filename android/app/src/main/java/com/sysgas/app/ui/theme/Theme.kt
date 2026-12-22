package com.sysgas.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = JadePrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = JadeMint,
    onPrimaryContainer = JadeDark,
    secondary = JadeDeepest,
    onSecondary = SurfaceWhite,
    tertiary = Amber,
    onTertiary = SurfaceWhite,
    tertiaryContainer = AmberSoft,
    onTertiaryContainer = AmberInk,
    error = Danger,
    onError = SurfaceWhite,
    errorContainer = DangerSoft,
    onErrorContainer = Danger,
    background = Ground,
    onBackground = Ink,
    surface = SurfaceWhite,
    onSurface = Ink,
    surfaceVariant = Ground,
    onSurfaceVariant = InkMuted,
    outline = LineStrong,
    outlineVariant = Line,
)

val SysgasShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Espaciado del sistema (múltiplos de 4). */
@Immutable
data class SysgasSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 28.dp,
    /** Alto mínimo de cualquier objetivo táctil. */
    val touch: Dp = 48.dp,
    /** Alto de los botones principales. */
    val button: Dp = 54.dp,
)

val LocalSpacing = staticCompositionLocalOf { SysgasSpacing() }

object SysgasTheme {
    val spacing: SysgasSpacing
        @Composable get() = LocalSpacing.current
}

/**
 * Tema único de SYSGAS. Por ahora solo modo claro: los colores de pantallas antiguas están
 * escritos a mano y romperían en oscuro; el modo oscuro se activa cuando todas usen el tema.
 * Las barras del sistema las maneja enableEdgeToEdge() en MainActivity.
 */
@Composable
fun SysgasTheme(content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalSpacing provides SysgasSpacing()) {
        MaterialTheme(
            colorScheme = LightColorScheme,
            typography = SysgasTypography,
            shapes = SysgasShapes,
            content = content,
        )
    }
}
