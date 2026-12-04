package com.example.pdvasgard.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pdvasgard.data.AppDatabase
import com.example.pdvasgard.data.AppPrefs
import com.example.pdvasgard.data.ComandaEntity
import com.example.pdvasgard.data.ComandaItemEntity
import com.example.pdvasgard.data.ComandaMovementEntity
import com.example.pdvasgard.data.TYPE_PLAYER
import com.example.pdvasgard.data.TYPE_VISITOR
import com.example.pdvasgard.data.WorkDayEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Uma comanda fechada dentro do relatório, com o total já calculado a partir dos itens. */
data class ReportComanda(val comanda: ComandaEntity, val total: Double)

/** Produto agregado no relatório (todas as comandas do dia). */
data class ReportItem(val description: String, val quantity: Int, val amount: Double)

data class DayReport(
    val day: WorkDayEntity,
    val comandas: List<ReportComanda>,
    val items: List<ReportItem>,
    val removals: List<ComandaMovementEntity>,
    /** Líquido recebido por forma de pagamento: inclui aluguel de comandas abertas e devoluções (negativas). */
    val byPayment: Map<String, Double>,
    val playerCount: Int,
    val visitorCount: Int,
    val zeroedCount: Int
) {
    val total: Double
        get() = comandas.sumOf { it.total }

    /** Dinheiro que deveria estar no caixa: troco inicial + pagamentos em dinheiro. */
    val expectedCash: Double
        get() = (day.openingCash ?: 0.0) + (byPayment[ComandaViewModel.PAY_CASH] ?: 0.0)
}

class DayViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val dayDao = db.workDayDao()
    private val comandaDao = db.comandaDao()
    private val operatorDao = db.operatorDao()
    private val prefs = AppPrefs(application)

    val openDay: StateFlow<WorkDayEntity?> = dayDao.getOpen()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val closedDays: StateFlow<List<WorkDayEntity>> = dayDao.getClosedDays()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val openComandasCount: StateFlow<Int> = comandaDao.countOpen()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private suspend fun currentOperatorName(): String? {
        val id = prefs.currentOperatorId
        if (id == AppPrefs.NO_OPERATOR) return null
        return operatorDao.getById(id)?.name
    }

    fun openDay(openingCash: Double?, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                if (openingCash != null && openingCash < 0) {
                    onResult(false, "O troco inicial não pode ser negativo.")
                    return@launch
                }
                if (dayDao.getOpenNow() != null) {
                    onResult(false, "O dia já está aberto.")
                    return@launch
                }
                val name = currentOperatorName()
                if (name == null) {
                    onResult(false, "Selecione o vendedor do turno na aba Config.")
                    return@launch
                }
                dayDao.insert(WorkDayEntity(openedBy = name, openingCash = openingCash))
                onResult(true, "Dia aberto por $name.")
            } catch (e: Exception) {
                onResult(false, "Erro ao abrir o dia: ${e.localizedMessage}")
            }
        }
    }

    /** Fecha o dia. Só é permitido sem comandas abertas. Devolve o id do dia fechado. */
    fun closeDay(countedCash: Double?, onResult: (Long?, String) -> Unit) {
        viewModelScope.launch {
            try {
                val day = dayDao.getOpenNow()
                if (day == null) {
                    onResult(null, "Não há dia aberto.")
                    return@launch
                }
                val open = comandaDao.countOpenNow()
                if (open > 0) {
                    onResult(null, "Feche as $open comanda(s) aberta(s) antes de fechar o dia.")
                    return@launch
                }
                val closer = currentOperatorName() ?: day.openedBy
                dayDao.update(
                    day.copy(
                        closedAt = System.currentTimeMillis(),
                        closedBy = closer,
                        closingCash = countedCash
                    )
                )
                onResult(day.id, "Dia fechado por $closer.")
            } catch (e: Exception) {
                onResult(null, "Erro ao fechar o dia: ${e.localizedMessage}")
            }
        }
    }

    /** Comandas fechadas de um dia, com o total, para a lista de auditoria. */
    suspend fun closedComandasOf(dayId: Long): List<ReportComanda> =
        comandaDao.closedOfDay(dayId).map { ReportComanda(it, comandaDao.totalOf(it.id)) }

    /** Relatório de auditoria de uma comanda fechada. */
    suspend fun buildComandaReport(comandaId: Long): ComandaReport? = loadComandaReport(comandaDao, comandaId)

    /** Monta o relatório de um dia (aberto ou fechado) a partir das comandas fechadas nele. */
    suspend fun buildReport(dayId: Long): DayReport? {
        val day = dayDao.getById(dayId) ?: return null
        val allItems = mutableListOf<ComandaItemEntity>()
        val rows = comandaDao.closedOfDay(dayId).map { comanda ->
            val items = comandaDao.itemsOnce(comanda.id)
            allItems += items
            ReportComanda(comanda, items.sumOf { it.unitPrice * it.quantity })
        }
        val items = allItems
            .groupBy { it.description }
            .map { (description, list) ->
                ReportItem(
                    description = description,
                    quantity = list.sumOf { it.quantity },
                    amount = list.sumOf { it.unitPrice * it.quantity }
                )
            }
            .sortedByDescending { it.amount }
        val byPayment = comandaDao.paymentsOfDay(dayId)
            .groupBy { it.method }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        return DayReport(
            day = day,
            comandas = rows,
            items = items,
            removals = comandaDao.movementsOfDay(dayId),
            byPayment = byPayment,
            playerCount = rows.count { it.comanda.type == TYPE_PLAYER },
            visitorCount = rows.count { it.comanda.type == TYPE_VISITOR },
            zeroedCount = rows.count { cents(it.total) == 0L }
        )
    }
}
