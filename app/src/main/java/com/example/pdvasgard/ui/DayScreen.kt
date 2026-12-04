package com.example.pdvasgard.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.pdvasgard.data.TYPE_VISITOR
import com.example.pdvasgard.data.WorkDayEntity
import com.example.pdvasgard.ui.components.AsgardCard
import com.example.pdvasgard.ui.components.AsgardDialog
import com.example.pdvasgard.ui.components.AsgardErrorText
import com.example.pdvasgard.ui.components.AsgardPrimaryButton
import com.example.pdvasgard.ui.components.AsgardSecondaryButton
import com.example.pdvasgard.ui.components.AsgardSheet
import com.example.pdvasgard.ui.components.AsgardStamp
import com.example.pdvasgard.ui.components.AsgardTextField
import com.example.pdvasgard.ui.components.AsgardTopBar
import com.example.pdvasgard.ui.components.EmptyState
import com.example.pdvasgard.ui.components.MoneyText
import com.example.pdvasgard.ui.components.StatCard
import com.example.pdvasgard.ui.theme.DangerText
import com.example.pdvasgard.ui.theme.TextMuted
import com.example.pdvasgard.ui.theme.TextPrimary
import com.example.pdvasgard.ui.theme.asgardColors
import com.example.pdvasgard.util.ReportPdf
import com.example.pdvasgard.util.ReportShare
import com.example.pdvasgard.util.formatBrl
import com.example.pdvasgard.util.formatPhone
import com.example.pdvasgard.viewmodel.ComandaViewModel
import com.example.pdvasgard.viewmodel.DayReport
import com.example.pdvasgard.viewmodel.DayViewModel
import com.example.pdvasgard.viewmodel.ReportComanda
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val pt = Locale.forLanguageTag("pt-BR")
private val dateFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", pt)
private val dayFmt = SimpleDateFormat("dd/MM/yyyy", pt)
private val timeFmt = SimpleDateFormat("HH:mm", pt)

