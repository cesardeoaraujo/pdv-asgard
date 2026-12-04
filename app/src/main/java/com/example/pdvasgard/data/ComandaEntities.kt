package com.example.pdvasgard.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Tipo de comanda: jogador paga o aluguel na abertura; visitante só consome. */
const val TYPE_PLAYER = "JOGADOR"
const val TYPE_VISITOR = "VISITANTE"

/** Tipo de lançamento financeiro na comanda. */
const val PAYMENT_RENTAL = "ALUGUEL"
const val PAYMENT_PAYMENT = "PAGAMENTO"
const val PAYMENT_REFUND = "DEVOLUCAO"

/** Comanda aberta para um jogador (ou visitante) durante o dia. */
@Entity(tableName = "comandas")
data class ComandaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val playerName: String,
    val playerPhone: String,
    val openedAt: Long = System.currentTimeMillis(),
    val closedAt: Long? = null,
    val isOpen: Boolean = true,
    val openedBy: String? = null,
    val paymentMethod: String? = null,
    val paidTotal: Double? = null,
    val dayId: Long? = null,
    @ColumnInfo(defaultValue = "'JOGADOR'")
    val type: String = TYPE_PLAYER
)

/**
 * Pagamento, aluguel pago na abertura, pagamento do saldo no fechamento ou devolução.
 * Devolução tem [amount] negativo. [authorizedBy] só existe nas devoluções.
 */
@Entity(
    tableName = "comanda_payments",
    foreignKeys = [
        ForeignKey(
            entity = ComandaEntity::class,
            parentColumns = ["id"],
            childColumns = ["comandaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("comandaId")]
)
data class ComandaPaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val comandaId: Long,
    val method: String,
    val amount: Double,
    val kind: String,
    val createdAt: Long = System.currentTimeMillis(),
    val authorizedBy: String? = null
)

/**
 * Item lançado em uma comanda. [productId] é null para serviços (ex.: aluguel do campo),
 * que não mexem no estoque.
 */
@Entity(
    tableName = "comanda_items",
    foreignKeys = [
        ForeignKey(
            entity = ComandaEntity::class,
            parentColumns = ["id"],
            childColumns = ["comandaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("comandaId")]
)
data class ComandaItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val comandaId: Long,
    val productId: Long?,
    val description: String,
    val unitPrice: Double,
    val quantity: Int,
    /** Aluguel do campo lançado na abertura: removê-lo exige devolução do valor pago. */
    @ColumnInfo(defaultValue = "0")
    val isRental: Boolean = false
)

/** Registro de remoção de item, com o supervisor que autorizou. */
@Entity(
    tableName = "comanda_movements",
    foreignKeys = [
        ForeignKey(
            entity = ComandaEntity::class,
            parentColumns = ["id"],
            childColumns = ["comandaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("comandaId")]
)
data class ComandaMovementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val comandaId: Long,
    val description: String,
    val quantity: Int,
    val amount: Double,
    val authorizedBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** Linha de resumo de uma comanda aberta, com o total já somado. */
data class ComandaSummary(
    val id: Long,
    val playerName: String,
    val playerPhone: String,
    val openedAt: Long,
    val openedBy: String?,
    val total: Double,
    val type: String
)
