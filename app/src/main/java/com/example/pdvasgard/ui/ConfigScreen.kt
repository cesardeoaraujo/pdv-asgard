package com.example.pdvasgard.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pdvasgard.data.OperatorEntity
import com.example.pdvasgard.data.ROLE_SUPERVISOR
import com.example.pdvasgard.data.ROLE_VENDEDOR
import com.example.pdvasgard.util.PixConfig
import com.example.pdvasgard.viewmodel.OperatorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(viewModel: OperatorViewModel) {
    val operators by viewModel.operators.collectAsState()
    val current by viewModel.currentOperator.collectAsState()
    val pix by viewModel.pix.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configurações", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text("Vendedor do turno", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Quem está operando agora. As comandas abertas ficam registradas com este nome.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(4.dp))
                // Botão dentro da página (e não flutuante) para não cobrir os campos ao digitar
                OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Novo cadastro")
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
            if (operators.isEmpty()) {
                item {
                    Text("Nenhum cadastro. Toque em 'Novo cadastro'.", color = Color.Gray)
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

            item {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Text("Pix do campo", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Usado para gerar o QR Code de pagamento no fechamento da conta.",
                    fontSize = 12.sp,
                    color = Color.Gray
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
        AlertDialog(
            onDismissRequest = { message = "" },
            title = { Text("PDV Asgard") },
            text = { Text(message) },
            confirmButton = { Button(onClick = { message = "" }) { Text("OK") } }
        )
    }
}

@Composable
private fun OperatorRow(operator: OperatorEntity, selected: Boolean, onSelect: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected, onClick = onSelect)
            Column(modifier = Modifier.padding(start = 4.dp)) {
                Text(operator.name, fontWeight = FontWeight.Bold)
                Text(
                    if (operator.role == ROLE_SUPERVISOR) "Supervisor" else "Vendedor",
                    fontSize = 12.sp,
                    color = Color.Gray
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

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            label = { Text("Chave Pix (e-mail ou celular)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = merchantName,
            onValueChange = { merchantName = it },
            label = { Text("Nome do recebedor (como aparece no Pix)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = city,
            onValueChange = { city = it },
            label = { Text("Cidade") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onSave(PixConfig(key, merchantName, city)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("SALVAR PIX", fontWeight = FontWeight.Bold)
        }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo cadastro") },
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
                    FilterChip(
                        selected = role == ROLE_VENDEDOR,
                        onClick = { role = ROLE_VENDEDOR },
                        label = { Text("Vendedor") }
                    )
                    FilterChip(
                        selected = role == ROLE_SUPERVISOR,
                        onClick = { role = ROLE_SUPERVISOR },
                        label = { Text("Supervisor") }
                    )
                }
                if (role == ROLE_SUPERVISOR) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it },
                        label = { Text("PIN de 4 dígitos") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "O supervisor usa este PIN para autorizar remoções de itens.",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, role, pin) { error = it } }) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
