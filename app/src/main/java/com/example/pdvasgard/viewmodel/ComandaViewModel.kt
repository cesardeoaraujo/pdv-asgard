package com.example.pdvasgard.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.pdvasgard.data.AppDatabase
import com.example.pdvasgard.data.AppPrefs
import com.example.pdvasgard.data.ComandaDao
import com.example.pdvasgard.data.ComandaEntity
import com.example.pdvasgard.data.ComandaItemEntity
import com.example.pdvasgard.data.ComandaMovementEntity
import com.example.pdvasgard.data.ComandaPaymentEntity
import com.example.pdvasgard.data.ComandaSummary
import com.example.pdvasgard.data.PAYMENT_PAYMENT
import com.example.pdvasgard.data.PAYMENT_REFUND
import com.example.pdvasgard.data.PAYMENT_RENTAL
import com.example.pdvasgard.data.ProductEntity
import com.example.pdvasgard.data.TYPE_PLAYER
import com.example.pdvasgard.data.TYPE_VISITOR
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

/** Relatório de auditoria de uma comanda: dados, itens, pagamentos e remoções autorizadas. */
data class ComandaReport(
    val comanda: ComandaEntity,
    val items: List<ComandaItemEntity>,
    val payments: List<ComandaPaymentEntity>,
    val removals: List<ComandaMovementEntity>
) {
    val total: Double
        get() = items.sumOf { it.unitPrice * it.quantity }

    /** Líquido já recebido: pagamentos menos devoluções. */
    val paid: Double
        get() = payments.sumOf { it.amount }

    val balance: Double
        get() = total - paid
}

/** Carrega o relatório de uma comanda, aberta ou fechada. */
suspend fun loadComandaReport(comandaDao: ComandaDao, comandaId: Long): ComandaReport? {
    val comanda = comandaDao.getComanda(comandaId) ?: return null
    return ComandaReport(
        comanda = comanda,
        items = comandaDao.itemsOnce(comandaId),
        payments = comandaDao.paymentsOf(comandaId),
        removals = comandaDao.movementsOf(comandaId)
    )
}

/** Centavos inteiros, para comparar valores em reais sem erro de ponto flutuante. */
internal fun cents(value: Double): Long = Math.round(value * 100)

class ComandaViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val comandaDao = db.comandaDao()
    private val productDao = db.productDao()
    private val operatorDao = db.operatorDao()
    private val dayDao = db.workDayDao()
    private val prefs = AppPrefs(application)

    val openComandas: StateFlow<List<ComandaSummary>> = comandaDao.getOpenComandas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isDayOpen: StateFlow<Boolean> = dayDao.getOpen()
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val products: StateFlow<List<ProductEntity>> = productDao.getAllProducts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun itemsOf(comandaId: Long): Flow<List<ComandaItemEntity>> = comandaDao.getItems(comandaId)

    fun paymentsOf(comandaId: Long): Flow<List<ComandaPaymentEntity>> = comandaDao.getPayments(comandaId)

    /** Relatório de auditoria da comanda (conferência do jogador ou auditoria interna). */
    suspend fun buildComandaReport(comandaId: Long): ComandaReport? = loadComandaReport(comandaDao, comandaId)

    /**
     * Valida os dados do formulário Nova comanda antes de qualquer cobrança.
     * Devolve a mensagem de erro, ou null quando está tudo certo.
     */
    fun validateOpening(name: String, phone: String, type: String, paymentMethod: String?): String? {
        if (name.trim().isEmpty()) return "Informe o nome do ${if (type == TYPE_VISITOR) "visitante" else "jogador"}."
        val digits = phone.filter { it.isDigit() }
        if (type == TYPE_PLAYER) {
            if (digits.length < 8) return "Informe um celular válido."
            if (paymentMethod == null) return "Escolha a forma de pagamento do aluguel."
        } else if (digits.isNotEmpty() && digits.length < 8) {
            return "Celular do visitante incompleto. Deixe em branco ou informe um celular válido."
        }
        return null
    }

    /**
     * Abre a comanda com o vendedor do turno.
     * Jogador: lança o aluguel (tarifa de lista se [onList]) e registra o pagamento de [paymentMethod]
     * na mesma transação. Visitante: sem aluguel nem cobrança na abertura.
     * Devolve o id da comanda.
     */
    fun openComanda(
        name: String,
        phone: String,
        type: String,
        onList: Boolean,
        paymentMethod: String?,
        onResult: (Long?, String) -> Unit
    ) {
        val cleanName = name.trim()
        val cleanPhone = phone.filter { it.isDigit() }
        validateOpening(cleanName, cleanPhone, type, paymentMethod)?.let {
            onResult(null, it)
            return
        }
        viewModelScope.launch {
            try {
                val operatorId = prefs.currentOperatorId
                val operator = if (operatorId == AppPrefs.NO_OPERATOR) null else operatorDao.getById(operatorId)
                if (operator == null) {
                    onResult(null, "Selecione o vendedor do turno na aba Config.")
                    return@launch
                }
                val day = dayDao.getOpenNow()
                if (day == null) {
                    onResult(null, "Abra o dia na aba Dia antes de abrir comandas.")
                    return@launch
                }
                val rental = if (type == TYPE_PLAYER) {
                    productDao.getProductByName(rentalProductName(onList))
                        ?: throw IllegalStateException(
                            "Cadastre o produto \"${rentalProductName(onList)}\" em Produtos antes de abrir comandas."
                        )
                } else {
                    null
                }
                val comandaId = db.withTransaction {
                    val id = comandaDao.insertComanda(
                        ComandaEntity(
                            playerName = cleanName,
                            playerPhone = cleanPhone,
                            openedBy = operator.name,
                            dayId = day.id,
                            type = type
                        )
                    )
                    if (rental != null && paymentMethod != null) {
                        comandaDao.insertItem(
                            ComandaItemEntity(
                                comandaId = id,
                                productId = null,
                                description = rental.name,
                                unitPrice = rental.price,
                                quantity = 1,
                                isRental = true
                            )
                        )
                        comandaDao.insertPayment(
                            ComandaPaymentEntity(
                                comandaId = id,
                                method = paymentMethod,
                                amount = rental.price,
                                kind = PAYMENT_RENTAL
                            )
                        )
                    }
                    id
                }
                onResult(comandaId, "Comanda aberta para $cleanName.")
            } catch (e: Exception) {
                onResult(null, "Erro ao abrir comanda: ${e.localizedMessage}")
            }
        }
    }

    /** Lança uma unidade do produto na comanda e baixa do estoque. */
    fun addProduct(comandaId: Long, product: ProductEntity, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                db.withTransaction {
                    val current = productDao.getProductById(product.id)
                        ?: throw IllegalStateException("Produto não encontrado.")
                    if (current.stockQuantity <= 0) {
                        throw IllegalStateException("Sem estoque de ${current.name}.")
                    }
                    productDao.updateProduct(current.copy(stockQuantity = current.stockQuantity - 1))

                    val existing = comandaDao.getItemByProduct(comandaId, current.id)
                    if (existing != null) {
                        comandaDao.updateItem(existing.copy(quantity = existing.quantity + 1))
                    } else {
                        comandaDao.insertItem(
                            ComandaItemEntity(
                                comandaId = comandaId,
                                productId = current.id,
                                description = current.name,
                                unitPrice = current.price,
                                quantity = 1
                            )
                        )
                    }
                }
                onResult(true, "")
            } catch (e: Exception) {
                onResult(false, e.localizedMessage ?: "Erro ao adicionar produto.")
            }
        }
    }

    /**
     * Remove um item da comanda (uma unidade ou a linha inteira), devolve ao estoque e
     * registra quem autorizou. Exige o PIN de um supervisor.
     * Se o item for o aluguel já pago, registra a devolução do valor pago na mesma forma.
     */
    fun removeFromComanda(
        item: ComandaItemEntity,
        all: Boolean,
        supervisorPin: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val (authorizer, refund) = db.withTransaction {
                    val supervisor = operatorDao.findSupervisorByPin(supervisorPin.trim())
                        ?: throw IllegalStateException("PIN de supervisor inválido.")
                    val current = comandaDao.getItem(item.id)
                        ?: throw IllegalStateException("Item não encontrado.")

                    val qty = if (all) current.quantity else 1
                    if (all || current.quantity <= 1) {
                        comandaDao.deleteItem(current)
                    } else {
                        comandaDao.updateItem(current.copy(quantity = current.quantity - qty))
                    }
                    current.productId?.let { productId ->
                        productDao.getProductById(productId)?.let { product ->
                            productDao.updateProduct(product.copy(stockQuantity = product.stockQuantity + qty))
                        }
                    }
                    comandaDao.insertMovement(
                        ComandaMovementEntity(
                            comandaId = current.comandaId,
                            description = current.description,
                            quantity = qty,
                            amount = current.unitPrice * qty,
                            authorizedBy = supervisor.name
                        )
                    )

                    // Aluguel pago na abertura: devolve o que está líquido em pagamentos de aluguel
                    var refundNote: String? = null
                    if (current.isRental) {
                        val payments = comandaDao.paymentsOf(current.comandaId)
                        val net = payments
                            .filter { it.kind == PAYMENT_RENTAL || it.kind == PAYMENT_REFUND }
                            .sumOf { it.amount }
                        if (cents(net) > 0) {
                            val method = payments.first { it.kind == PAYMENT_RENTAL }.method
                            comandaDao.insertPayment(
                                ComandaPaymentEntity(
                                    comandaId = current.comandaId,
                                    method = method,
                                    amount = -net,
                                    kind = PAYMENT_REFUND,
                                    authorizedBy = supervisor.name
                                )
                            )
                            refundNote = " Devolvido ${money(net)} (${methodLabel(method)})."
                        }
                    }
                    supervisor.name to refundNote
                }
                onResult(true, "Item removido. Autorizado por $authorizer.${refund ?: ""}")
            } catch (e: Exception) {
                onResult(false, e.localizedMessage ?: "Erro ao remover item.")
            }
        }
    }

    /**
     * Fecha a comanda. Se ainda houver saldo (total dos itens menos o que já foi pago),
     * registra esse saldo na forma escolhida. Sem saldo, fecha sem pedir forma de pagamento.
     */
    fun closeComanda(comandaId: Long, paymentMethod: String?, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                db.withTransaction {
                    val comanda = comandaDao.getComanda(comandaId)
                        ?: throw IllegalStateException("Comanda não encontrada.")
                    val total = comandaDao.totalOf(comandaId)
                    val payments = comandaDao.paymentsOf(comandaId)
                    val balance = total - payments.sumOf { it.amount }
                    if (cents(balance) > 0) {
                        val method = paymentMethod
                            ?: throw IllegalStateException("Escolha a forma de pagamento do saldo.")
                        comandaDao.insertPayment(
                            ComandaPaymentEntity(
                                comandaId = comandaId,
                                method = method,
                                amount = balance,
                                kind = PAYMENT_PAYMENT
                            )
                        )
                    }
                    val lastMethod = paymentMethod ?: payments.lastOrNull { it.amount > 0 }?.method
                    comandaDao.updateComanda(
                        comanda.copy(
                            isOpen = false,
                            closedAt = System.currentTimeMillis(),
                            paymentMethod = lastMethod,
                            paidTotal = total
                        )
                    )
                }
                onResult(true, "Comanda de ${closedName(comandaId)} fechada.")
            } catch (e: Exception) {
                onResult(false, e.localizedMessage ?: "Erro ao fechar comanda.")
            }
        }
    }

    private suspend fun closedName(comandaId: Long): String =
        comandaDao.getComanda(comandaId)?.playerName ?: "comanda"

    companion object {
        /** Nomes dos produtos de aluguel no cadastro. Não renomear: a abertura usa estes nomes. */
        const val RENTAL_NAME = "Aluguel do campo"
        const val RENTAL_LIST_NAME = "Aluguel do campo (lista)"

        fun rentalProductName(onList: Boolean): String = if (onList) RENTAL_LIST_NAME else RENTAL_NAME

        /** Produtos de aluguel não entram na lista de produtos da comanda: são lançados na abertura. */
        fun isRentalProduct(name: String): Boolean = name == RENTAL_NAME || name == RENTAL_LIST_NAME

        const val PAY_CASH = "DINHEIRO"
        const val PAY_CREDIT = "CREDITO"
        const val PAY_DEBIT = "DEBITO"
        const val PAY_PIX = "PIX"

        fun methodLabel(method: String?): String = when (method) {
            PAY_CASH -> "Dinheiro"
            PAY_CREDIT -> "Crédito"
            PAY_DEBIT -> "Débito"
            PAY_PIX -> "Pix"
            else -> "-"
        }

        private fun money(value: Double): String = String.format(Locale.forLanguageTag("pt-BR"), "R$ %.2f", value)
    }
}
