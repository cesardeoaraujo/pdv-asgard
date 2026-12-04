package com.example.pdvasgard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pdvasgard.data.Categories
import com.example.pdvasgard.data.LOW_STOCK_THRESHOLD
import com.example.pdvasgard.data.ProductEntity
import com.example.pdvasgard.ui.components.AsgardCard
import com.example.pdvasgard.ui.components.AsgardChip
import com.example.pdvasgard.ui.components.AsgardDangerButton
import com.example.pdvasgard.ui.components.AsgardDialog
import com.example.pdvasgard.ui.components.AsgardErrorText
import com.example.pdvasgard.ui.components.AsgardPrimaryButton
import com.example.pdvasgard.ui.components.AsgardSecondaryButton
import com.example.pdvasgard.ui.components.AsgardStamp
import com.example.pdvasgard.ui.components.AsgardTextField
import com.example.pdvasgard.ui.components.AsgardTopBar
import com.example.pdvasgard.ui.components.EmptyState
import com.example.pdvasgard.ui.components.MoneyText
import com.example.pdvasgard.ui.theme.DangerText
import com.example.pdvasgard.ui.theme.Orange
import com.example.pdvasgard.ui.theme.TextMuted
import com.example.pdvasgard.ui.theme.TextPrimary
import com.example.pdvasgard.ui.theme.asgardColors
import com.example.pdvasgard.viewmodel.ProductViewModel

@Composable
fun ProductsScreen(viewModel: ProductViewModel) {
    val products by viewModel.products.collectAsState()
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ProductEntity?>(null) }
    var toDelete by remember { mutableStateOf<ProductEntity?>(null) }

    val q = query.trim()
    val filtered = products.filter {
        (category == null || it.category == category) &&
            (q.isEmpty() || it.name.contains(q, ignoreCase = true))
    }
    val outOfStock = products.count { it.stockQuantity <= 0 }
    val lowStock = products.count { it.stockQuantity in 1..LOW_STOCK_THRESHOLD }

    Column(modifier = Modifier.fillMaxSize()) {
        AsgardTopBar(
            title = "Produtos",
            subtitle = "${products.size} produtos  •  $lowStock com estoque baixo  •  $outOfStock sem estoque"
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsgardTextField(
                value = query,
                onValueChange = { query = it },
                label = "Buscar produto",
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AsgardChip(text = "Todos", selected = category == null, onClick = { category = null })
                Categories.all.forEach { cat ->
                    AsgardChip(text = cat, selected = category == cat, onClick = { category = cat })
                }
            }

            if (filtered.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.Inventory,
                    message = if (products.isEmpty()) "Nenhum produto cadastrado." else "Nenhum produto encontrado.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { product ->
                        ProductRow(
                            product = product,
                            onAdjust = { delta -> viewModel.adjustStock(product, delta) },
                            onEdit = {
                                editing = product
                                showForm = true
                            },
                            onDelete = { toDelete = product }
                        )
                    }
                }
            }
        }

        // Ação principal em largura total, no rodapé
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(asgardColors.surfaceAlt)
                .padding(16.dp)
        ) {
            AsgardPrimaryButton(
                text = "Novo produto",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    editing = null
                    showForm = true
                }
            )
        }
    }

    if (showForm) {
        ProductFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = { name, price, stock, cat, onError ->
                viewModel.save(editing?.id, name, price, stock, cat) { ok, msg ->
                    if (ok) showForm = false else onError(msg)
                }
            }
        )
    }

    toDelete?.let { product ->
        AsgardDialog(
            onDismissRequest = { toDelete = null },
            title = "Excluir produto?",
            text = {
                Text(
                    "\"${product.name}\" sai do cadastro. Comandas já lançadas com este item não são alteradas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            },
            confirmButton = {
                AsgardDangerButton(
                    text = "Excluir",
                    onClick = {
                        viewModel.delete(product)
                        toDelete = null
                    }
                )
            },
            dismissButton = {
                AsgardSecondaryButton(text = "Cancelar", onClick = { toDelete = null })
            }
        )
    }
}

/**
 * Cartão do produto em duas partes: nome, categoria e preço; embaixo, estoque com selo e ações.
 * Cabe em celular sem apertar o nome.
 */
@Composable
private fun ProductRow(
    product: ProductEntity,
    onAdjust: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val outOfStock = product.stockQuantity <= 0
    val lowStock = !outOfStock && product.stockQuantity <= LOW_STOCK_THRESHOLD

    AsgardCard(contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    product.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    product.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            MoneyText(amount = product.price, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Selo de estoque: sempre com texto
            when {
                outOfStock -> AsgardStamp(text = "Sem estoque", color = DangerText)
                lowStock -> AsgardStamp(text = "Estoque baixo", color = asgardColors.warning)
                else -> Text(
                    "Estoque",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            Spacer(modifier = Modifier.weight(1f))

            // Ajuste rápido de estoque
            IconButton(
                onClick = { onAdjust(-1) },
                enabled = product.stockQuantity > 0,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Diminuir estoque")
            }
            Text(
                text = "${product.stockQuantity}",
                style = MaterialTheme.typography.titleLarge,
                color = if (lowStock || outOfStock) asgardColors.warning else TextPrimary,
                modifier = Modifier.width(44.dp),
                textAlign = TextAlign.Center
            )
            IconButton(onClick = { onAdjust(1) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Aumentar estoque")
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Editar produto", tint = Orange)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Excluir produto", tint = DangerText)
            }
        }
    }
}

@Composable
private fun ProductFormDialog(
    initial: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, price: Double, stock: Int, category: String, onError: (String) -> Unit) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var priceText by remember(initial) {
        mutableStateOf(initial?.let { "%.2f".format(it.price) } ?: "")
    }
    var stockText by remember(initial) { mutableStateOf(initial?.stockQuantity?.toString() ?: "") }
    var category by remember(initial) { mutableStateOf(initial?.category ?: Categories.CONSUMIVEIS) }
    var error by remember(initial) { mutableStateOf("") }

    AsgardDialog(
        onDismissRequest = onDismiss,
        title = if (initial == null) "Novo produto" else "Editar produto",
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AsgardTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Nome"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AsgardTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = "Preço (R$)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    AsgardTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = "Estoque",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    "Categoria",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Categories.all.forEach { cat ->
                        AsgardChip(text = cat, selected = category == cat, onClick = { category = cat })
                    }
                }
                if (error.isNotBlank()) {
                    AsgardErrorText(error)
                }
            }
        },
        confirmButton = {
            AsgardPrimaryButton(
                text = "Salvar",
                onClick = {
                    val price = priceText.replace(",", ".").toDoubleOrNull() ?: -1.0
                    val stock = stockText.toIntOrNull() ?: -1
                    onSave(name, price, stock, category) { error = it }
                }
            )
        },
        dismissButton = {
            AsgardSecondaryButton(text = "Cancelar", onClick = onDismiss)
        }
    )
}
