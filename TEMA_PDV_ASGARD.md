# Tarefa: aplicar o tema "Tático de campo" em todo o PDV Asgard

PDV Asgard é um app Android de comanda eletrônica para campos de airsoft. O app funciona; o objetivo é **trocar o visual em todas as telas**, inclusive as que não estão descritas neste documento.

## 1. Regras

- **Não alterar** regras de negócio, banco de dados, migrações, cálculos, navegação, geração do Pix ou conteúdo funcional do PDF.
- Cores, fontes e formas ficam centralizadas no tema. Nenhuma tela pode ter cor ou fonte fixa no código.
- Textos continuam em português do Brasil.
- Trabalhar em uma branch própria (`feature/tema-tatico`), com commits por etapa.
- Compilar ao final de cada etapa.

## 2. Antes de editar: inventário

1. Descubra a tecnologia de UI (Jetpack Compose, XML/Views ou mista), a versão do Material e a estrutura de módulos.
2. Liste **todas** as telas, abas, diálogos, bottom sheets, snackbars, estados vazios, de erro e de carregamento, splash, ícone e notificações.
3. Procure cores e estilos fixos: `Color(0x`, `Color.Blue`, `#` em `res/`, `dynamicDarkColorScheme`, `dynamicLightColorScheme`, `fontSize =`, `RoundedCornerShape`, `android:textColor`, `android:background`.
4. Me apresente o inventário e o plano antes de alterar arquivos.

## 3. Cores

Tema escuro como padrão. Desative as cores dinâmicas (Material You). Se o app tiver opção de tema claro, me avise antes de criar uma paleta clara.

| Nome | Hex | Uso |
|---|---|---|
| Orange | `#FF8A5B` | ação principal, valores em dinheiro, item ativo |
| OrangeLight | `#FFAA7F` | variação de destaque |
| Background | `#121212` | fundo das telas e texto sobre laranja |
| Surface | `#1A1A1A` | cards |
| SurfaceAlt | `#1E1E1E` | barra inferior, abas, sheets, busca |
| InputBg | `#2A2A2A` | campos de texto |
| Border | `#2D2D2D` | bordas de cards e divisores |
| BorderStrong | `#4D4D4D` | campos e botões secundários |
| Olive | `#222819` | cabeçalhos e blocos de destaque |
| OliveBorder | `#3A4429` | bordas sobre oliva |
| OliveText | `#B9C498` | subtítulos e rótulos |
| TextPrimary | `#E8E8E8` | texto principal |
| TextMuted | `#9E9E9E` | texto secundário |
| Success | `#2ECC71` | pagamento confirmado, caixa conferido |
| Warning | `#F1C40F` | alertas, estoque baixo |
| Danger | `#E74C3C` | fundo ou ícone de erro |
| DangerText | `#FF8078` | texto e ícone de excluir sobre fundo escuro |
| Info | `#3498DB` | avisos informativos |

## 4. Tipografia, formas e espaçamento

**Fontes**
- Títulos, valores, botões e abas: **Barlow Condensed** (600 e 700). Adicione os `.ttf` em `res/font/` (`barlow_condensed_semibold.ttf`, `barlow_condensed_bold.ttf`), baixados do Google Fonts, com a licença OFL no projeto. Se não conseguir baixar, peça os arquivos.
- Corpo e rótulos: fonte do sistema.

| Estilo | Fonte | Tamanho / peso |
|---|---|---|
| Valor em destaque | Barlow Condensed | 52sp / 700 |
| Total da comanda | Barlow Condensed | 36sp / 700 |
| Título de tela (CAIXA ALTA) | Barlow Condensed | 30sp / 700 |
| Título de sheet (CAIXA ALTA) | Barlow Condensed | 28sp / 700 |
| Valor em card | Barlow Condensed | 22–26sp / 700 |
| Botão (CAIXA ALTA) | Barlow Condensed | 19sp / 700, espaçamento 1sp |
| Corpo | Sistema | 16sp / 400 |
| Corpo pequeno | Sistema | 14sp / 400 |
| Rótulo | Sistema | 14sp / 600 |
| Legenda | Sistema | 12–13sp / 400 |

**Formas:** 4dp (selos), 8dp (campos, chips, botões secundários), 12dp (cards e topo dos sheets). Botão principal, avatar e selo de sucesso usam chanfro de 12dp no canto superior esquerdo e no inferior direito.

