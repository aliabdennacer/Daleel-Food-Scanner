package com.daleel.scanner.ui.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.daleel.scanner.data.HistoryEntry
import com.daleel.scanner.data.HistoryStore
import com.daleel.scanner.data.LocalProductStore
import com.daleel.scanner.data.Lookup
import com.daleel.scanner.data.ProductRepository
import com.daleel.scanner.domain.CosmeticAnalysis
import com.daleel.scanner.domain.CosmeticScoring
import com.daleel.scanner.domain.FoodAnalysis
import com.daleel.scanner.domain.FoodScoring
import com.daleel.scanner.domain.Product
import com.daleel.scanner.domain.ProductKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ResultState {
    data object Loading : ResultState
    data object NotFound : ResultState
    data object Failed : ResultState
    /** fromLabel: scored from the user's own label photo rather than the online database. */
    data class Food(val product: Product, val analysis: FoodAnalysis, val fromLabel: Boolean = false) : ResultState
    data class Cosmetic(val product: Product, val analysis: CosmeticAnalysis, val fromLabel: Boolean = false) : ResultState
}

class ResultViewModel(
    private val repository: ProductRepository,
    private val history: HistoryStore,
    private val localProducts: LocalProductStore,
    private val barcode: String,
    private val kind: ProductKind,
    private val arabic: Boolean,
) : ViewModel() {

    private val _state = MutableStateFlow<ResultState>(ResultState.Loading)
    val state: StateFlow<ResultState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = ResultState.Loading
        viewModelScope.launch {
            // Products added from an AI photo have no real barcode: they only live on the phone.
            if (barcode.startsWith(AI_PREFIX)) {
                val local = localProducts.get(barcode)
                if (local != null) show(local, fromLabel = true) else _state.value = ResultState.NotFound
                return@launch
            }
            when (val result = repository.lookup(barcode, kind, arabic)) {
                is Lookup.Found -> show(result.product, fromLabel = false)
                Lookup.NotFound -> {
                    val local = localProducts.get(barcode)
                    if (local != null) show(local, fromLabel = true) else _state.value = ResultState.NotFound
                }
                is Lookup.Failed -> {
                    // Offline: a product the user photographed still opens.
                    val local = localProducts.get(barcode)
                    if (local != null) show(local, fromLabel = true) else _state.value = ResultState.Failed
                }
            }
        }
    }

    private suspend fun show(product: Product, fromLabel: Boolean) {
        val (state, score) = withContext(Dispatchers.Default) {
            if (product.kind == ProductKind.FOOD) {
                val analysis = FoodScoring.analyse(product)
                ResultState.Food(product, analysis, fromLabel) to analysis.score
            } else {
                val analysis = CosmeticScoring.analyse(product)
                ResultState.Cosmetic(product, analysis, fromLabel) to analysis.score
            }
        }
        history.add(
            HistoryEntry(
                barcode = barcode,
                kind = product.kind,
                name = product.name,
                brand = product.brand,
                score = score,
                imageUrl = product.imageUrl,
                timestamp = System.currentTimeMillis(),
            )
        )
        _state.value = state
    }

    companion object {
        const val AI_PREFIX = "ai-"

        fun factory(
            repository: ProductRepository,
            history: HistoryStore,
            localProducts: LocalProductStore,
            barcode: String,
            kind: ProductKind,
            arabic: Boolean,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ResultViewModel(repository, history, localProducts, barcode, kind, arabic) }
        }
    }
}
