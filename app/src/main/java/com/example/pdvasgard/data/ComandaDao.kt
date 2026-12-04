package com.example.pdvasgard.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ComandaDao {

    @Insert
    suspend fun insertComanda(comanda: ComandaEntity): Long

    @Update
    suspend fun updateComanda(comanda: ComandaEntity)

    @Query("SELECT * FROM comandas WHERE id = :id")
    suspend fun getComanda(id: Long): ComandaEntity?

    @Query(
        "SELECT c.id AS id, c.playerName AS playerName, c.playerPhone AS playerPhone, " +
            "c.openedAt AS openedAt, c.openedBy AS openedBy, c.type AS type, " +
            "COALESCE(SUM(i.unitPrice * i.quantity), 0) AS total " +
            "FROM comandas c LEFT JOIN comanda_items i ON i.comandaId = c.id " +
            "WHERE c.isOpen = 1 GROUP BY c.id ORDER BY c.openedAt DESC"
    )
    fun getOpenComandas(): Flow<List<ComandaSummary>>

    @Query("SELECT COALESCE(SUM(unitPrice * quantity), 0) FROM comanda_items WHERE comandaId = :comandaId")
    suspend fun totalOf(comandaId: Long): Double

    @Insert
    suspend fun insertItem(item: ComandaItemEntity): Long

    @Update
    suspend fun updateItem(item: ComandaItemEntity)

    @Delete
    suspend fun deleteItem(item: ComandaItemEntity)

    @Query("SELECT * FROM comanda_items WHERE id = :id")
    suspend fun getItem(id: Long): ComandaItemEntity?

    @Query("SELECT * FROM comanda_items WHERE comandaId = :comandaId AND productId = :productId LIMIT 1")
    suspend fun getItemByProduct(comandaId: Long, productId: Long): ComandaItemEntity?

    @Query("SELECT * FROM comanda_items WHERE comandaId = :comandaId ORDER BY id ASC")
    fun getItems(comandaId: Long): Flow<List<ComandaItemEntity>>

    @Insert
    suspend fun insertMovement(movement: ComandaMovementEntity): Long

    @Insert
    suspend fun insertPayment(payment: ComandaPaymentEntity): Long

    @Query("SELECT * FROM comanda_payments WHERE comandaId = :comandaId ORDER BY id ASC")
    fun getPayments(comandaId: Long): Flow<List<ComandaPaymentEntity>>

    @Query("SELECT * FROM comanda_payments WHERE comandaId = :comandaId ORDER BY id ASC")
    suspend fun paymentsOf(comandaId: Long): List<ComandaPaymentEntity>

    /** Soma de tudo que entrou (positivo) ou saiu (devolução, negativo) da comanda. */
    @Query("SELECT COALESCE(SUM(amount), 0) FROM comanda_payments WHERE comandaId = :comandaId")
    suspend fun paidOf(comandaId: Long): Double

    /** Pagamentos de todas as comandas do dia, abertas ou fechadas, para o caixa. */
    @Query(
        "SELECT p.* FROM comanda_payments p INNER JOIN comandas c ON c.id = p.comandaId " +
            "WHERE c.dayId = :dayId ORDER BY p.id ASC"
    )
    suspend fun paymentsOfDay(dayId: Long): List<ComandaPaymentEntity>

    @Query("SELECT COUNT(*) FROM comandas WHERE isOpen = 1")
    fun countOpen(): Flow<Int>

    @Query("SELECT COUNT(*) FROM comandas WHERE isOpen = 1")
    suspend fun countOpenNow(): Int

    @Query("SELECT * FROM comandas WHERE dayId = :dayId AND isOpen = 0 ORDER BY openedAt ASC")
    suspend fun closedOfDay(dayId: Long): List<ComandaEntity>

    @Query("SELECT * FROM comanda_items WHERE comandaId = :comandaId ORDER BY id ASC")
    suspend fun itemsOnce(comandaId: Long): List<ComandaItemEntity>

    @Query("SELECT * FROM comanda_movements WHERE comandaId = :comandaId ORDER BY createdAt ASC")
    suspend fun movementsOf(comandaId: Long): List<ComandaMovementEntity>

    @Query(
        "SELECT m.* FROM comanda_movements m INNER JOIN comandas c ON c.id = m.comandaId " +
            "WHERE c.dayId = :dayId ORDER BY m.createdAt ASC"
    )
    suspend fun movementsOfDay(dayId: Long): List<ComandaMovementEntity>
}
