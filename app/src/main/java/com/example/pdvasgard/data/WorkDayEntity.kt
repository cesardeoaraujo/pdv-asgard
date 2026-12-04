package com.example.pdvasgard.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Um dia de operação: aberto pelo vendedor do turno e fechado com a conferência do caixa. */
@Entity(tableName = "work_days")
data class WorkDayEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val openedAt: Long = System.currentTimeMillis(),
    val closedAt: Long? = null,
    val openedBy: String,
    val closedBy: String? = null,
    val openingCash: Double? = null,
    val closingCash: Double? = null
)

@Dao
interface WorkDayDao {

    @Query("SELECT * FROM work_days WHERE closedAt IS NULL ORDER BY openedAt DESC LIMIT 1")
    fun getOpen(): Flow<WorkDayEntity?>

    @Query("SELECT * FROM work_days WHERE closedAt IS NULL ORDER BY openedAt DESC LIMIT 1")
    suspend fun getOpenNow(): WorkDayEntity?

    @Query("SELECT * FROM work_days WHERE closedAt IS NOT NULL ORDER BY openedAt DESC")
    fun getClosedDays(): Flow<List<WorkDayEntity>>

    @Query("SELECT * FROM work_days WHERE id = :id")
    suspend fun getById(id: Long): WorkDayEntity?

    @Insert
    suspend fun insert(day: WorkDayEntity): Long

    @Update
    suspend fun update(day: WorkDayEntity)
}
