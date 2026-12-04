package com.example.pdvasgard.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val AsgardShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),  // selos
    small = RoundedCornerShape(8.dp),       // campos, chips, botões secundários
    medium = RoundedCornerShape(12.dp),     // cards e topo dos sheets
    large = RoundedCornerShape(12.dp),
)

/** Chanfro de 12dp no canto superior esquerdo e inferior direito (botão principal, avatar, selo de sucesso). */
val CutShape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
