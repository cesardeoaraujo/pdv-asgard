package com.example.pdvasgard.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

const val ROLE_VENDEDOR = "VENDEDOR"
const val ROLE_SUPERVISOR = "SUPERVISOR"

/** Vendedor ou supervisor. [pin] só é usado por supervisores (autorizam remoções). */
@Entity(tableName = "operators")
data class OperatorEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val role: String,
    val pin: String
)

@Dao
interface OperatorDao {

    @Query("SELECT * FROM operators ORDER BY name ASC")
    fun getAll(): Flow<List<OperatorEntity>>

    @Insert
    suspend fun insert(operator: OperatorEntity): Long

    @Query("SELECT * FROM operators WHERE id = :id")
    suspend fun getById(id: Long): OperatorEntity?

    @Query("SELECT * FROM operators WHERE role = 'SUPERVISOR' AND pin = :pin LIMIT 1")
    suspend fun findSupervisorByPin(pin: String): OperatorEntity?
}
