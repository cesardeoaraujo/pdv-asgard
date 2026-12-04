package com.example.pdvasgard.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// Paleta "Tático de campo". Tema escuro é o único tema do app.

val Orange = Color(0xFFFF8A5B)
val OrangeLight = Color(0xFFFFAA7F)
val Background = Color(0xFF121212)
val Surface = Color(0xFF1A1A1A)
val SurfaceAlt = Color(0xFF1E1E1E)
val InputBg = Color(0xFF2A2A2A)
val Border = Color(0xFF2D2D2D)
val BorderStrong = Color(0xFF4D4D4D)
val Olive = Color(0xFF222819)
val OliveBorder = Color(0xFF3A4429)
val OliveText = Color(0xFFB9C498)
val TextPrimary = Color(0xFFE8E8E8)
val TextMuted = Color(0xFF9E9E9E)
val Success = Color(0xFF2ECC71)
val Warning = Color(0xFFF1C40F)
val Danger = Color(0xFFE74C3C)
val DangerText = Color(0xFFFF8078)
val Info = Color(0xFF3498DB)

/** Cor de destaque para o PDF impresso (fundo continua branco). */
val PdfAccent = Color(0xFFB34A1E)

/** Quadro do QR Code do Pix: branco, para o leitor do banco. */
val QrFrame = Color(0xFFFFFFFF)

internal val AsgardColorScheme = darkColorScheme(
    primary = Orange,
    onPrimary = Background,
    primaryContainer = Olive,
    onPrimaryContainer = TextPrimary,
    secondary = OliveText,
    onSecondary = Background,
    secondaryContainer = Olive,
    onSecondaryContainer = OliveText,
    background = Background,
    onBackground = TextPrimary,
    surface = Background,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceAlt,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = Background,
    surfaceContainerLow = Surface,
    surfaceContainer = SurfaceAlt,
    surfaceContainerHigh = SurfaceAlt,
    surfaceContainerHighest = InputBg,
    outline = BorderStrong,
    outlineVariant = Border,
    error = DangerText,
    onError = Background,
)
