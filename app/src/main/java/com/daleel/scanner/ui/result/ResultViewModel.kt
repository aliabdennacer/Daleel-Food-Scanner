package com.daleel.scanner.ui.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.daleel.scanner.data.HistoryEntry
import com.daleel.scanner.data.HistoryStore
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
    data class Food(val product: Product, val analysis: FoodAnalysis) : ResultState
    data class Cosmetic(val product: Product, val analysis: CosmeticAnalysis) : ResultState
}

class ResultViewModel(
    private val repository: ProductRepository,
    private val history: HistoryStore,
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
            _state.value = when (val result = repository.lookup(barcode, kind, arabic)) {
                is Lookup.Found -> {
                    val product = result.product
                    val (state, score) = withContext(Dispatchers.Default) {
                        if (product.kind == ProductKind.FOOD) {
                            val analysis = FoodScoring.analyse(product)
                            ResultState.Food(product, analysis) to analysis.score
                        } else {
                            val analysis = CosmeticScoring.analyse(product)
                            ResultState.Cosmetic(product, analysis) to analysis.score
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
                    state
                }
                Lookup.NotFound -> ResultState.NotFound
                is Lookup.Failed -> ResultState.Failed
            }
        }
    }

    companion object {
        fun factory(
            repository: ProductRepository,
            history: HistoryStore,
            barcode: String,
            kind: ProductKind,
            arabic: Boolean,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ResultViewModel(repository, history, barcode, kind, arabic) }
        }
    }
}
