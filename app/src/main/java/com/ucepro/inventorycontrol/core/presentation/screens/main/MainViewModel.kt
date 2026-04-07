package com.ucepro.inventorycontrol.core.presentation.screens.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ucepro.inventorycontrol.core.data.db.model.ProductEntity
import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val repo: InventoryRepository) : ViewModel() {

    val products = repo.observeActiveProducts()
        .map { list -> list.sortedBy { it.name.lowercase() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    fun clearError() { _error.value = null }

    fun addProduct(
        name: String,
        qty: Int?,
        purchasePrice: Double?,
        markup: Double?,
        excludeFromInvested: Boolean
    ) {
        viewModelScope.launch {
            val r = repo.addProduct(name, qty, purchasePrice, markup, excludeFromInvested)
            _error.value = r.exceptionOrNull()?.message
        }
    }

    fun archive(product: ProductEntity) {
        viewModelScope.launch { repo.archive(product) }
    }
}