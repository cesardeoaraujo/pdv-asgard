package com.example.pdvasgard.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pdvasgard.data.AppDatabase
import com.example.pdvasgard.data.AppPrefs
import com.example.pdvasgard.data.OperatorEntity
import com.example.pdvasgard.data.ROLE_SUPERVISOR
import com.example.pdvasgard.util.Pix
import com.example.pdvasgard.util.PixConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OperatorViewModel(application: Application) : AndroidViewModel(application) {

    private val operatorDao = AppDatabase.getDatabase(application).operatorDao()
    private val prefs = AppPrefs(application)

    private val currentId = MutableStateFlow(prefs.currentOperatorId)
    private val _pix = MutableStateFlow(prefs.pix)

    val operators: StateFlow<List<OperatorEntity>> = operatorDao.getAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val currentOperator: StateFlow<OperatorEntity?> =
        combine(operators, currentId) { list, id -> list.find { it.id == id } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val pix: StateFlow<PixConfig> = _pix.asStateFlow()

    fun selectOperator(id: Long) {
        prefs.currentOperatorId = id
        currentId.value = id
    }

    fun addOperator(name: String, role: String, pin: String, onResult: (Boolean, String) -> Unit) {
        val cleanName = name.trim()
        val cleanPin = pin.trim()
        if (cleanName.isEmpty()) {
            onResult(false, "Informe o nome.")
            return
        }
        if (role == ROLE_SUPERVISOR && (cleanPin.length < 4 || !cleanPin.all { it.isDigit() })) {
            onResult(false, "Supervisor precisa de um PIN de 4 dígitos numéricos.")
            return
        }
        viewModelScope.launch {
            try {
                operatorDao.insert(
                    OperatorEntity(
                        name = cleanName,
                        role = role,
                        pin = if (role == ROLE_SUPERVISOR) cleanPin else ""
                    )
                )
                onResult(true, "Cadastro de $cleanName salvo.")
            } catch (e: Exception) {
                onResult(false, "Erro ao salvar cadastro: ${e.localizedMessage}")
            }
        }
    }

    fun savePix(config: PixConfig, onResult: (Boolean, String) -> Unit) {
        val cleanConfig = config.copy(
            key = config.key.trim(),
            merchantName = config.merchantName.trim(),
            city = config.city.trim()
        )
        when {
            !Pix.isValidKey(cleanConfig.key) ->
                onResult(false, "Chave Pix inválida. Use um e-mail ou celular com DDD.")
            cleanConfig.merchantName.isEmpty() ->
                onResult(false, "Informe o nome do recebedor.")
            cleanConfig.city.isEmpty() ->
                onResult(false, "Informe a cidade do recebedor.")
            else -> {
                prefs.pix = cleanConfig
                _pix.value = cleanConfig
                onResult(true, "Dados do Pix salvos.")
            }
        }
    }
}
