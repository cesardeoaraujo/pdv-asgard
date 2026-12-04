package com.example.pdvasgard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pdvasgard.data.LOW_STOCK_THRESHOLD
import com.example.pdvasgard.data.ProductEntity
import com.example.pdvasgard.ui.components.AsgardCard
import com.example.pdvasgard.ui.components.AsgardStamp
import com.example.pdvasgard.ui.components.MoneyText
import com.example.pdvasgard.ui.theme.DangerText
import com.example.pdvasgard.ui.theme.Orange
import com.example.pdvasgard.ui.theme.TextMuted
import com.example.pdvasgard.ui.theme.TextPrimary
import com.example.pdvasgard.ui.theme.asgardColors

/**
 * Cartão de produto da grade de lançamento: nome, preço, estado do estoque (com texto) e ação "+".
 */
@Composable
fun ProductCard(product: ProductEntity, onProductClick: () -> Unit) {
    val outOfStock = product.stockQuantity <= 0
    val lowStock = !outOfStock && product.stockQuantity <= LOW_STOCK_THRESHOLD

    AsgardCard(
        modifier = Modifier.height(128.dp),
        onClick = onProductClick,
        contentPadding = PaddingValues(12.dp),
        borderColor = if (outOfStock) DangerText else asgardColors.border,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                MoneyText(amount = product.price, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.weight(1f))
                Icon(Icons.Default.Add, contentDescription = "Adicionar ${product.name}", tint = Orange)
            }
            when {
                outOfStock -> AsgardStamp(text = "Sem estoque", color = DangerText)
                lowStock -> AsgardStamp(text = "Estoque baixo: ${product.stockQuantity}", color = asgardColors.warning)
                else -> Text(
                    text = "Estoque: ${product.stockQuantity}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }
    }
}
