package bo.saludencasa.features.registry.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bo.saludencasa.features.registry.domain.model.RegistryError
import bo.saludencasa.features.registry.domain.model.RegistryRecord
import bo.saludencasa.features.registry.domain.model.RegistryRecordResult
import bo.saludencasa.features.registry.domain.model.RegistryView
import bo.saludencasa.features.registry.domain.usecase.GetRegistryRecordUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface RegistryDetailUiState {
    data object Loading : RegistryDetailUiState

    data class Content(
        val record: RegistryRecord,
    ) : RegistryDetailUiState

    data object NotFound : RegistryDetailUiState

    data class Failed(
        val error: RegistryError,
    ) : RegistryDetailUiState
}

class RegistryDetailViewModel(
    private val requestId: String,
    private val view: RegistryView,
    private val getRecord: GetRegistryRecordUseCase,
) : ViewModel() {
    private val state = MutableStateFlow<RegistryDetailUiState>(RegistryDetailUiState.Loading)
    val uiState: StateFlow<RegistryDetailUiState> = state.asStateFlow()

    init {
        load()
    }

    fun load() {
        state.value = RegistryDetailUiState.Loading
        viewModelScope.launch {
            state.value =
                when (val result = getRecord(requestId, view)) {
                    is RegistryRecordResult.Loaded -> RegistryDetailUiState.Content(result.record)
                    RegistryRecordResult.NotFound -> RegistryDetailUiState.NotFound
                    is RegistryRecordResult.Failure -> RegistryDetailUiState.Failed(result.error)
                }
        }
    }
}
