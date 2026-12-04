package com.example.pdvasgard.util

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.pdvasgard.data.PAYMENT_PAYMENT
import com.example.pdvasgard.data.PAYMENT_REFUND
import com.example.pdvasgard.data.PAYMENT_RENTAL
import com.example.pdvasgard.data.TYPE_VISITOR
import com.example.pdvasgard.viewmodel.ComandaReport
import com.example.pdvasgard.viewmodel.ComandaViewModel
import com.example.pdvasgard.viewmodel.DayReport
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Gera o relatório do dia em PDF A4, pronto para impressão. Usa só o recurso nativo do Android. */
object ReportPdf {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 40f
    private const val RIGHT = 555f

    private val pt = Locale.forLanguageTag("pt-BR")
    private val dateFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", pt)
    private val timeFmt = SimpleDateFormat("HH:mm", pt)

    fun write(report: DayReport, file: File) {
        val doc = PdfDocument()
        val w = Writer(doc)
        val day = report.day

        w.text("PDV ASGARD - RELATÓRIO DO DIA", 16f, bold = true, gap = 8f)
        w.text("Abertura: ${dateFmt.format(Date(day.openedAt))} por ${day.openedBy}")
        w.text("Troco inicial: R$ ${money(day.openingCash ?: 0.0)}")
        w.text(
            if (day.closedAt != null) {
                "Fechamento: ${dateFmt.format(Date(day.closedAt))} por ${day.closedBy ?: "-"}"
            } else {
                "Dia ainda aberto: relatório parcial"
            },
            gap = 8f
        )
        w.rule()

        w.text("RESUMO", 12f, bold = true, gap = 6f)
        w.text("Comandas fechadas: ${report.comandas.size}     Faturamento: R$ ${money(report.total)}", bold = true, gap = 8f)
        w.text(
            "Jogadores: ${report.playerCount}     Visitantes: ${report.visitorCount}     Fecharam zeradas: ${report.zeroedCount}",
            gap = 8f
        )
        w.text("Por forma de pagamento", bold = true)
        listOf(
            ComandaViewModel.PAY_CASH,
            ComandaViewModel.PAY_CREDIT,
            ComandaViewModel.PAY_DEBIT,
            ComandaViewModel.PAY_PIX
        ).forEach { method ->
            w.row(
                listOf(
                    Cell(paymentLabel(method), MARGIN, 250f),
                    Cell("R$ ${money(report.byPayment[method] ?: 0.0)}", RIGHT, 150f, right = true)
                )
            )
        }

        if (day.closedAt != null) {
            w.gap(6f)
            w.text("Conferência do caixa", bold = true)
            w.row(
                listOf(
                    Cell("Dinheiro esperado (troco + dinheiro)", MARGIN, 300f),
                    Cell("R$ ${money(report.expectedCash)}", RIGHT, 150f, right = true)
                )
            )
            day.closingCash?.let { counted ->
                w.row(
                    listOf(
                        Cell("Dinheiro contado", MARGIN, 300f),
                        Cell("R$ ${money(counted)}", RIGHT, 150f, right = true)
                    )
                )
                val diff = counted - report.expectedCash
                w.row(
                    listOf(
                        Cell("Diferença", MARGIN, 300f),
                        Cell("R$ ${money(diff)}", RIGHT, 150f, right = true)
                    ),
                    bold = true
                )
            }
        }
        w.rule()

        w.text("COMANDAS", 12f, bold = true, gap = 6f)
        w.row(
            listOf(
                Cell("Hora", MARGIN, 40f),
                Cell("Jogador", 85f, 150f),
                Cell("Celular", 240f, 85f),
                Cell("Vendedor", 330f, 90f),
                Cell("Pagamento", 425f, 70f),
                Cell("Total", RIGHT, 60f, right = true)
            ),
            bold = true
        )
        if (report.comandas.isEmpty()) {
            w.text("Nenhuma comanda fechada neste dia.")
        }
        report.comandas.forEach { rc ->
            val c = rc.comanda
            w.row(
                listOf(
                    Cell(timeFmt.format(Date(c.closedAt ?: c.openedAt)), MARGIN, 40f),
                    Cell(c.playerName, 85f, 150f),
                    Cell(formatPhone(c.playerPhone), 240f, 85f),
                    Cell(c.openedBy ?: "-", 330f, 90f),
                    Cell(paymentLabel(c.paymentMethod), 425f, 70f),
                    Cell("R$ ${money(rc.total)}", RIGHT, 60f, right = true)
                )
            )
        }
        w.rule()

        w.text("ITENS VENDIDOS", 12f, bold = true, gap = 6f)
        w.row(
            listOf(
                Cell("Produto", MARGIN, 330f),
                Cell("Qtd", 400f, 50f, right = true),
                Cell("Valor", RIGHT, 100f, right = true)
            ),
            bold = true
        )
        if (report.items.isEmpty()) w.text("Nenhum item vendido.")
        report.items.forEach { item ->
            w.row(
                listOf(
                    Cell(item.description, MARGIN, 330f),
                    Cell("${item.quantity}", 400f, 50f, right = true),
                    Cell("R$ ${money(item.amount)}", RIGHT, 100f, right = true)
                )
            )
        }
        w.rule()

        w.text("REMOÇÕES AUTORIZADAS", 12f, bold = true, gap = 6f)
        w.row(
            listOf(
                Cell("Hora", MARGIN, 40f),
                Cell("Item", 85f, 200f),
                Cell("Qtd", 320f, 40f, right = true),
                Cell("Valor", 400f, 60f, right = true),
                Cell("Autorizado por", 425f, 130f)
            ),
            bold = true
        )
        if (report.removals.isEmpty()) w.text("Nenhuma remoção neste dia.")
        report.removals.forEach { m ->
            w.row(
                listOf(
                    Cell(timeFmt.format(Date(m.createdAt)), MARGIN, 40f),
                    Cell(m.description, 85f, 200f),
                    Cell("${m.quantity}", 320f, 40f, right = true),
                    Cell("R$ ${money(m.amount)}", 400f, 60f, right = true),
                    Cell(m.authorizedBy, 425f, 130f)
                )
            )
        }

        w.finish(file)
    }

