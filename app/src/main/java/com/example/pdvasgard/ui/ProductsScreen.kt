package com.example.pdvasgard.ui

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
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pdvasgard.data.Categories
import com.example.pdvasgard.data.LOW_STOCK_THRESHOLD
import com.example.pdvasgard.data.ProductEntity
import com.example.pdvasgard.viewmodel.ProductViewModel

@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Produtos", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = null
                    showForm = true
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Novo produto")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar produto") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = category == null,
                        onClick = { category = null },
                        label = { Text("Todos") }
                    )
                    Categories.all.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
            item {
                Text(
                    "${products.size} produtos  •  $lowStock com estoque baixo  •  $outOfStock sem estoque",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            if (filtered.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (products.isEmpty()) "Nenhum produto cadastrado." else "Nenhum produto encontrado.",
                            color = Color.Gray
                        )
                    }
                }
            } else {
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
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Excluir produto?") },
            text = {
                Text(
                    "\"${product.name}\" sai do cadastro. Comandas já lançadas com este item não são alteradas."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.delete(product)
                        toDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("EXCLUIR")
                }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

/**
 * Cartão do produto em duas linhas: nome e categoria em cima; preço, estoque e ações embaixo.
 * Cabe em celular sem apertar o nome.
 */
@Composable
private fun ProductRow(
    product: ProductEntity,
    onAdjust: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val stockColor = if (product.stockQuantity <= LOW_STOCK_THRESHOLD) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 6.dp)) {
            Text(
                product.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(product.category, fontSize = 12.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "R$ %.2f".format(product.price),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )

                // Ajuste rápido de estoque
                IconButton(onClick = { onAdjust(-1) }, enabled = product.stockQuantity > 0) {
                    Icon(Icons.Default.Remove, contentDescription = "Diminuir estoque")
                }
                Text(
                    text = "${product.stockQuantity}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = stockColor,
                    modifier = Modifier.width(44.dp),
                    textAlign = TextAlign.Center
                )
                IconButton(onClick = { onAdjust(1) }) {
                    Icon(Icons.Default.Add, contentDescription = "Aumentar estoque")
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar produto")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Excluir produto", tint = MaterialTheme.colorScheme.error)
                }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Novo produto" else "Editar produto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Preço (R$)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = { Text("Estoque") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Categoria", fontSize = 12.sp, color = Color.Gray)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Categories.all.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val price = priceText.replace(",", ".").toDoubleOrNull() ?: -1.0
                val stock = stockText.toIntOrNull() ?: -1
                onSave(name, price, stock, category) { error = it }
            }) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
