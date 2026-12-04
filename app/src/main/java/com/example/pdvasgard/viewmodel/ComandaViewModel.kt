package com.example.pdvasgard.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.pdvasgard.data.AppDatabase
import com.example.pdvasgard.data.AppPrefs
import com.example.pdvasgard.data.ComandaEntity
import com.example.pdvasgard.data.ComandaItemEntity
import com.example.pdvasgard.data.ComandaMovementEntity
import com.example.pdvasgard.data.ComandaSummary
import com.example.pdvasgard.data.ProductEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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

    /**
     * Abre a comanda com o vendedor do turno e lança o aluguel do campo.
     * [onList] escolhe a tarifa de lista; o preço vem do cadastro de Produtos.
     * Devolve o id da comanda.
     */
    fun openComanda(name: String, phone: String, onList: Boolean, onResult: (Long?, String) -> Unit) {
        val cleanName = name.trim()
        val cleanPhone = phone.filter { it.isDigit() }
        if (cleanName.isEmpty()) {
            onResult(null, "Informe o nome do jogador.")
            return
        }
        if (cleanPhone.length < 8) {
            onResult(null, "Informe um celular válido.")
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
                val rental = productDao.getProductByName(rentalProductName(onList))
                    ?: throw IllegalStateException(
                        "Cadastre o produto \"${rentalProductName(onList)}\" em Produtos antes de abrir comandas."
                    )
                val comandaId = db.withTransaction {
                    val id = comandaDao.insertComanda(
                        ComandaEntity(
                            playerName = cleanName,
                            playerPhone = cleanPhone,
                            openedBy = operator.name,
                            dayId = day.id
                        )
                    )
                    comandaDao.insertItem(
                        ComandaItemEntity(
                            comandaId = id,
                            productId = null,
                            description = rental.name,
                            unitPrice = rental.price,
                            quantity = 1
                        )
                    )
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
     */
    fun removeFromComanda(
        item: ComandaItemEntity,
        all: Boolean,
        supervisorPin: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val authorizer = db.withTransaction {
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
                    supervisor.name
                }
                onResult(true, "Item removido. Autorizado por $authorizer.")
            } catch (e: Exception) {
                onResult(false, e.localizedMessage ?: "Erro ao remover item.")
            }
        }
    }

    /** Fecha a comanda registrando a forma de pagamento e o total pago. */
    fun closeComanda(comandaId: Long, paymentMethod: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val total = comandaDao.totalOf(comandaId)
                val comanda = comandaDao.getComanda(comandaId)
                    ?: throw IllegalStateException("Comanda não encontrada.")
                comandaDao.updateComanda(
                    comanda.copy(
                        isOpen = false,
                        closedAt = System.currentTimeMillis(),
                        paymentMethod = paymentMethod,
                        paidTotal = total
                    )
                )
                onResult(true, "Comanda de ${comanda.playerName} fechada.")
            } catch (e: Exception) {
                onResult(false, "Erro ao fechar comanda: ${e.localizedMessage}")
            }
        }
    }

    companion object {
        /** Nomes dos produtos de aluguel no cadastro. Não renomear: a abertura usa estes nomes. */
        const val RENTAL_NAME = "Aluguel do campo"
        const val RENTAL_LIST_NAME = "Aluguel do campo (lista)"

        fun rentalProductName(onList: Boolean): String = if (onList) RENTAL_LIST_NAME else RENTAL_NAME

        const val PAY_CASH = "DINHEIRO"
        const val PAY_CREDIT = "CREDITO"
        const val PAY_DEBIT = "DEBITO"
        const val PAY_PIX = "PIX"
    }
}
