package com.ucepro.inventorycontrol.core.presentation.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ucepro.inventorycontrol.core.data.db.model.ProductEntity
import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ProductStats(
    val purchasedTotal: Int = 0,
    val stockQty: Int = 0,
    val purchasePrice: Double = 0.0,
    val defaultMarkup: Double = 0.0,
    val soldQtyTotal: Int = 0,
    val revenueTotal: Double = 0.0,
    val profitTotal: Double = 0.0
)

class DetailViewModel(
    private val repo: InventoryRepository,
    private val productId: Long
) : ViewModel() {

    val product: StateFlow<ProductEntity?> =
        repo.observeProduct(productId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val sales = repo.observeSales(productId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val agg = repo.observeSalesAgg(productId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val stats: StateFlow<ProductStats> =
        combine(product, agg) { p, a ->
            if (p == null) return@combine ProductStats()
            val soldQty = a?.soldQty ?: 0
            val revenue = a?.revenue ?: 0.0
            val cogs = soldQty * p.purchasePrice
            ProductStats(
                purchasedTotal = p.purchasedQtyTotal,
                stockQty       = p.stockQty,
                purchasePrice  = p.purchasePrice,
                defaultMarkup  = p.defaultMarkupPercent,
                soldQtyTotal   = soldQty,
                revenueTotal   = revenue,
                profitTotal    = revenue - cogs
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProductStats())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error
    fun clearError() { _error.value = null }

    fun sell(qty: Int?, customMarkup: Double?) {
        val p = product.value ?: return
        viewModelScope.launch {
            val r = repo.sellProduct(p, qty, customMarkup)
            _error.value = r.exceptionOrNull()?.message
        }
    }

    val hasSales: StateFlow<Boolean> =
        sales.map { it.isNotEmpty() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun undoLastSale() {
        val p = product.value ?: return
        viewModelScope.launch {
            val r = repo.undoLastSale(p.id)
            _error.value = r.exceptionOrNull()?.message
        }
    }

    fun deleteProduct(onDone: () -> Unit) {
        val p = product.value ?: return
        viewModelScope.launch {
            repo.deleteProduct(p.id)
            onDone()
        }
    }

    fun updateProduct(newName: String, newMarkup: Double?, newPurchasedQty: Int?) {
        val p = product.value ?: return
        viewModelScope.launch {
            val name = newName.trim()
            if (name.isEmpty()) {
                _error.value = "Введите название"
                return@launch
            }
            if (newMarkup == null) {
                _error.value = "Введите корректный процент"
                return@launch
            }
            if (newPurchasedQty == null) {
                _error.value = "Введите корректное количество закупленного"
                return@launch
            }
            val r = repo.updateProductFields(p.id, name, newMarkup, newPurchasedQty)
            _error.value = r.exceptionOrNull()?.message
        }
    }

    fun archiveOrUnarchive() {
        val p = product.value ?: return
        viewModelScope.launch {
            if (p.isArchived) repo.unarchive(p) else repo.archive(p)
        }
    }
}