**Espaçamento:** 4, 8, 12, 16, 20 e 24dp. Margem lateral padrão: 16dp. Área de toque mínima: 48dp.

## 5. Base em Compose

Se o projeto usar Compose, parta deste código e ajuste o pacote e os nomes ao padrão existente.

```kotlin
val Orange = Color(0xFFFF8A5B)
val OrangeLight = Color(0xFFFFAA7F)
val Background = Color(0xFF121212)
val Surface = Color(0xFF1A1A1A)
val SurfaceAlt = Color(0xFF1E1E1E)
val InputBg = Color(0xFF2A2A2A)
val Border = Color(0xFF2D2D2D)
val BorderStrong = Color(0xFF4D4D4D)
val Olive = Color(0xFF222819)
val OliveBorder = Color(0xFF3A4429)
val OliveText = Color(0xFFB9C498)
val TextPrimary = Color(0xFFE8E8E8)
val TextMuted = Color(0xFF9E9E9E)
val Success = Color(0xFF2ECC71)
val Warning = Color(0xFFF1C40F)
val Danger = Color(0xFFE74C3C)
val DangerText = Color(0xFFFF8078)
val Info = Color(0xFF3498DB)

private val AsgardColors = darkColorScheme(
    primary = Orange,
    onPrimary = Background,
    primaryContainer = Olive,
    onPrimaryContainer = TextPrimary,
    secondary = OliveText,
    onSecondary = Background,
    secondaryContainer = Olive,
    onSecondaryContainer = OliveText,
    background = Background,
    onBackground = TextPrimary,
    surface = Background,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceAlt,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = Background,
    surfaceContainerLow = Surface,
    surfaceContainer = SurfaceAlt,
    surfaceContainerHigh = SurfaceAlt,
    surfaceContainerHighest = InputBg,
    outline = BorderStrong,
    outlineVariant = Border,
    error = DangerText,
    onError = Background,
)

val Condensed = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
)

private fun condensed(size: Int, line: Int) = TextStyle(
    fontFamily = Condensed, fontWeight = FontWeight.Bold,
    fontSize = size.sp, lineHeight = line.sp,
)

val AsgardTypography = Typography(
    displayMedium = condensed(52, 56),
    displaySmall = condensed(36, 40),
    headlineMedium = condensed(30, 34),
    headlineSmall = condensed(28, 32),
    titleLarge = condensed(24, 28),
    titleMedium = condensed(20, 24),
    labelLarge = condensed(19, 24).copy(letterSpacing = 1.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 20.sp),
)

val AsgardShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(12.dp),
)

val CutShape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)

@Composable
fun AsgardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AsgardColors,
        typography = AsgardTypography,
        shapes = AsgardShapes,
        content = content,
    )
}
```

Cores sem papel no Material (Olive, Success, Warning, Info) devem ser expostas por um objeto de cores estendidas via `CompositionLocal`.

Se o projeto usar XML/Views, crie o equivalente em `colors.xml`, `themes.xml`, `styles.xml`, `type.xml` e `shapeAppearance`, com tema Material 3.

## 6. Componentes reutilizáveis

Crie estes componentes e use-os em todas as telas:

- `AsgardTopBar`: fundo Olive, linha inferior laranja de 2dp, título condensado em caixa alta, subtítulo OliveText, botão voltar e selo opcionais.
- `AsgardPrimaryButton`: fundo Orange, texto Background, `CutShape`, altura mínima 52dp.
- `AsgardSecondaryButton`: transparente, borda BorderStrong, 8dp, altura mínima 52dp.
- `AsgardCard`: fundo Surface, borda Border de 1dp, 12dp, sem sombra.
- `AsgardTextField`: fundo InputBg, borda BorderStrong, foco laranja, rótulo OliveText.
- `MoneyText`: fonte condensada, laranja por padrão, formato `R$ 0,00`, sem quebra de linha.
- `StatCard`: legenda pequena e número grande.
- `AsgardSheet`: fundo SurfaceAlt, linha superior laranja de 3dp, cantos superiores de 12dp.
- `AsgardBottomBar`: fundo SurfaceAlt; item ativo em laranja com barra de 3dp no topo.
- `AsgardTabs`, `AsgardChip` (selecionado: fundo laranja e texto escuro) e `EmptyState`.

