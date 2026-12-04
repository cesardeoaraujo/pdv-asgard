package com.example.pdvasgard.data

/** Categorias de produto usadas no cadastro e nos filtros. */
object Categories {
    const val CONSUMIVEIS = "Consumíveis"
    const val BEBIDAS = "Bebidas"
    const val SERVICOS = "Aluguel/Serviços"

    val all = listOf(CONSUMIVEIS, BEBIDAS, SERVICOS)
}

/** Abaixo desta quantidade o estoque aparece em destaque. */
const val LOW_STOCK_THRESHOLD = 5
