package com.example.pdvasgard.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pdvasgard.ui.theme.AsgardTheme
import com.example.pdvasgard.ui.theme.CutShape
import com.example.pdvasgard.ui.theme.DangerText
import com.example.pdvasgard.ui.theme.InputBg
import com.example.pdvasgard.ui.theme.Orange
import com.example.pdvasgard.ui.theme.TextMuted
import com.example.pdvasgard.ui.theme.TextPrimary
import com.example.pdvasgard.ui.theme.asgardColors
import com.example.pdvasgard.util.formatBrl

// ---------------------------------------------------------------------------
// Topo de tela
// ---------------------------------------------------------------------------

/**
 * Topo das telas: fundo oliva, título em caixa alta e linha laranja de 2dp embaixo.
 * Respeita a barra de status (edge-to-edge).
 */
@Composable
fun AsgardTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    stamp: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = asgardColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.olive)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = TextPrimary,
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.oliveText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            stamp?.invoke()
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Orange),
        )
    }
}

// ---------------------------------------------------------------------------
// Botões
// ---------------------------------------------------------------------------

/** Ação principal: fundo laranja, texto escuro, chanfro de 12dp, altura mínima 52dp. */
@Composable
fun AsgardPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = CutShape,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Orange,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = Orange.copy(alpha = 0.35f),
            disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f),
        ),
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Ação secundária: transparente, borda cinza forte, 8dp, altura mínima 52dp. */
@Composable
fun AsgardSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, asgardColors.borderStrong),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = TextPrimary,
            disabledContentColor = TextMuted,
        ),
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Ação destrutiva: texto e borda em vermelho claro, sobre fundo escuro. */
@Composable
fun AsgardDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, DangerText),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerText),
    ) {
        Text(text = text.uppercase(), style = MaterialTheme.typography.labelLarge)
    }
}

// ---------------------------------------------------------------------------
// Superfícies e campos
// ---------------------------------------------------------------------------

/** Card: fundo Surface, borda Border de 1dp, 12dp, sem sombra. */
@Composable
fun AsgardCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    borderColor: Color = asgardColors.border,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(asgardColors.card)
        .border(1.dp, borderColor, shape)
    val clickableModifier = if (onClick != null) base.clickable(onClick = onClick) else base
    Column(
        modifier = clickableModifier.padding(contentPadding),
        content = content,
    )
}

/** Campo de texto: fundo InputBg, borda cinza forte, foco laranja, rótulo OliveText. */
@Composable
fun AsgardTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation =
        androidx.compose.ui.text.input.VisualTransformation.None,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = asgardColors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        leadingIcon = leadingIcon,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            disabledTextColor = TextMuted,
            focusedContainerColor = InputBg,
            unfocusedContainerColor = InputBg,
            disabledContainerColor = InputBg,
            focusedBorderColor = Orange,
            unfocusedBorderColor = colors.borderStrong,
            disabledBorderColor = colors.border,
            focusedLabelColor = colors.oliveText,
            unfocusedLabelColor = colors.oliveText,
            cursorColor = Orange,
            focusedLeadingIconColor = colors.oliveText,
            unfocusedLeadingIconColor = TextMuted,
        ),
    )
}

// ---------------------------------------------------------------------------
// Valores e estatísticas
// ---------------------------------------------------------------------------

/** Valor em reais: fonte condensada, laranja por padrão, formato R$ 0,00, sem quebra de linha. */
@Composable
fun MoneyText(
    amount: Double,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    color: Color = Orange,
) {
    Text(
        text = formatBrl(amount),
        modifier = modifier,
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
    )
}

/** Legenda pequena e número grande. */
@Composable
fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Orange,
) {
    AsgardCard(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = valueColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Selo com texto (cor + texto, nunca só cor). Ex.: DIA ABERTO, ESTOQUE BAIXO. */
@Composable
fun AsgardStamp(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color, shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1,
        )
    }
}

/** Avatar com iniciais e chanfro de 12dp. */
@Composable
fun InitialsAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 44.dp,
) {
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().toString() }
        .ifEmpty { "?" }
        .uppercase()
    Box(
        modifier = modifier
            .size(size)
            .clip(CutShape)
            .background(asgardColors.olive)
            .border(1.dp, asgardColors.oliveBorder, CutShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium,
            color = asgardColors.orangeLight,
        )
    }
}

// ---------------------------------------------------------------------------
// Navegação e seleção
// ---------------------------------------------------------------------------

data class AsgardNavItem(val label: String, val icon: ImageVector)

