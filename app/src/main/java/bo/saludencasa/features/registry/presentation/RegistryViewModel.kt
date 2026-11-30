package bo.saludencasa.features.registry.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bo.saludencasa.core.util.AppointmentZone
import bo.saludencasa.features.registry.domain.model.RegistryError
import bo.saludencasa.features.registry.domain.model.RegistryPageResult
import bo.saludencasa.features.registry.domain.model.RegistryQuery
import bo.saludencasa.features.registry.domain.model.RegistryRecord
import bo.saludencasa.features.registry.domain.model.RegistryView
import bo.saludencasa.features.registry.domain.usecase.GetRegistryPageUseCase
import bo.saludencasa.features.requests.domain.model.RequestStatus
import bo.saludencasa.features.services.domain.model.AttentionRange
import bo.saludencasa.features.services.domain.model.DayRange
import bo.saludencasa.features.services.domain.model.IncomePeriod
import bo.saludencasa.features.services.domain.model.ServiceStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

// Each view keeps its own status, and both share the dates (docs/decisions.md, 2026-11-29, HU-33).
data class RegistryFilters(
    val view: RegistryView = RegistryView.REQUESTS,
    val requestStatus: RequestStatus? = null,
    val attentionStatus: ServiceStatus? = null,
    val period: IncomePeriod = IncomePeriod.All,
    val days: DayRange? = null,
)

sealed interface RegistryListState {
    data object Loading : RegistryListState

    data object Empty : RegistryListState

    data class Content(
        val records: List<RegistryRecord>,
        val loadingMore: Boolean = false,
        val endReached: Boolean,
        val notice: RegistryError? = null,
    ) : RegistryListState

    data class Failed(
        val error: RegistryError,
    ) : RegistryListState
}

data class RegistryUiState(
    val filters: RegistryFilters = RegistryFilters(),
    val list: RegistryListState = RegistryListState.Loading,
)

class RegistryViewModel(
    private val getPage: GetRegistryPageUseCase,
    private val today: () -> LocalDate = { LocalDate.now(AppointmentZone) },
) : ViewModel() {
    private val state = MutableStateFlow(RegistryUiState())
    val uiState: StateFlow<RegistryUiState> = state.asStateFlow()

    // The query the list on screen was read with, so the next page asks for the same one.
    private var readQuery: RegistryQuery? = null
    private var firstPageJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        load()
    }

    fun onViewChange(view: RegistryView) = changeFilters { it.copy(view = view) }

    fun onRequestStatusChange(status: RequestStatus?) = changeFilters { it.copy(requestStatus = status) }

    fun onAttentionStatusChange(status: ServiceStatus?) = changeFilters { it.copy(attentionStatus = status) }

    fun onPeriodChange(period: IncomePeriod) = changeFilters { it.copy(period = period) }

    private fun changeFilters(change: (RegistryFilters) -> RegistryFilters) {
        val current = state.value.filters
        val changed = change(current)
        if (changed == current) return
        state.update { it.copy(filters = changed) }
        load()
    }

    fun load() {
        loadMoreJob?.cancel()
        firstPageJob?.cancel()
        val query = currentQuery()
        state.update { it.copy(filters = it.filters.copy(days = daysOf(it.filters)), list = RegistryListState.Loading) }
        firstPageJob =
            viewModelScope.launch {
                val page = getPage(query, offset = 0)
                state.update { it.copy(list = page.toFirstState(query)) }
            }
    }

    // On every resume: a failed read leaves the list on screen as it was, and a read
    // overtaken by a new filter is dropped.
    fun refresh() {
        val query = currentQuery()
        viewModelScope.launch {
            val page = getPage(query, offset = 0)
            if (page !is RegistryPageResult.Loaded || query != currentQuery()) return@launch
            loadMoreJob?.cancel()
            state.update { it.copy(list = page.toFirstState(query)) }
        }
    }

    fun onLoadMore() {
        val content = state.value.list as? RegistryListState.Content ?: return
        val query = readQuery ?: return
        if (content.endReached || content.loadingMore) return

        state.update { it.copy(list = content.copy(loadingMore = true, notice = null)) }
        loadMoreJob =
            viewModelScope.launch {
                val page = getPage(query, offset = content.records.size)
                state.update { current ->
                    val list = current.list as? RegistryListState.Content ?: return@update current
                    current.copy(
                        list =
                            when (page) {
                                is RegistryPageResult.Loaded -> {
                                    list.copy(
                                        // A new row moves every offset by one, which brings a row
                                        // back, and a repeated key throws a LazyColumn.
                                        records = (list.records + page.records).distinctBy(RegistryRecord::requestId),
                                        loadingMore = false,
                                        endReached = page.endReached,
                                    )
                                }

                                is RegistryPageResult.Failure -> {
                                    list.copy(loadingMore = false, notice = page.error)
                                }
                            },
                    )
                }
            }
    }

    private fun currentQuery(): RegistryQuery {
        val filters = state.value.filters
        val range = daysOf(filters)?.toAttentionRange(AppointmentZone) ?: AttentionRange.All
        return when (filters.view) {
            RegistryView.REQUESTS -> RegistryQuery.Requests(filters.requestStatus, range)
            RegistryView.ATTENTIONS -> RegistryQuery.Attentions(filters.attentionStatus, range)
        }
    }

    private fun daysOf(filters: RegistryFilters): DayRange? = filters.period.days(today())

    private fun RegistryPageResult.toFirstState(query: RegistryQuery): RegistryListState =
        when (this) {
            is RegistryPageResult.Loaded -> {
                readQuery = query
                if (records.isEmpty()) {
                    RegistryListState.Empty
                } else {
                    RegistryListState.Content(records = records, endReached = endReached)
                }
            }

            is RegistryPageResult.Failure -> {
                RegistryListState.Failed(error)
            }
        }
}