## 7. Telas desenhadas

| Tela | Layout |
|---|---|
| Comandas do dia | TopBar com selo "DIA ABERTO"; busca; dois StatCards (abertas e total em aberto); cards com avatar de iniciais chanfrado, nome, celular, hora e valor; botão "NOVA COMANDA" em largura total |
| Nova comanda (sheet) | campos nome e celular; bloco oliva com o aluguel lançado automaticamente; Cancelar (1/3) e Abrir (2/3) |
| Consumo | TopBar com voltar; abas Consumo / Adicionar produto; cards de item com valor, diminuir e excluir; rodapé fixo com total e "FECHAR CONTA" |
| Adicionar produto | chips de categoria com rolagem horizontal; grade de 2 colunas com nome, preço, estoque e ícone "+" |
| Forma de pagamento (sheet) | total; grade 2×2 (Dinheiro, Crédito, Débito, Pix) com ícones; Pix com borda laranja; Cancelar |
| Pix (sheet) | total; QR Code em quadro **branco** com margem; instrução e chave; "Pagamento recebido" e "Voltar" |
| Comanda fechada (sheet) | selo verde chanfrado; nome; valor grande em verde; forma de pagamento; OK |
| Dia | bloco oliva com faturamento em 52sp, abertura e troco; StatCards; lista por forma de pagamento; "Relatório PDF" e "Fechar dia"; dias fechados |
| Fechar o dia (sheet) | faturamento; dinheiro esperado; campo do valor contado; texto sobre o PDF; Cancelar e Fechar dia |

Onde hoje houver um diálogo central e a tabela indicar sheet, converta para `ModalBottomSheet`, preservando o comportamento (cancelar, voltar, validação). Garanta que o teclado não cubra campos nem botões.

**Melhoria opcional no fechamento:** mostrar a diferença entre o valor contado e o esperado. Verde para "Caixa confere", Warning para sobra e DangerText para falta, sempre com texto e ícone. É apenas exibição; não bloqueie o fechamento.

## 8. Telas não desenhadas

Aplique o mesmo sistema a Produtos (gestão), cadastro e edição de produto, Config, detalhes de dias fechados e qualquer outra encontrada no inventário.

| Tipo | Padrão |
|---|---|
| Lista | TopBar, busca se já existir, AsgardCards, ação principal em largura total no rodapé |
| Formulário | AsgardTextFields com 12–16dp entre si, botão principal no rodapé |
| Configurações | seções com título condensado, agrupadas em AsgardCards; switches laranja |
| Detalhe ou relatório | bloco oliva com o número principal, seguido de linhas rótulo e valor |
| Confirmação destrutiva | texto claro do que será apagado; ação em DangerText com borda; Cancelar com o mesmo destaque ou maior |
| Estado vazio | ícone, frase curta e a próxima ação |
| Erro e carregamento | DangerText com texto explicativo; indicador de progresso laranja |
| Estoque zerado ou baixo | selo com texto; nunca indicar só pela cor |

## 9. Sistema Android

- Status bar e navigation bar coerentes com o tema, com ícones claros e respeito aos insets (edge-to-edge).
- Splash screen com fundo Background.
- Tema XML da Activity também escuro, para não haver clarão branco na abertura.
- O PDF continua com fundo branco, próprio para impressão. Se houver cor de destaque, use `#B34A1E`.
- Não troque o ícone do app sem me perguntar.

## 10. Ordem de execução

1. Inventário e plano.
2. Fontes, cores, tipografia, formas e tema.
3. Componentes reutilizáveis, com `@Preview`.
4. Telas desenhadas.
5. Telas não desenhadas, diálogos e estados.
6. Splash, barras do sistema e limpeza de estilos antigos.

## 11. Critérios de aceite

- [ ] O projeto compila e os testes existentes passam.
- [ ] Todas as telas do inventário usam o tema.
- [ ] Não resta azul do tema antigo nem cor fixa fora dos arquivos de tema.
- [ ] Layout correto em tela pequena (360dp) e com fonte do sistema em 130%.
- [ ] Abrir comanda, lançar item, pagar (as quatro formas) e fechar o dia funcionam como antes.
- [ ] O QR Code Pix é lido normalmente por um app de banco.
- [ ] Ao final, entregue a lista de telas alteradas e pendências.
