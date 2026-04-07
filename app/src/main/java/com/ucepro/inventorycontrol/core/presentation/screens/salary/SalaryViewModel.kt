package com.ucepro.inventorycontrol.core.presentation.screens.salary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ucepro.inventorycontrol.core.data.db.interfaces.SalaryDao
import com.ucepro.inventorycontrol.core.data.db.model.SalaryEntity
import com.ucepro.inventorycontrol.core.domain.manager.AccessManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SalaryViewModel(
    private val dao: SalaryDao,
    private val accessManager: AccessManager
) : ViewModel() {

    private val _error = MutableStateFlow<String?>(null)

    val state: StateFlow<SalaryUiState> = combine(
        dao.observeAll(),
        _error,
        accessManager.isRestrictedFlow
    ) { payments, error, isRestricted ->
        val isRestricted = accessManager.isRestricted()
        SalaryUiState(
            payments  = payments,
            totalPaid = payments.sumOf { it.amount },
            error     = error,
            isRestricted = isRestricted
        )
    }.stateIn(
        scope         = viewModelScope,
        started       = SharingStarted.WhileSubscribed(5_000),
        initialValue  = SalaryUiState(),
    )

    fun addPayment(amountStr: String, comment: String) {
        if (accessManager.isRestricted()) return
        val amount = amountStr.trim().replace(",", ".").toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            _error.value = "Введите корректную сумму"
            return
        }
        viewModelScope.launch {
            dao.insert(
                SalaryEntity(
                    amount = amount,
                    comment = comment.trim(),
                    createdAt = System.currentTimeMillis(),
                )
            )
            _error.value = null
        }
    }

    fun deletePayment(id: Long) {
        if (accessManager.isRestricted()) return
        viewModelScope.launch { dao.deleteById(id) }
    }

    fun clearError() { _error.value = null }
}