@Composable
fun DayScreen(viewModel: DayViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val openDay by viewModel.openDay.collectAsState()
    val closedDays by viewModel.closedDays.collectAsState()
    val openCount by viewModel.openComandasCount.collectAsState()

    var preview by remember { mutableStateOf<DayReport?>(null) }
    var showOpen by remember { mutableStateOf(false) }
    var showClose by remember { mutableStateOf(false) }
    var auditDayId by remember { mutableStateOf<Long?>(null) }

    // Prévia do dia aberto: recalculada quando o dia muda ou uma comanda abre/fecha
    LaunchedEffect(openDay?.id, openCount) {
        preview = openDay?.let { viewModel.buildReport(it.id) }
    }

    fun export(dayId: Long) {
        scope.launch {
            try {
                val report = viewModel.buildReport(dayId) ?: return@launch
                val file = withContext(Dispatchers.IO) {
                    ReportShare.reportFile(context, dayId).also { ReportPdf.write(report, it) }
                }
                ReportShare.share(context, file)
            } catch (e: Exception) {
                Toast.makeText(context, "Erro ao gerar o relatório: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun exportComanda(comandaId: Long) {
        scope.launch {
            try {
                val report = viewModel.buildComandaReport(comandaId) ?: return@launch
                val file = withContext(Dispatchers.IO) {
                    ReportShare.comandaReportFile(context, comandaId).also { ReportPdf.writeComanda(report, it) }
                }
                ReportShare.share(context, file, "Relatório da comanda")
            } catch (e: Exception) {
                Toast.makeText(context, "Erro ao gerar o relatório: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val day = openDay
    Column(modifier = Modifier.fillMaxSize()) {
        AsgardTopBar(
            title = "Dia",
            subtitle = "Abertura e fechamento",
            stamp = {
                AsgardStamp(
                    text = if (day != null) "Dia aberto" else "Dia fechado",
                    color = if (day != null) asgardColors.success else asgardColors.danger
                )
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Bloco oliva: faturamento em destaque, abertura e troco
            item {
                OliveBlock {
                    if (day != null) {
                        val p = preview
                        Text(
                            "FATURAMENTO DO DIA",
                            style = MaterialTheme.typography.labelSmall,
                            color = asgardColors.oliveText
                        )
                        MoneyText(
                            amount = p?.total ?: 0.0,
                            style = MaterialTheme.typography.displayMedium
                        )
                        Text(
                            "Aberto em ${dateFmt.format(Date(day.openedAt))} por ${day.openedBy}",
                            style = MaterialTheme.typography.bodySmall,
                            color = asgardColors.oliveText
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Troco inicial: ",
                                style = MaterialTheme.typography.bodySmall,
                                color = asgardColors.oliveText
                            )
                            MoneyText(
                                amount = day.openingCash ?: 0.0,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            "Comandas abertas: $openCount",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (openCount > 0) DangerText else asgardColors.oliveText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AsgardSecondaryButton(
                                text = "Relatório PDF",
                                onClick = { export(day.id) },
                                modifier = Modifier.weight(1f)
                            )
                            AsgardPrimaryButton(
                                text = "Fechar dia",
                                onClick = { showClose = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        AsgardSecondaryButton(
                            text = "Comandas do dia",
                            onClick = { auditDayId = day.id },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            "Abra o dia para começar a lançar comandas.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        AsgardPrimaryButton(
                            text = "Abrir dia",
                            onClick = { showOpen = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (day != null) {
                val p = preview
                val expectedCash = p?.expectedCash ?: (day.openingCash ?: 0.0)
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard(
                            label = "Comandas fechadas",
                            value = "${p?.comandas?.size ?: 0}",
                            modifier = Modifier.weight(1f),
                            valueColor = TextPrimary
                        )
                        StatCard(
                            label = "Dinheiro esperado",
                            value = formatBrl(expectedCash),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Text(
                        "Jogadores: ${p?.playerCount ?: 0}   •   Visitantes: ${p?.visitorCount ?: 0}   •   " +
                            "Fecharam zeradas: ${p?.zeroedCount ?: 0}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                item {
                    AsgardCard {
                        Text(
                            "POR FORMA DE PAGAMENTO",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        listOf(
                            ComandaViewModel.PAY_CASH to "Dinheiro",
                            ComandaViewModel.PAY_CREDIT to "Crédito",
                            ComandaViewModel.PAY_DEBIT to "Débito",
                            ComandaViewModel.PAY_PIX to "Pix"
                        ).forEach { (method, label) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                                MoneyText(
                                    amount = p?.byPayment?.get(method) ?: 0.0,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "DIAS FECHADOS",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
            if (closedDays.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Default.DateRange,
                        message = "Nenhum dia fechado ainda."
                    )
                }
            }
            items(closedDays, key = { it.id }) { closedDay ->
                ClosedDayRow(
                    day = closedDay,
                    onComandas = { auditDayId = closedDay.id },
                    onPdf = { export(closedDay.id) }
                )
            }
        }
    }

    if (showOpen) {
        OpenDayDialog(
            onDismiss = { showOpen = false },
            onConfirm = { cash, onError ->
                viewModel.openDay(cash) { ok, msg ->
                    if (ok) {
                        showOpen = false
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    } else {
                        onError(msg)
                    }
                }
            }
        )
    }

    auditDayId?.let { id ->
        ComandasOfDaySheet(
            dayId = id,
            viewModel = viewModel,
            onDismiss = { auditDayId = null },
            onExport = { comandaId -> exportComanda(comandaId) }
        )
    }

    if (showClose && day != null) {
        CloseDaySheet(
            day = day,
            report = preview,
            openCount = openCount,
            onDismiss = { showClose = false },
            onConfirm = { counted, onError ->
                viewModel.closeDay(counted) { dayId, msg ->
                    if (dayId != null) {
                        showClose = false
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        export(dayId)
                    } else {
                        onError(msg)
                    }
                }
            }
        )
    }
}

/** Bloco de destaque em oliva, com borda oliva. */
@Composable
private fun OliveBlock(content: @Composable ColumnScope.() -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(asgardColors.olive)
            .border(1.dp, asgardColors.oliveBorder, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
private fun ClosedDayRow(day: WorkDayEntity, onComandas: () -> Unit, onPdf: () -> Unit) {
    AsgardCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    dayFmt.format(Date(day.openedAt)),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    "Aberto por ${day.openedBy}" +
                        (day.closedBy?.let { " • Fechado por $it" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AsgardSecondaryButton(text = "Comandas", onClick = onComandas)
                AsgardSecondaryButton(text = "Relatório PDF", onClick = onPdf)
            }
        }
    }
}

/** Lista as comandas fechadas de um dia para auditoria. Tocar numa comanda gera o PDF dela. */
@Composable
private fun ComandasOfDaySheet(
    dayId: Long,
    viewModel: DayViewModel,
    onDismiss: () -> Unit,
    onExport: (Long) -> Unit
) {
    var comandas by remember(dayId) { mutableStateOf<List<ReportComanda>?>(null) }
    LaunchedEffect(dayId) { comandas = viewModel.closedComandasOf(dayId) }

    AsgardSheet(onDismissRequest = onDismiss, title = "Comandas do dia") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val list = comandas
            when {
                list == null -> Text("Carregando...", color = TextMuted)
                list.isEmpty() -> Text("Nenhuma comanda fechada neste dia.", color = TextMuted)
                else -> {
                    Text(
                        "Toque em uma comanda para gerar o relatório PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    list.forEach { rc ->
                        val c = rc.comanda
                        AsgardCard(onClick = { onExport(c.id) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.playerName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "${if (c.type == TYPE_VISITOR) "Visitante" else formatPhone(c.playerPhone)} • " +
                                            "${timeFmt.format(Date(c.closedAt ?: c.openedAt))} • " +
                                            "${paymentName(c.paymentMethod)} • ${c.openedBy ?: "-"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                MoneyText(amount = rc.total, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun paymentName(method: String?): String = when (method) {
    ComandaViewModel.PAY_CASH -> "Dinheiro"
    ComandaViewModel.PAY_CREDIT -> "Crédito"
    ComandaViewModel.PAY_DEBIT -> "Débito"
    ComandaViewModel.PAY_PIX -> "Pix"
    else -> "-"
}

@Composable
private fun OpenDayDialog(
    onDismiss: () -> Unit,
    onConfirm: (openingCash: Double?, onError: (String) -> Unit) -> Unit
) {
    var cashText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AsgardDialog(
        onDismissRequest = onDismiss,
        title = "Abrir o dia",
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AsgardTextField(
                    value = cashText,
                    onValueChange = { cashText = it },
                    label = "Troco inicial em caixa (R$)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Text(
                    "Deixe em branco se não houver troco. O vendedor do turno será registrado como responsável pela abertura.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                if (error.isNotBlank()) {
                    AsgardErrorText(error)
                }
            }
        },
        confirmButton = {
            AsgardPrimaryButton(
                text = "Abrir dia",
                onClick = { onConfirm(cashText.replace(",", ".").toDoubleOrNull()) { error = it } }
            )
        },
        dismissButton = {
            AsgardSecondaryButton(text = "Cancelar", onClick = onDismiss)
        }
    )
}

@Composable
private fun CloseDaySheet(
    day: WorkDayEntity,
    report: DayReport?,
    openCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (countedCash: Double?, onError: (String) -> Unit) -> Unit
) {
    var countedText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val expected = report?.expectedCash ?: (day.openingCash ?: 0.0)
    val counted = countedText.replace(",", ".").toDoubleOrNull()

    AsgardSheet(onDismissRequest = onDismiss, title = "Fechar o dia") {
        if (openCount > 0) {
            AsgardErrorText(
                "Há $openCount comanda(s) aberta(s). Feche todas antes de fechar o dia."
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Faturamento", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                MoneyText(amount = report?.total ?: 0.0, style = MaterialTheme.typography.titleLarge)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Dinheiro esperado", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                MoneyText(amount = expected, style = MaterialTheme.typography.titleLarge)
            }
        }

        AsgardTextField(
            value = countedText,
            onValueChange = { countedText = it },
            label = "Dinheiro contado no caixa (R$)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )

        if (counted != null) {
            CashDifference(difference = counted - expected)
        }

        Text(
            "Ao fechar, o relatório em PDF é gerado para imprimir ou compartilhar.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
        if (error.isNotBlank()) {
            AsgardErrorText(error)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AsgardSecondaryButton(
                text = "Cancelar",
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            AsgardPrimaryButton(
                text = "Fechar dia",
                onClick = { onConfirm(counted) { error = it } },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Diferença entre o contado e o esperado. Apenas exibição: não bloqueia o fechamento.
 * Sempre com texto e ícone, nunca só pela cor.
 */
@Composable
private fun CashDifference(difference: Double) {
    val cents = kotlin.math.round(difference * 100).toLong()
    val (text, color, icon) = when {
        cents == 0L -> Triple("Caixa confere", asgardColors.success, Icons.Default.CheckCircle)
        cents > 0L -> Triple(
            "Sobra de ${formatBrl(abs(cents) / 100.0)}",
            asgardColors.warning,
            Icons.Default.Warning
        )
        else -> Triple(
            "Falta de ${formatBrl(abs(cents) / 100.0)}",
            DangerText,
            Icons.Default.Warning
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = color
        )
    }
}