    /** Relatório de auditoria de uma comanda: dados, itens lançados e remoções autorizadas. */
    fun writeComanda(report: ComandaReport, file: File) {
        val doc = PdfDocument()
        val w = Writer(doc)
        val c = report.comanda

        w.text("PDV ASGARD - RELATÓRIO DA COMANDA", 16f, bold = true, gap = 8f)
        w.text(if (c.type == TYPE_VISITOR) "Visitante: ${c.playerName}" else "Jogador: ${c.playerName}")
        if (c.playerPhone.isNotBlank()) w.text("Celular: ${formatPhone(c.playerPhone)}")
        w.text("Aberta em ${dateFmt.format(Date(c.openedAt))} por ${c.openedBy ?: "-"}")
        w.text(
            if (c.closedAt != null) {
                "Fechada em ${dateFmt.format(Date(c.closedAt))}"
            } else {
                "Comanda ainda aberta: relatório parcial"
            },
            gap = 8f
        )
        w.rule()

        w.text("PAGAMENTOS", 12f, bold = true, gap = 6f)
        w.row(
            listOf(
                Cell("Hora", MARGIN, 40f),
                Cell("Tipo", 85f, 110f),
                Cell("Forma", 200f, 100f),
                Cell("Autorizado por", 305f, 130f),
                Cell("Valor", RIGHT, 80f, right = true)
            ),
            bold = true
        )
        if (report.payments.isEmpty()) w.text("Nenhum pagamento registrado.")
        report.payments.forEach { p ->
            w.row(
                listOf(
                    Cell(timeFmt.format(Date(p.createdAt)), MARGIN, 40f),
                    Cell(kindLabel(p.kind), 85f, 110f),
                    Cell(paymentLabel(p.method), 200f, 100f),
                    Cell(p.authorizedBy ?: "-", 305f, 130f),
                    Cell("R$ ${money(p.amount)}", RIGHT, 80f, right = true)
                )
            )
        }
        w.row(
            listOf(
                Cell("Total dos itens", MARGIN, 300f),
                Cell("R$ ${money(report.total)}", RIGHT, 150f, right = true)
            ),
            bold = true
        )
        w.row(
            listOf(
                Cell("Saldo a pagar", MARGIN, 300f),
                Cell("R$ ${money(report.balance)}", RIGHT, 150f, right = true)
            ),
            bold = true
        )
        w.rule()

        w.text("ITENS LANÇADOS", 12f, bold = true, gap = 6f)
        w.row(
            listOf(
                Cell("Produto", MARGIN, 270f),
                Cell("Qtd", 330f, 50f, right = true),
                Cell("Unitário", 400f, 70f, right = true),
                Cell("Subtotal", RIGHT, 80f, right = true)
            ),
            bold = true
        )
        if (report.items.isEmpty()) w.text("Nenhum item lançado.")
        report.items.forEach { item ->
            w.row(
                listOf(
                    Cell(item.description, MARGIN, 270f),
                    Cell("${item.quantity}", 330f, 50f, right = true),
                    Cell("R$ ${money(item.unitPrice)}", 400f, 70f, right = true),
                    Cell("R$ ${money(item.unitPrice * item.quantity)}", RIGHT, 80f, right = true)
                )
            )
        }
        w.row(
            listOf(
                Cell("Total", MARGIN, 270f),
                Cell("R$ ${money(report.total)}", RIGHT, 150f, right = true)
            ),
            bold = true
        )
        w.rule()

        w.text("REMOÇÕES AUTORIZADAS", 12f, bold = true, gap = 6f)
        w.row(
            listOf(
                Cell("Hora", MARGIN, 40f),
                Cell("Item", 85f, 200f),
                Cell("Qtd", 320f, 40f, right = true),
                Cell("Valor", 400f, 60f, right = true),
                Cell("Autorizado por", 425f, 130f)
            ),
            bold = true
        )
        if (report.removals.isEmpty()) w.text("Nenhuma remoção nesta comanda.")
        report.removals.forEach { m ->
            w.row(
                listOf(
                    Cell(timeFmt.format(Date(m.createdAt)), MARGIN, 40f),
                    Cell(m.description, 85f, 200f),
                    Cell("${m.quantity}", 320f, 40f, right = true),
                    Cell("R$ ${money(m.amount)}", 400f, 60f, right = true),
                    Cell(m.authorizedBy, 425f, 130f)
                )
            )
        }
        w.rule()
        w.text("Gerado em ${dateFmt.format(Date())}", 8f, gap = 0f)

        w.finish(file)
    }

