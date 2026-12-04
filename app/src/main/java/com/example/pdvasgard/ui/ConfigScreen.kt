package com.example.pdvasgard.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.pdvasgard.data.OperatorEntity
import com.example.pdvasgard.data.ROLE_SUPERVISOR
import com.example.pdvasgard.data.ROLE_VENDEDOR
import com.example.pdvasgard.ui.components.AsgardCard
import com.example.pdvasgard.ui.components.AsgardChip
import com.example.pdvasgard.ui.components.AsgardDialog
import com.example.pdvasgard.ui.components.AsgardErrorText
import com.example.pdvasgard.ui.components.AsgardPrimaryButton
import com.example.pdvasgard.ui.components.AsgardSecondaryButton
import com.example.pdvasgard.ui.components.AsgardTextField
import com.example.pdvasgard.ui.components.AsgardTopBar
import com.example.pdvasgard.ui.theme.Orange
import com.example.pdvasgard.ui.theme.TextMuted
import com.example.pdvasgard.ui.theme.TextPrimary
import com.example.pdvasgard.ui.theme.asgardColors
import com.example.pdvasgard.util.PixConfig
import com.example.pdvasgard.viewmodel.OperatorViewModel

@Composable
fun ConfigScreen(viewModel: OperatorViewModel) {
    val operators by viewModel.operators.collectAsState()
    val current by viewModel.currentOperator.collectAsState()
    val pix by viewModel.pix.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        AsgardTopBar(title = "Configurações")

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Seção: vendedor do turno
            item {
                SectionTitle("Vendedor do turno")
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Quem está operando agora. As comandas abertas ficam registradas com este nome.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Botão dentro da página (e não flutuante) para não cobrir os campos ao digitar
                AsgardSecondaryButton(
                    text = "Novo cadastro",
                    onClick = { showAdd = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (operators.isEmpty()) {
                item {
                    Text(
                        "Nenhum cadastro. Toque em 'Novo cadastro'.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }
            items(operators, key = { it.id }) { operator ->
                OperatorRow(
                    operator = operator,
                    selected = current?.id == operator.id,
                    onSelect = {
                        if (operator.role == ROLE_VENDEDOR) viewModel.selectOperator(operator.id)
                        else message = "Supervisor não opera vendas. Selecione um vendedor."
                    }
                )
            }

            // Seção: Pix do campo
            item {
                Spacer(modifier = Modifier.height(16.dp))
                SectionTitle("Pix do campo")
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Usado para gerar o QR Code de pagamento no fechamento da conta.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            item {
                PixForm(
                    saved = pix,
                    onSave = { config ->
                        viewModel.savePix(config) { _, msg -> message = msg }
                    }
                )
            }
        }
    }

    if (showAdd) {
        AddOperatorDialog(
            onDismiss = { showAdd = false },
            onSave = { name, role, pin, onError ->
                viewModel.addOperator(name, role, pin) { ok, msg ->
                    if (ok) {
                        showAdd = false
                        message = msg
                    } else {
                        onError(msg)
                    }
                }
            }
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
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary
    )
}

@Composable
private fun OperatorRow(operator: OperatorEntity, selected: Boolean, onSelect: () -> Unit) {
    AsgardCard(
        onClick = onSelect,
        borderColor = if (selected) Orange else asgardColors.border,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = Orange,
                    unselectedColor = TextMuted
                )
            )
            Column(modifier = Modifier.padding(start = 8.dp)) {
                Text(
                    operator.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    if (operator.role == ROLE_SUPERVISOR) "Supervisor" else "Vendedor",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun PixForm(saved: PixConfig, onSave: (PixConfig) -> Unit) {
    var key by remember(saved) { mutableStateOf(saved.key) }
    var merchantName by remember(saved) { mutableStateOf(saved.merchantName) }
    var city by remember(saved) { mutableStateOf(saved.city) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AsgardTextField(
            value = key,
            onValueChange = { key = it },
            label = "Chave Pix (e-mail ou celular)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        AsgardTextField(
            value = merchantName,
            onValueChange = { merchantName = it },
            label = "Nome do recebedor (como aparece no Pix)"
        )
        AsgardTextField(
            value = city,
            onValueChange = { city = it },
            label = "Cidade"
        )
        AsgardPrimaryButton(
            text = "Salvar Pix",
            onClick = { onSave(PixConfig(key, merchantName, city)) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AddOperatorDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, role: String, pin: String, onError: (String) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(ROLE_VENDEDOR) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    AsgardDialog(
        onDismissRequest = onDismiss,
        title = "Novo cadastro",
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AsgardTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Nome"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AsgardChip(
                        text = "Vendedor",
                        selected = role == ROLE_VENDEDOR,
                        onClick = { role = ROLE_VENDEDOR }
                    )
                    AsgardChip(
                        text = "Supervisor",
                        selected = role == ROLE_SUPERVISOR,
                        onClick = { role = ROLE_SUPERVISOR }
                    )
                }
                if (role == ROLE_SUPERVISOR) {
                    AsgardTextField(
                        value = pin,
                        onValueChange = { pin = it },
                        label = "PIN de 4 dígitos",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                    )
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = asgardColors.warning,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "O supervisor usa este PIN para autorizar remoções de itens.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
                if (error.isNotBlank()) {
                    AsgardErrorText(error)
                }
            }
        },
        confirmButton = {
            AsgardPrimaryButton(text = "Salvar", onClick = { onSave(name, role, pin) { error = it } })
        },
        dismissButton = {
            AsgardSecondaryButton(text = "Cancelar", onClick = onDismiss)
        }
    )
}