/**
 * Barra inferior: fundo SurfaceAlt; item ativo em laranja com barra de 3dp no topo.
 */
@Composable
fun AsgardBottomBar(
    items: List<AsgardNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(asgardColors.surfaceAlt)
            .navigationBarsPadding()
            .height(68.dp),
    ) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            val tint = if (selected) Orange else TextMuted
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(
                        selected = selected,
                        onClick = { onSelect(index) },
                        role = Role.Tab,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(if (selected) Orange else Color.Transparent),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Icon(item.icon, contentDescription = null, tint = tint)
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = tint,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Abas: texto em caixa alta, sublinhado laranja de 3dp no item ativo. */
@Composable
fun AsgardTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(asgardColors.surfaceAlt),
    ) {
        tabs.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .selectable(
                        selected = selected,
                        onClick = { onSelect(index) },
                        role = Role.Tab,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) Orange else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(if (selected) Orange else asgardColors.border),
                )
            }
        }
    }
}

/** Chip: selecionado tem fundo laranja e texto escuro; altura de toque de 48dp. */
@Composable
fun AsgardChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(if (selected) Orange else Color.Transparent)
            .border(1.dp, if (selected) Orange else asgardColors.borderStrong, shape)
            .selectable(selected = selected, onClick = onClick, role = Role.Button)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else TextPrimary,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Estados
// ---------------------------------------------------------------------------

/** Estado vazio: ícone, frase curta e a próxima ação. */
@Composable
fun EmptyState(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = asgardColors.oliveText, modifier = Modifier.size(48.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = TextMuted,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            AsgardSecondaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

/** Erro: texto explicativo em vermelho claro, com ícone. */
@Composable
fun AsgardErrorText(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(Icons.Default.Error, contentDescription = null, tint = DangerText, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = DangerText)
    }
}

/** Carregamento: indicador de progresso laranja, centralizado. */
@Composable
fun AsgardLoading(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Orange)
    }
}

/**
 * Banner de confirmação (verde, com ícone e texto). Anunciado por leitores de tela.
 */
@Composable
fun AsgardBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(asgardColors.success)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Default.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

// ---------------------------------------------------------------------------
// Diálogos e sheets
// ---------------------------------------------------------------------------

/** Diálogo central no visual do tema (para casos que não são sheet). */
@Composable
fun AsgardDialog(
    onDismissRequest: () -> Unit,
    title: String,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
        },
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        containerColor = asgardColors.surfaceAlt,
        textContentColor = TextPrimary,
        titleContentColor = TextPrimary,
        shape = MaterialTheme.shapes.medium,
    )
}

/**
 * Bottom sheet do tema: fundo SurfaceAlt, linha superior laranja de 3dp, cantos de 12dp.
 * O conteúdo sobe acima do teclado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsgardSheet(
    onDismissRequest: () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = asgardColors.surfaceAlt,
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Orange),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )
            content()
        }
    }
}

// ---------------------------------------------------------------------------
// Pré-visualizações
// ---------------------------------------------------------------------------

@Preview(name = "Botões e campos", showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun PreviewButtonsAndFields() = AsgardTheme {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsgardTopBar(title = "Comandas do dia", subtitle = "2 comandas abertas", onBack = {})
        AsgardPrimaryButton(text = "Nova comanda", onClick = {}, modifier = Modifier.fillMaxWidth())
        AsgardSecondaryButton(text = "Cancelar", onClick = {}, modifier = Modifier.fillMaxWidth())
        AsgardDangerButton(text = "Excluir", onClick = {}, modifier = Modifier.fillMaxWidth())
        AsgardTextField(value = "Chico", onValueChange = {}, label = "Nome do jogador")
        AsgardChip(text = "Bebidas", selected = true, onClick = {})
    }
}

@Preview(name = "Cards e valores", showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun PreviewCardsAndValues() = AsgardTheme {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(label = "Abertas", value = "3", modifier = Modifier.weight(1f))
            StatCard(label = "Em aberto", value = "R$ 145,00", modifier = Modifier.weight(1f))
        }
        AsgardCard(onClick = {}) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(name = "Chico Silva")
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Chico Silva", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("(11) 99999-8888  •  14:32", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                MoneyText(amount = 45.0)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AsgardStamp(text = "Dia aberto", color = asgardColors.success)
            AsgardStamp(text = "Estoque baixo", color = asgardColors.warning)
        }
        EmptyState(icon = Icons.Default.Error, message = "Nenhuma comanda aberta.", actionLabel = "Nova comanda", onAction = {})
    }
}
