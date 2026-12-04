package com.example.pdvasgard.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Cores sem papel no Material (oliva, status e alertas).
 * Acesse com `asgardColors` dentro de qualquer composable.
 */
@Immutable
data class AsgardExtendedColors(
    val olive: Color,
    val oliveBorder: Color,
    val oliveText: Color,
    val card: Color,
    val surfaceAlt: Color,
    val inputBg: Color,
    val border: Color,
    val borderStrong: Color,
    val textMuted: Color,
    val orangeLight: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val dangerText: Color,
    val info: Color,
)

private val AsgardExtendedDefault = AsgardExtendedColors(
    olive = Olive,
    oliveBorder = OliveBorder,
    oliveText = OliveText,
    card = Surface,
    surfaceAlt = SurfaceAlt,
    inputBg = InputBg,
    border = Border,
    borderStrong = BorderStrong,
    textMuted = TextMuted,
    orangeLight = OrangeLight,
    success = Success,
    warning = Warning,
    danger = Danger,
    dangerText = DangerText,
    info = Info,
)

private val LocalAsgardColors = staticCompositionLocalOf { AsgardExtendedDefault }

val asgardColors: AsgardExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAsgardColors.current

/**
 * Tema do PDV Asgard. Sempre escuro, sem cores dinâmicas (Material You).
 */
@Composable
fun AsgardTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAsgardColors provides AsgardExtendedDefault) {
        MaterialTheme(
            colorScheme = AsgardColorScheme,
            typography = AsgardTypography,
            shapes = AsgardShapes,
            content = content,
        )
    }
}
