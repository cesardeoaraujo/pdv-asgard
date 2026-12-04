package com.example.pdvasgard.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.pdvasgard.R

/** Barlow Condensed (OFL): títulos, valores, botões e abas. Corpo e rótulos usam a fonte do sistema. */
val Condensed = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
)

private fun condensed(size: Int, line: Int) = TextStyle(
    fontFamily = Condensed,
    fontWeight = FontWeight.Bold,
    fontSize = size.sp,
    lineHeight = line.sp,
)

val AsgardTypography = Typography(
    displayMedium = condensed(52, 56),   // Valor em destaque
    displaySmall = condensed(36, 40),    // Total da comanda
    headlineMedium = condensed(30, 34),  // Título de tela (caixa alta)
    headlineSmall = condensed(28, 32),   // Título de sheet (caixa alta)
    titleLarge = condensed(24, 28),      // Valor em card (máximo da faixa)
    titleMedium = condensed(20, 24),
    labelLarge = condensed(19, 24).copy(letterSpacing = 1.sp), // Botão (caixa alta)
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold), // Rótulo
    labelSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal),    // Legenda
)
