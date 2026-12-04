package com.example.pdvasgard.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pdvasgard.data.AppDatabase
import com.example.pdvasgard.data.Categories
import com.example.pdvasgard.data.ProductEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Cadastro de produtos e estoque. */
class ProductViewModel(application: Application) : AndroidViewModel(application) {

    private val productDao = AppDatabase.getDatabase(application).productDao()

    val products: StateFlow<List<ProductEntity>> = productDao.getAllProducts()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Cria (id nulo) ou atualiza um produto. */
    fun save(
        id: Long?,
        name: String,
        price: Double,
        stock: Int,
        category: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val cleanName = name.trim()
        when {
            cleanName.isEmpty() -> {
                onResult(false, "Informe o nome do produto.")
                return
            }
            price < 0 -> {
                onResult(false, "Informe um preço válido.")
                return
            }
            stock < 0 -> {
                onResult(false, "Informe um estoque válido.")
                return
            }
            category !in Categories.all -> {
                onResult(false, "Escolha uma categoria.")
                return
            }
        }
        viewModelScope.launch {
            try {
                if (id == null) {
                    productDao.insertProduct(
                        ProductEntity(name = cleanName, price = price, stockQuantity = stock, category = category)
                    )
                    onResult(true, "Produto cadastrado.")
                } else {
                    val current = productDao.getProductById(id)
                        ?: throw IllegalStateException("Produto não encontrado.")
                    productDao.updateProduct(
                        current.copy(name = cleanName, price = price, stockQuantity = stock, category = category)
                    )
                    onResult(true, "Produto atualizado.")
                }
            } catch (e: Exception) {
                onResult(false, "Erro ao salvar produto: ${e.localizedMessage}")
            }
        }
    }

    /** Entrada (delta positivo) ou baixa manual (delta negativo) de estoque. Não fica abaixo de zero. */
    fun adjustStock(product: ProductEntity, delta: Int) {
        viewModelScope.launch {
            productDao.getProductById(product.id)?.let { current ->
                productDao.updateProduct(
                    current.copy(stockQuantity = (current.stockQuantity + delta).coerceAtLeast(0))
                )
            }
        }
    }

    fun delete(product: ProductEntity) {
        viewModelScope.launch {
            productDao.deleteProduct(product)
        }
    }
}
