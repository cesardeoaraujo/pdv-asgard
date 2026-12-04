package com.example.pdvasgard.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pdvasgard.data.Categories
import com.example.pdvasgard.data.ComandaItemEntity
import com.example.pdvasgard.data.ComandaSummary
import com.example.pdvasgard.data.TYPE_PLAYER
import com.example.pdvasgard.data.TYPE_VISITOR
import com.example.pdvasgard.ui.components.AsgardBanner
import com.example.pdvasgard.ui.components.AsgardCard
import com.example.pdvasgard.ui.components.AsgardChip
import com.example.pdvasgard.ui.components.AsgardDangerButton
import com.example.pdvasgard.ui.components.AsgardDialog
import com.example.pdvasgard.ui.components.AsgardErrorText
import com.example.pdvasgard.ui.components.AsgardPrimaryButton
import com.example.pdvasgard.ui.components.AsgardSecondaryButton
import com.example.pdvasgard.ui.components.AsgardSheet
import com.example.pdvasgard.ui.components.AsgardTabs
import com.example.pdvasgard.ui.components.AsgardTextField
import com.example.pdvasgard.ui.components.AsgardTopBar
import com.example.pdvasgard.ui.components.EmptyState
import com.example.pdvasgard.ui.components.InitialsAvatar
import com.example.pdvasgard.ui.components.MoneyText
import com.example.pdvasgard.ui.components.StatCard
import com.example.pdvasgard.ui.components.AsgardStamp
import com.example.pdvasgard.ui.theme.CutShape
import com.example.pdvasgard.ui.theme.DangerText
import com.example.pdvasgard.ui.theme.Orange
import com.example.pdvasgard.ui.theme.QrFrame
import com.example.pdvasgard.ui.theme.TextMuted
import com.example.pdvasgard.ui.theme.TextPrimary
import com.example.pdvasgard.ui.theme.asgardColors
import com.example.pdvasgard.util.Pix
import com.example.pdvasgard.util.PixConfig
import com.example.pdvasgard.util.QrCode
import com.example.pdvasgard.util.ReportPdf
import com.example.pdvasgard.util.ReportShare
import com.example.pdvasgard.util.formatBrl
import com.example.pdvasgard.util.formatPhone
import com.example.pdvasgard.viewmodel.ComandaViewModel
import com.example.pdvasgard.viewmodel.OperatorViewModel
import com.example.pdvasgard.viewmodel.cents
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class PendingRemoval(val item: ComandaItemEntity, val all: Boolean)

/** Dados da comanda recém-fechada, para a sheet de confirmação. */
private class ClosedInfo(val name: String, val total: Double, val method: String?, val message: String)

@Composable
fun ComandasScreen(viewModel: ComandaViewModel, operatorViewModel: OperatorViewModel) {
    val comandas by viewModel.openComandas.collectAsState()
    val pix by operatorViewModel.pix.collectAsState()
    val operator by operatorViewModel.currentOperator.collectAsState()
    val dayOpen by viewModel.isDayOpen.collectAsState()
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var message by remember { mutableStateOf("") }
    var closed by remember { mutableStateOf<ClosedInfo?>(null) }

    val selected = comandas.find { it.id == selectedId }
    if (selectedId != null && selected != null) {
        ComandaDetail(
            comanda = selected,
            viewModel = viewModel,
            pix = pix,
            onBack = { selectedId = null },
            onMessage = { message = it },
            onClosed = { closed = it }
        )
    } else {
        ComandasList(
            comandas = comandas,
            viewModel = viewModel,
            pix = pix,
            operatorName = operator?.name,
            dayOpen = dayOpen,
            onOpen = { selectedId = it },
            onMessage = { message = it }
        )
    }

    if (message.isNotBlank()) {
        AsgardDialog(
            onDismissRequest = { message = "" },
            title = "PDV Asgard",
            text = { Text(message, style = MaterialTheme.typography.bodyLarge, color = TextPrimary) },
            confirmButton = { AsgardPrimaryButton(text = "OK", onClick = { message = "" }) }
        )
    }

    closed?.let { info ->
        ClosedSheet(info = info, onDismiss = { closed = null })
    }
}