    private fun money(value: Double): String = String.format(pt, "%.2f", value)

    private fun kindLabel(kind: String): String = when (kind) {
        PAYMENT_RENTAL -> "Aluguel"
        PAYMENT_PAYMENT -> "Pagamento"
        PAYMENT_REFUND -> "Devolução"
        else -> kind
    }

    private fun paymentLabel(method: String?): String = when (method) {
        ComandaViewModel.PAY_CASH -> "Dinheiro"
        ComandaViewModel.PAY_CREDIT -> "Crédito"
        ComandaViewModel.PAY_DEBIT -> "Débito"
        ComandaViewModel.PAY_PIX -> "Pix"
        else -> "-"
    }

    /** Coluna de tabela: texto, posição x (borda direita se [right]) e largura máxima. */
    private data class Cell(val text: String, val x: Float, val maxWidth: Float, val right: Boolean = false)

    /** Escreve linhas em páginas A4, criando nova página quando não há espaço. */
    private class Writer(private val doc: PdfDocument) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var page: PdfDocument.Page? = null
        private lateinit var canvas: Canvas
        private var pageNumber = 0
        private var y = MARGIN

        init {
            newPage()
        }

        private fun newPage() {
            page?.let { doc.finishPage(it) }
            pageNumber++
            val started = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
            page = started
            canvas = started.canvas
            y = MARGIN
        }

        private fun ensure(height: Float) {
            if (y + height > PAGE_H - MARGIN) newPage()
        }

        fun gap(height: Float) {
            y += height
        }

        fun text(value: String, size: Float = 10f, bold: Boolean = false, gap: Float = 4f) {
            ensure(size + gap)
            paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            paint.textSize = size
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText(value, MARGIN, y + size, paint)
            y += size + gap
        }

        fun row(cells: List<Cell>, bold: Boolean = false) {
            val size = 9f
            ensure(size + 6f)
            paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            paint.textSize = size
            cells.forEach { cell ->
                // fit() mede o texto com alinhamento à esquerda; o alinhamento é definido só depois
                val shown = fit(cell.text, cell.maxWidth)
                paint.textAlign = if (cell.right) Paint.Align.RIGHT else Paint.Align.LEFT
                canvas.drawText(shown, cell.x, y + size, paint)
            }
            y += size + 6f
        }

        fun rule() {
            ensure(10f)
            paint.strokeWidth = 0.8f
            paint.color = android.graphics.Color.GRAY
            canvas.drawLine(MARGIN, y, RIGHT, y, paint)
            paint.color = android.graphics.Color.BLACK
            y += 10f
        }

        /** Corta o texto com reticências para caber na largura da coluna. */
        private fun fit(value: String, maxWidth: Float): String {
            paint.textAlign = Paint.Align.LEFT
            if (paint.measureText(value) <= maxWidth) return value
            var shown = value
            while (shown.length > 1 && paint.measureText("$shown…") > maxWidth) {
                shown = shown.dropLast(1)
            }
            return "$shown…"
        }

        fun finish(file: File) {
            page?.let { doc.finishPage(it) }
            page = null
            file.outputStream().use { doc.writeTo(it) }
            doc.close()
        }
    }
}
