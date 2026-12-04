package com.example.pdvasgard.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pdvasgard.data.ComandaItemEntity
import com.example.pdvasgard.data.ComandaSummary
import com.example.pdvasgard.util.Pix
import com.example.pdvasgard.util.formatPhone
import com.example.pdvasgard.util.PixConfig
import com.example.pdvasgard.util.QrCode
import com.example.pdvasgard.viewmodel.ComandaViewModel
import com.example.pdvasgard.viewmodel.OperatorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class PendingRemoval(val item: ComandaItemEntity, val all: Boolean)

@Composable
fun ComandasScreen(viewModel: ComandaViewModel, operatorViewModel: OperatorViewModel) {
    val comandas by viewModel.openComandas.collectAsState()
    val pix by operatorViewModel.pix.collectAsState()
    val operator by operatorViewModel.currentOperator.collectAsState()
    val dayOpen by viewModel.isDayOpen.collectAsState()
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var message by remember { mutableStateOf("") }

    val selected = comandas.find { it.id == selectedId }
    if (selectedId != null && selected != null) {
        ComandaDetail(
            comanda = selected,
            viewModel = viewModel,
            pix = pix,
            onBack = { selectedId = null },
            onMessage = { message = it }
        )
    } else {
        ComandasList(
            comandas = comandas,
            viewModel = viewModel,
            operatorName = operator?.name,
            dayOpen = dayOpen,
            onOpen = { selectedId = it },
            onMessage = { message = it }
        )
    }

    if (message.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { message = "" },
            title = { Text("PDV Asgard") },
            text = { Text(message) },
            confirmButton = {
                Button(onClick = { message = "" }) { Text("OK") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComandasList(
    comandas: List<ComandaSummary>,
    viewModel: ComandaViewModel,
    operatorName: String?,
    dayOpen: Boolean,
    onOpen: (Long) -> Unit,
    onMessage: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showNew by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newError by remember { mutableStateOf("") }

    val q = query.trim()
    val digits = q.filter { it.isDigit() }
    val filtered = comandas.filter {
        q.isEmpty() ||
            it.playerName.contains(q, ignoreCase = true) ||
            (digits.isNotEmpty() && it.playerPhone.contains(digits))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Comandas do dia", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (!dayOpen) {
                        onMessage("Abra o dia na aba Dia antes de abrir comandas.")
                    } else {
                        newName = ""
                        newPhone = ""
                        newError = ""
                        showNew = true
                    }
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Nova comanda") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            if (!dayOpen) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        "Dia fechado. Abra o dia na aba Dia para lançar comandas.",
                        modifier = Modifier.padding(12.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Buscar por nome ou celular") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "${comandas.size} comanda(s) aberta(s)  •  Total em aberto: R$ %.2f".format(comandas.sumOf { it.total }) +
                    (operatorName?.let { "  •  Vendedor: $it" } ?: "  •  Nenhum vendedor selecionado na aba Config"),
                fontSize = 12.sp,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (comandas.isEmpty()) {
                            "Nenhuma comanda aberta. Toque em 'Nova comanda'."
                        } else {
                            "Nenhuma comanda encontrada."
                        },
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { comanda ->
                        ComandaCard(comanda = comanda, onClick = { onOpen(comanda.id) })
                    }
                }
            }
        }
    }

    if (showNew) {
        AlertDialog(
            onDismissRequest = { showNew = false },
            title = { Text("Abrir nova comanda") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nome do jogador") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = { newPhone = it },
                        label = { Text("Celular") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Será lançado automaticamente: ${ComandaViewModel.RENTAL_DESCRIPTION} " +
                            "(R$ %.2f)".format(ComandaViewModel.RENTAL_FEE),
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                    if (newError.isNotBlank()) {
                        Text(newError, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.openComanda(newName, newPhone) { id, msg ->
                        if (id != null) {
                            showNew = false
                            onOpen(id)
                        } else {
                            newError = msg
                        }
                    }
                }) {
                    Text("Abrir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNew = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun ComandaCard(comanda: ComandaSummary, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(comanda.playerName, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Celular: ${formatPhone(comanda.playerPhone)}  •  ${formatTime(comanda.openedAt)}" +
                        (comanda.openedBy?.let { "  •  Vendedor: $it" } ?: ""),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            Text(
                text = "R$ %.2f".format(comanda.total),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComandaDetail(
    comanda: ComandaSummary,
    viewModel: ComandaViewModel,
    pix: PixConfig,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val consumo by remember(comanda.id) { viewModel.itemsOf(comanda.id) }
        .collectAsState(initial = emptyList())
    val products by viewModel.products.collectAsState()
    val total = consumo.sumOf { it.unitPrice * it.quantity }

    var pendingRemoval by remember { mutableStateOf<PendingRemoval?>(null) }
    var showPayment by remember { mutableStateOf(false) }
    var showPix by remember { mutableStateOf(false) }
    var pickerCategory by remember { mutableStateOf<String?>(null) }
    val visibleProducts = products.filter { pickerCategory == null || it.category == pickerCategory }

    fun finish(method: String) {
        viewModel.closeComanda(comanda.id, method) { ok, msg ->
            if (ok) {
                onMessage("$msg\nTotal: R$ %.2f (${paymentLabel(method)})".format(total))
                onBack()
            } else {
                onMessage(msg)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(comanda.playerName, fontWeight = FontWeight.Bold)
                        Text("Celular: ${formatPhone(comanda.playerPhone)}", fontSize = 12.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Total da comanda", fontSize = 13.sp, color = Color.Gray)
                    Text(
                        "R$ %.2f".format(total),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Button(
                    onClick = { showPayment = true },
                    modifier = Modifier.height(50.dp)
                ) {
                    Text("FECHAR CONTA", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(padding)) {
            val compact = maxWidth < 600.dp
            var tab by rememberSaveable { mutableStateOf(0) }

            // Consumo lançado na comanda
            val consumoPane: @Composable (Modifier) -> Unit = { paneModifier ->
            Column(modifier = paneModifier) {
                if (!compact) {
                    Text("Consumo", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (consumo.isEmpty()) {
                    Text("Nenhum item lançado.", color = Color.Gray)
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(consumo, key = { it.id }) { item ->
                            ComandaItemRow(
                                item = item,
                                onRemoveOne = { pendingRemoval = PendingRemoval(item, all = false) },
                                onRemoveAll = { pendingRemoval = PendingRemoval(item, all = true) }
                            )
                        }
                    }
                }
            }

        }

            // Produtos para lançar na comanda
            val productPane: @Composable (Modifier) -> Unit = { paneModifier ->
            Column(modifier = paneModifier) {
                if (!compact) {
                    Text("Adicionar produto", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = pickerCategory == null,
                        onClick = { pickerCategory = null },
                        label = { Text("Todos") }
                    )
                    com.example.pdvasgard.data.Categories.all.forEach { cat ->
                        FilterChip(
                            selected = pickerCategory == cat,
                            onClick = { pickerCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    gridItems(visibleProducts, key = { it.id }) { product ->
                        ProductCard(
                            product = product,
                            onProductClick = {
                                viewModel.addProduct(comanda.id, product) { ok, msg -> if (!ok) onMessage(msg) }
                            }
                        )
                    }
                }
            }
        }

            if (compact) {
                // Celular: uma aba por vez, em tela cheia
                Column(modifier = Modifier.fillMaxSize()) {
                    TabRow(selectedTabIndex = tab) {
                        Tab(
                            selected = tab == 0,
                            onClick = { tab = 0 },
                            text = { Text("Consumo (${consumo.size})", fontWeight = FontWeight.SemiBold) }
                        )
                        Tab(
                            selected = tab == 1,
                            onClick = { tab = 1 },
                            text = { Text("Adicionar produto", fontWeight = FontWeight.SemiBold) }
                        )
                    }
                    if (tab == 0) {
                        consumoPane(Modifier.fillMaxSize().padding(12.dp))
                    } else {
                        productPane(Modifier.fillMaxSize().padding(12.dp))
                    }
                }
            } else {
                // Tablet: consumo e produtos lado a lado
                Row(modifier = Modifier.fillMaxSize()) {
                    consumoPane(Modifier.weight(0.4f).fillMaxHeight().padding(12.dp))
                    VerticalDivider(modifier = Modifier.fillMaxHeight())
                    productPane(Modifier.weight(0.6f).fillMaxHeight().padding(12.dp))
                }
            }
        }
    }

    pendingRemoval?.let { removal ->
        SupervisorPinDialog(
            title = if (removal.all) "Remover item" else "Remover uma unidade",
            description = "${removal.item.description} — exige PIN de supervisor.",
            onDismiss = { pendingRemoval = null },
            onConfirm = { pin, onError ->
                viewModel.removeFromComanda(removal.item, removal.all, pin) { ok, msg ->
                    if (ok) {
                        pendingRemoval = null
                        onMessage(msg)
                    } else {
                        onError(msg)
                    }
                }
            }
        )
    }

    if (showPayment) {
        PaymentDialog(
            total = total,
            onDismiss = { showPayment = false },
            onPick = { method ->
                showPayment = false
                if (method == ComandaViewModel.PAY_PIX) {
                    if (pix.isComplete) {
                        showPix = true
                    } else {
                        onMessage("Cadastre o Pix do campo na aba Config antes de receber por Pix.")
                    }
                } else {
                    finish(method)
                }
            }
        )
    }

    if (showPix) {
        PixDialog(
            comandaId = comanda.id,
            total = total,
            pix = pix,
            onDismiss = { showPix = false },
            onReceived = {
                showPix = false
                finish(ComandaViewModel.PAY_PIX)
            }
        )
    }
}

@Composable
private fun SupervisorPinDialog(
    title: String,
    description: String,
    onDismiss: () -> Unit,
    onConfirm: (pin: String, onError: (String) -> Unit) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(description, fontSize = 13.sp, color = Color.Gray)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("PIN do supervisor") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(pin) { error = it } }) { Text("Autorizar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun PaymentDialog(total: Double, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Forma de pagamento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Total: R$ %.2f".format(total), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                listOf(
                    ComandaViewModel.PAY_CASH,
                    ComandaViewModel.PAY_CREDIT,
                    ComandaViewModel.PAY_DEBIT,
                    ComandaViewModel.PAY_PIX
                ).forEach { method ->
                    Button(
                        onClick = { onPick(method) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(paymentLabel(method), fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun PixDialog(
    comandaId: Long,
    total: Double,
    pix: PixConfig,
    onDismiss: () -> Unit,
    onReceived: () -> Unit
) {
    val payload = remember(comandaId, total, pix) {
        Pix.payload(pix, total, "ASGARD$comandaId")
    }
    val qr = remember(payload) { QrCode.bitmap(payload, 600) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pix: R$ %.2f".format(total)) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    bitmap = qr.asImageBitmap(),
                    contentDescription = "QR Code Pix",
                    modifier = Modifier.size(260.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Peça para o jogador escanear no app do banco. Chave: ${pix.key}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        },
        confirmButton = {
            Button(onClick = onReceived) { Text("PAGAMENTO RECEBIDO") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Voltar") }
        }
    )
}

@Composable
private fun ComandaItemRow(
    item: ComandaItemEntity,
    onRemoveOne: () -> Unit,
    onRemoveAll: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.description, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    "${item.quantity} x R$ %.2f".format(item.unitPrice),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            Text(
                "R$ %.2f".format(item.unitPrice * item.quantity),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            IconButton(onClick = onRemoveOne, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Remove, contentDescription = "Remover uma unidade", tint = MaterialTheme.colorScheme.error)
            }
            IconButton(onClick = onRemoveAll, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Remover item inteiro", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private fun paymentLabel(method: String): String = when (method) {
    ComandaViewModel.PAY_CASH -> "Dinheiro"
    ComandaViewModel.PAY_CREDIT -> "Crédito"
    ComandaViewModel.PAY_DEBIT -> "Débito"
    ComandaViewModel.PAY_PIX -> "Pix"
    else -> method
}

private fun formatTime(millis: Long): String =
    SimpleDateFormat("HH:mm", Locale.forLanguageTag("pt-BR")).format(Date(millis))