@Composable
private fun ComandasList(
    comandas: List<ComandaSummary>,
    viewModel: ComandaViewModel,
    pix: PixConfig,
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
    var newOnList by remember { mutableStateOf(false) }
    var newType by remember { mutableStateOf(TYPE_PLAYER) }
    var newMethod by remember { mutableStateOf<String?>(null) }
    var showPixOpen by remember { mutableStateOf(false) }
    var pixReference by remember { mutableStateOf("") }
    val products by viewModel.products.collectAsState()
    val rental = products.firstOrNull { it.name == ComandaViewModel.rentalProductName(newOnList) }

    // Abre a comanda com a forma de pagamento escolhida (null para visitante)
    fun submitOpen(method: String?) {
        viewModel.openComanda(newName, newPhone, newType, newOnList, method) { id, msg ->
            if (id != null) {
                showNew = false
                onOpen(id)
            } else {
                newError = msg
            }
        }
    }

    val q = query.trim()
    val digits = q.filter { it.isDigit() }
    val filtered = comandas.filter {
        q.isEmpty() ||
            it.playerName.contains(q, ignoreCase = true) ||
            (digits.isNotEmpty() && it.playerPhone.contains(digits))
    }
    val totalOpen = comandas.sumOf { it.total }

    Column(modifier = Modifier.fillMaxSize()) {
        AsgardTopBar(
            title = "Comandas do dia",
            subtitle = operatorName?.let { "Vendedor: $it" } ?: "Nenhum vendedor selecionado na aba Config",
            stamp = {
                AsgardStamp(
                    text = if (dayOpen) "Dia aberto" else "Dia fechado",
                    color = if (dayOpen) asgardColors.success else asgardColors.danger
                )
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (!dayOpen) {
                AsgardCard(borderColor = asgardColors.danger) {
                    Text(
                        "Dia fechado. Abra o dia na aba Dia para lançar comandas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DangerText
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            AsgardTextField(
                value = query,
                onValueChange = { query = it },
                label = "Buscar por nome ou celular",
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard(
                    label = "Abertas",
                    value = "${comandas.size}",
                    modifier = Modifier.weight(1f),
                    valueColor = TextPrimary
                )
                StatCard(
                    label = "Total em aberto",
                    value = formatBrl(totalOpen),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.Groups,
                    message = if (comandas.isEmpty()) {
                        "Nenhuma comanda aberta. Toque em 'Nova comanda'."
                    } else {
                        "Nenhuma comanda encontrada."
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { comanda ->
                        ComandaCard(comanda = comanda, onClick = { onOpen(comanda.id) })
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
                text = "Nova comanda",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (!dayOpen) {
                        onMessage("Abra o dia na aba Dia antes de abrir comandas.")
                    } else {
                        newName = ""
                        newPhone = ""
                        newError = ""
                        newOnList = false
                        newType = TYPE_PLAYER
                        newMethod = null
                        showNew = true
                    }
                }
            )
        }
    }

    if (showPixOpen) {
        // Pix do aluguel: a comanda só é criada depois que o jogador confirma o pagamento
        PixSheet(
            reference = pixReference,
            total = rental?.price ?: 0.0,
            pix = pix,
            onDismiss = { showPixOpen = false },
            onReceived = {
                showPixOpen = false
                submitOpen(ComandaViewModel.PAY_PIX)
            }
        )
    }

    if (showNew && !showPixOpen) {
        AsgardSheet(onDismissRequest = { showNew = false }, title = "Nova comanda") {
            // Tipo: jogador paga o aluguel agora; visitante só consome
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AsgardChip(
                    text = "Jogador",
                    selected = newType == TYPE_PLAYER,
                    onClick = { newType = TYPE_PLAYER; newError = "" }
                )
                AsgardChip(
                    text = "Visitante",
                    selected = newType == TYPE_VISITOR,
                    onClick = { newType = TYPE_VISITOR; newError = ""; newOnList = false; newMethod = null }
                )
            }
            AsgardTextField(
                value = newName,
                onValueChange = { newName = it },
                label = if (newType == TYPE_VISITOR) "Nome do visitante" else "Nome do jogador"
            )
            AsgardTextField(
                value = newPhone,
                onValueChange = { newPhone = it },
                label = if (newType == TYPE_VISITOR) "Celular (opcional)" else "Celular",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )

            if (newType == TYPE_PLAYER) {
            // Escolha da tarifa: jogador na lista usa o preço "Aluguel do campo (lista)"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { newOnList = !newOnList },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = newOnList,
                    onCheckedChange = { newOnList = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = Orange,
                        uncheckedColor = TextMuted,
                        checkmarkColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
                Text(
                    "Jogador na lista",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
            }

            // Bloco oliva com o aluguel lançado automaticamente, conforme a escolha acima
            val blockShape = MaterialTheme.shapes.medium
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(blockShape)
                    .background(asgardColors.olive)
                    .border(1.dp, asgardColors.oliveBorder, blockShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "LANÇADO AUTOMATICAMENTE",
                    style = MaterialTheme.typography.labelSmall,
                    color = asgardColors.oliveText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        rental?.name ?: ComandaViewModel.rentalProductName(newOnList),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    MoneyText(
                        amount = rental?.price ?: 0.0,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            // Forma de pagamento do aluguel: obrigatória para jogador
            Text(
                "FORMA DE PAGAMENTO DO ALUGUEL",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    ComandaViewModel.PAY_CASH,
                    ComandaViewModel.PAY_CREDIT,
                    ComandaViewModel.PAY_DEBIT,
                    ComandaViewModel.PAY_PIX
                ).forEach { method ->
                    AsgardChip(
                        text = ComandaViewModel.methodLabel(method),
                        selected = newMethod == method,
                        onClick = { newMethod = method; newError = "" }
                    )
                }
            }
            }

            if (newError.isNotBlank()) {
                AsgardErrorText(newError)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AsgardSecondaryButton(
                    text = "Cancelar",
                    onClick = { showNew = false },
                    modifier = Modifier.weight(1f)
                )
                AsgardPrimaryButton(
                    text = "Abrir",
                    modifier = Modifier.weight(2f),
                    onClick = {
                        val error = viewModel.validateOpening(newName, newPhone, newType, newMethod)
                        when {
                            error != null -> newError = error
                            newType == TYPE_PLAYER && newMethod == ComandaViewModel.PAY_PIX -> {
                                if (pix.isComplete) {
                                    newError = ""
                                    pixReference = "ASGARD${System.currentTimeMillis()}"
                                    showPixOpen = true
                                } else {
                                    newError = "Cadastre o Pix do campo na aba Config antes de receber por Pix."
                                }
                            }
                            else -> submitOpen(if (newType == TYPE_PLAYER) newMethod else null)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ComandaCard(comanda: ComandaSummary, onClick: () -> Unit) {
    AsgardCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialsAvatar(name = comanda.playerName)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    comanda.playerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    (if (comanda.type == TYPE_VISITOR) "Visitante" else formatPhone(comanda.playerPhone)) +
                        "  •  ${formatTime(comanda.openedAt)}" +
                        (comanda.openedBy?.let { "  •  $it" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            MoneyText(amount = comanda.total, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun ComandaDetail(
    comanda: ComandaSummary,
    viewModel: ComandaViewModel,
    pix: PixConfig,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
    onClosed: (ClosedInfo) -> Unit
) {
    val consumo by remember(comanda.id) { viewModel.itemsOf(comanda.id) }
        .collectAsState(initial = emptyList())
    val products by viewModel.products.collectAsState()
    val total = consumo.sumOf { it.unitPrice * it.quantity }

    var pendingRemoval by remember { mutableStateOf<PendingRemoval?>(null) }
    var showPayment by remember { mutableStateOf(false) }
    var showPix by remember { mutableStateOf(false) }
    var pickerCategory by remember { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf(0) }
    // Banner de confirmação ao lançar produto ou serviço
    var bannerText by remember { mutableStateOf("") }
    var bannerVisible by remember { mutableStateOf(false) }
    var addCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(addCount) {
        if (addCount > 0) {
            delay(2500)
            bannerVisible = false
        }
    }
    // Pagamentos da comanda (aluguel, saldo, devoluções) e o que ainda falta pagar
    val payments by remember(comanda.id) { viewModel.paymentsOf(comanda.id) }
        .collectAsState(initial = emptyList())
    val paid = payments.sumOf { it.amount }
    val balance = total - paid

    // Aluguel não entra na lista de produtos: é lançado na abertura da comanda
    val visibleProducts = products.filter {
        !ComandaViewModel.isRentalProduct(it.name) &&
            (pickerCategory == null || it.category == pickerCategory)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun exportReport() {
        scope.launch {
            try {
                val report = viewModel.buildComandaReport(comanda.id) ?: return@launch
                val file = withContext(Dispatchers.IO) {
                    ReportShare.comandaReportFile(context, comanda.id).also { ReportPdf.writeComanda(report, it) }
                }
                ReportShare.share(context, file, "Relatório da comanda")
            } catch (e: Exception) {
                onMessage("Erro ao gerar o relatório: ${e.localizedMessage}")
            }
        }
    }

    fun finish(method: String?) {
        viewModel.closeComanda(comanda.id, method) { ok, msg ->
            if (ok) {
                val lastMethod = method ?: payments.lastOrNull { it.amount > 0 }?.method
                onClosed(ClosedInfo(comanda.playerName, total, lastMethod, msg))
                onBack()
            } else {
                onMessage(msg)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AsgardTopBar(
            title = comanda.playerName,
            subtitle = listOfNotNull(
                if (comanda.type == TYPE_VISITOR) "Visitante" else null,
                comanda.playerPhone.takeIf { it.isNotBlank() }?.let { "Celular: ${formatPhone(it)}" }
            ).joinToString("  •  "),
            onBack = onBack,
            actions = {
                IconButton(onClick = { exportReport() }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = "Gerar relatório da comanda",
                        tint = TextPrimary,
                    )
                }
            }
        )

        Box(modifier = Modifier
            .weight(1f)
            .fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val compact = maxWidth < 600.dp

            // Consumo lançado na comanda
            val consumoPane: @Composable (Modifier) -> Unit = { paneModifier ->
                Column(modifier = paneModifier) {
                    if (!compact) {
                        PaneTitle("Consumo")
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (consumo.isEmpty()) {
                        EmptyState(
                            icon = Icons.Default.Inventory,
                            message = "Nenhum item lançado. Escolha produtos ao lado."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        PaneTitle("Adicionar produto")
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AsgardChip(
                            text = "Todos",
                            selected = pickerCategory == null,
                            onClick = { pickerCategory = null }
                        )
                        Categories.all.forEach { cat ->
                            AsgardChip(
                                text = cat,
                                selected = pickerCategory == cat,
                                onClick = { pickerCategory = cat }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(160.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        gridItems(visibleProducts, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                onProductClick = {
                                    viewModel.addProduct(comanda.id, product) { ok, msg ->
                                        if (ok) {
                                            bannerText = "${product.name} adicionado à comanda"
                                            bannerVisible = true
                                            addCount++
                                        } else {
                                            onMessage(msg)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (compact) {
                // Celular: uma aba por vez, em tela cheia
                Column(modifier = Modifier.fillMaxSize()) {
                    AsgardTabs(
                        tabs = listOf("Consumo (${consumo.size})", "Adicionar produto"),
                        selectedIndex = tab,
                        onSelect = { tab = it }
                    )
                    if (tab == 0) {
                        consumoPane(Modifier.weight(1f).fillMaxWidth().padding(12.dp))
                    } else {
                        productPane(Modifier.weight(1f).fillMaxWidth().padding(12.dp))
                    }
                }
            } else {
                // Tablet: consumo e produtos lado a lado
                Row(modifier = Modifier.fillMaxSize()) {
                    consumoPane(Modifier.weight(0.4f).fillMaxHeight().padding(12.dp))
                    VerticalDivider(modifier = Modifier.fillMaxHeight(), color = asgardColors.border)
                    productPane(Modifier.weight(0.6f).fillMaxHeight().padding(12.dp))
                }
            }
        }

        // Banner no topo da área de lançamento; não intercepta toques fora dele
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = bannerVisible,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
            ) {
                AsgardBanner(text = bannerText)
            }
        }
        }

        // Rodapé fixo: total e fechamento da conta
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(asgardColors.surfaceAlt)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Total da comanda",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                MoneyText(amount = total, style = MaterialTheme.typography.displaySmall)
            }
            Spacer(modifier = Modifier.width(12.dp))
            AsgardPrimaryButton(
                text = "Fechar conta",
                onClick = {
                    // Saldo zero (aluguel já pago e sem consumo, ou visitante sem consumo): fecha sem cobrança
                    if (cents(balance) > 0) showPayment = true else finish(null)
                }
            )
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
        PaymentSheet(
            total = balance,
            paid = paid,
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
        PixSheet(
            reference = "ASGARD${comanda.id}",
            total = balance,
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
private fun PaneTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary
    )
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
    AsgardDialog(
        onDismissRequest = onDismiss,
        title = title,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                AsgardTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = "PIN do supervisor",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation()
                )
                if (error.isNotBlank()) {
                    AsgardErrorText(error)
                }
            }
        },
        confirmButton = {
            AsgardDangerButton(text = "Autorizar", onClick = { onConfirm(pin) { error = it } })
        },
        dismissButton = {
            AsgardSecondaryButton(text = "Cancelar", onClick = onDismiss)
        }
    )
}

@Composable
private fun PaymentSheet(total: Double, paid: Double, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val options: List<Triple<String, String, ImageVector>> = listOf(
        Triple(ComandaViewModel.PAY_CASH, "Dinheiro", Icons.Default.Payments),
        Triple(ComandaViewModel.PAY_CREDIT, "Crédito", Icons.Default.CreditCard),
        Triple(ComandaViewModel.PAY_DEBIT, "Débito", Icons.Default.AccountBalance),
        Triple(ComandaViewModel.PAY_PIX, "Pix", Icons.Default.QrCode),
    )
    AsgardSheet(onDismissRequest = onDismiss, title = "Forma de pagamento") {
        Text(
            if (paid > 0) "Saldo a pagar (já pago ${formatBrl(paid)})" else "Total",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        MoneyText(amount = total, style = MaterialTheme.typography.displaySmall)
        options.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { (method, label, icon) ->
                    PaymentOption(
                        label = label,
                        icon = icon,
                        highlighted = method == ComandaViewModel.PAY_PIX,
                        modifier = Modifier.weight(1f),
                        onClick = { onPick(method) }
                    )
                }
            }
        }
        AsgardSecondaryButton(
            text = "Cancelar",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PaymentOption(
    label: String,
    icon: ImageVector,
    highlighted: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    AsgardCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(16.dp),
        borderColor = if (highlighted) Orange else asgardColors.border
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (highlighted) Orange else asgardColors.oliveText,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
    }
}

@Composable
private fun PixSheet(
    reference: String,
    total: Double,
    pix: PixConfig,
    onDismiss: () -> Unit,
    onReceived: () -> Unit
) {
    val payload = remember(reference, total, pix) {
        Pix.payload(pix, total, reference)
    }
    val qr = remember(payload) { QrCode.bitmap(payload, 600) }
    AsgardSheet(onDismissRequest = onDismiss, title = "Pix") {
        MoneyText(amount = total, style = MaterialTheme.typography.displaySmall)
        // Quadro branco com margem: o leitor do banco precisa de contraste
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(QrFrame)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = qr.asImageBitmap(),
                contentDescription = "QR Code Pix",
                modifier = Modifier.size(260.dp)
            )
        }
        Text(
            "Peça para o jogador escanear no app do banco. Chave: ${pix.key}",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
        AsgardPrimaryButton(
            text = "Pagamento recebido",
            onClick = onReceived,
            modifier = Modifier.fillMaxWidth()
        )
        AsgardSecondaryButton(
            text = "Voltar",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Confirmação do fechamento: selo verde chanfrado, valor em verde e forma de pagamento. */
@Composable
private fun ClosedSheet(info: ClosedInfo, onDismiss: () -> Unit) {
    AsgardSheet(onDismissRequest = onDismiss, title = "Comanda fechada") {
        Box(
            modifier = Modifier
                .clip(CutShape)
                .background(asgardColors.success)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "PAGA",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        Text(
            info.name,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        MoneyText(
            amount = info.total,
            style = MaterialTheme.typography.displaySmall,
            color = asgardColors.success
        )
        Text(
            if (info.method == null) "Sem cobrança: saldo zerado" else "Forma de pagamento: ${paymentLabel(info.method)}",
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )
        if (info.message.isNotBlank()) {
            Text(
                info.message,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
        AsgardPrimaryButton(
            text = "OK",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ComandaItemRow(
    item: ComandaItemEntity,
    onRemoveOne: () -> Unit,
    onRemoveAll: () -> Unit
) {
    AsgardCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.description,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${item.quantity} x ${formatBrl(item.unitPrice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            MoneyText(
                amount = item.unitPrice * item.quantity,
                style = MaterialTheme.typography.titleMedium
            )
            IconButton(onClick = onRemoveOne, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Remove, contentDescription = "Remover uma unidade", tint = DangerText)
            }
            IconButton(onClick = onRemoveAll, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Remover item inteiro", tint = DangerText)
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
