package com.example.pdvasgard.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pdvasgard.data.WorkDayEntity
import com.example.pdvasgard.util.ReportPdf
import com.example.pdvasgard.util.ReportShare
import com.example.pdvasgard.viewmodel.ComandaViewModel
import com.example.pdvasgard.viewmodel.DayReport
import com.example.pdvasgard.viewmodel.DayViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val pt = Locale.forLanguageTag("pt-BR")
private val dateFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", pt)
private val dayFmt = SimpleDateFormat("dd/MM/yyyy", pt)

@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Abertura e fechamento do dia", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (openDay != null) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (openDay != null) "DIA ABERTO" else "DIA FECHADO",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        val day = openDay
                        if (day != null) {
                            Text("Aberto em ${dateFmt.format(Date(day.openedAt))} por ${day.openedBy}")
                            Text("Troco inicial: R$ ${"%.2f".format(day.openingCash ?: 0.0)}")
                            Text(
                                "Comandas abertas: $openCount",
                                color = if (openCount > 0) MaterialTheme.colorScheme.error else Color.Unspecified
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { export(day.id) }, modifier = Modifier.height(50.dp)) {
                                    Text("RELATÓRIO PDF", fontWeight = FontWeight.Bold)
                                }
                                Button(onClick = { showClose = true }, modifier = Modifier.height(50.dp)) {
                                    Text("FECHAR DIA", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Text("Abra o dia para começar a lançar comandas.")
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(onClick = { showOpen = true }, modifier = Modifier.height(50.dp)) {
                                Text("ABRIR DIA", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (openDay != null) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Resumo até agora", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            val p = preview
                            Text("Comandas fechadas: ${p?.comandas?.size ?: 0}")
                            Text(
                                "Faturamento: R$ ${"%.2f".format(p?.total ?: 0.0)}",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            listOf(
                                ComandaViewModel.PAY_CASH to "Dinheiro",
                                ComandaViewModel.PAY_CREDIT to "Crédito",
                                ComandaViewModel.PAY_DEBIT to "Débito",
                                ComandaViewModel.PAY_PIX to "Pix"
                            ).forEach { (method, label) ->
                                Text("$label: R$ ${"%.2f".format(p?.byPayment?.get(method) ?: 0.0)}", fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            item {
                Text("Dias fechados", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            if (closedDays.isEmpty()) {
                item { Text("Nenhum dia fechado ainda.", color = Color.Gray) }
            }
            items(closedDays, key = { it.id }) { day ->
                ClosedDayRow(day = day, onPdf = { export(day.id) })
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

    val day = openDay
    if (showClose && day != null) {
        CloseDayDialog(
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

@Composable
private fun ClosedDayRow(day: WorkDayEntity, onPdf: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(dayFmt.format(Date(day.openedAt)), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "Aberto por ${day.openedBy}" +
                        (day.closedBy?.let { " • Fechado por $it" } ?: ""),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            OutlinedButton(onClick = onPdf) {
                Text("RELATÓRIO PDF")
            }
        }
    }
}

@Composable
private fun OpenDayDialog(
    onDismiss: () -> Unit,
    onConfirm: (openingCash: Double?, onError: (String) -> Unit) -> Unit
) {
    var cashText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Abrir o dia") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = cashText,
                    onValueChange = { cashText = it },
                    label = { Text("Troco inicial em caixa (R$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Deixe em branco se não houver troco. O vendedor do turno será registrado como responsável pela abertura.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(cashText.replace(",", ".").toDoubleOrNull()) { error = it }
            }) { Text("ABRIR DIA") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun CloseDayDialog(
    day: WorkDayEntity,
    report: DayReport?,
    openCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (countedCash: Double?, onError: (String) -> Unit) -> Unit
) {
    var countedText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val expected = report?.expectedCash ?: (day.openingCash ?: 0.0)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Fechar o dia") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (openCount > 0) {
                    Text(
                        "Há $openCount comanda(s) aberta(s). Feche todas antes de fechar o dia.",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text("Faturamento do dia: R$ ${"%.2f".format(report?.total ?: 0.0)}")
                Text("Dinheiro esperado no caixa: R$ ${"%.2f".format(expected)}")
                OutlinedTextField(
                    value = countedText,
                    onValueChange = { countedText = it },
                    label = { Text("Dinheiro contado no caixa (R$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Ao fechar, o relatório em PDF é gerado para imprimir ou compartilhar.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(countedText.replace(",", ".").toDoubleOrNull()) { error = it }
            }) { Text("FECHAR DIA") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
