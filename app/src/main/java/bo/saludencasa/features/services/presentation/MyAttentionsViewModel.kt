package bo.saludencasa.features.services.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bo.saludencasa.core.util.AppointmentZone
import bo.saludencasa.core.util.ListRefresh
import bo.saludencasa.core.util.ListRefresher
import bo.saludencasa.features.services.domain.model.AttentionRange
import bo.saludencasa.features.services.domain.model.AttentionSide
import bo.saludencasa.features.services.domain.model.AttentionSummary
import bo.saludencasa.features.services.domain.model.DayRange
import bo.saludencasa.features.services.domain.model.Income
import bo.saludencasa.features.services.domain.model.IncomePeriod
import bo.saludencasa.features.services.domain.model.IncomeResult
import bo.saludencasa.features.services.domain.model.MyAttentionsPageResult
import bo.saludencasa.features.services.domain.model.ServiceError
import bo.saludencasa.features.services.domain.usecase.GetMyAttentionsUseCase
import bo.saludencasa.features.services.domain.usecase.GetMyIncomeUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

// The professional's side only: the filter it was read with and what it sums.
data class IncomeHeader(
    val period: IncomePeriod,
    val days: DayRange?,
    val income: Income,
)

sealed interface MyAttentionsUiState {
    data object Loading : MyAttentionsUiState

    data object Empty : MyAttentionsUiState

    // docs/decisions.md, 2026-11-28, HU-32, a range without attentions is not Empty.
    data class Content(
        val attentions: List<AttentionSummary>,
        val loadingMore: Boolean = false,
        val endReached: Boolean,
        val notice: ServiceError? = null,
        val income: IncomeHeader? = null,
    ) : MyAttentionsUiState

    data class Failed(
        val error: ServiceError,
    ) : MyAttentionsUiState
}

class MyAttentionsViewModel(
    private val side: AttentionSide,
    private val getMyAttentions: GetMyAttentionsUseCase,
    private val getMyIncome: GetMyIncomeUseCase,
    private val today: () -> LocalDate = { LocalDate.now(AppointmentZone) },
) : ViewModel() {
    private val state = MutableStateFlow<MyAttentionsUiState>(MyAttentionsUiState.Loading)
    val uiState: StateFlow<MyAttentionsUiState> = state.asStateFlow()

    private val refresher = ListRefresher(viewModelScope)
    val listRefresh: StateFlow<ListRefresh> = refresher.state

    private var period: IncomePeriod = IncomePeriod.All

    // docs/decisions.md, 2026-11-28, HU-32, the next page asks for the same range.
    private var readRange: AttentionRange = AttentionRange.All

    private var firstPageJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        load()
    }

    fun load() {
        loadMoreJob?.cancel()
        firstPageJob?.cancel()
        state.value = MyAttentionsUiState.Loading
        firstPageJob =
            viewModelScope.launch {
                state.value =
                    when (val read = readFirst()) {
                        is FirstRead.Read -> read.state
                        is FirstRead.Failed -> MyAttentionsUiState.Failed(read.error)
                    }
            }
    }

    fun onSelectPeriod(selected: IncomePeriod) {
        if (side != AttentionSide.PROFESSIONAL || selected == period) return
        period = selected
        load()
    }

    // On every resume: a failed read leaves the list on screen as it was, the rule
    // the inbox follows (docs/decisions.md, 2026-10-30, HT-25).
    fun refresh() {
        viewModelScope.launch {
            if (readFirstPage()) refresher.clearFailure()
        }
    }

    fun onPullToRefresh() {
        refresher.pull(::readFirstPage)
    }

    private suspend fun readFirstPage(): Boolean {
        val read = readFirst()
        if (read !is FirstRead.Read) return false
        // docs/decisions.md, 2026-11-28, HU-32, a read overtaken by a new filter is dropped.
        if (read.period != period) return true
        loadMoreJob?.cancel()
        state.value = read.state
        return true
    }

    // docs/decisions.md, 2026-11-28, HU-32, the page and the sums are read together.
    private suspend fun readFirst(): FirstRead {
        val chosen = period
        val days = chosen.days(today())
        val range = days?.toAttentionRange(AppointmentZone) ?: AttentionRange.All

        if (side != AttentionSide.PROFESSIONAL) {
            return when (val page = getMyAttentions(side, offset = 0, range = range)) {
                is MyAttentionsPageResult.Loaded -> {
                    readRange = range
                    FirstRead.Read(chosen, page.toState(income = null))
                }

                is MyAttentionsPageResult.Failure -> {
                    FirstRead.Failed(page.error)
                }
            }
        }

        return coroutineScope {
            val pageCall = async { getMyAttentions(side, offset = 0, range = range) }
            val incomeCall = async { getMyIncome(range) }
            val page = pageCall.await()
            val income = incomeCall.await()
            when {
                page is MyAttentionsPageResult.Failure -> {
                    FirstRead.Failed(page.error)
                }

                income is IncomeResult.Failure -> {
                    FirstRead.Failed(income.error)
                }

                else -> {
                    readRange = range
                    FirstRead.Read(
                        chosen,
                        (page as MyAttentionsPageResult.Loaded).toState(
                            income = IncomeHeader(chosen, days, (income as IncomeResult.Loaded).income),
                        ),
                    )
                }
            }
        }
    }

    fun onLoadMore() {
        val content = state.value as? MyAttentionsUiState.Content ?: return
        if (content.endReached || content.loadingMore) return

        state.value = content.copy(loadingMore = true, notice = null)
        loadMoreJob =
            viewModelScope.launch {
                val page = getMyAttentions(side, offset = content.attentions.size, range = readRange)
                state.update { current ->
                    if (current !is MyAttentionsUiState.Content) return@update current
                    when (page) {
                        is MyAttentionsPageResult.Loaded -> {
                            current.copy(
                                // A new attention moves every offset by one, which
                                // brings a row back, and a repeated key throws a LazyColumn.
                                attentions =
                                    (current.attentions + page.attentions).distinctBy(
                                        AttentionSummary::requestId,
                                    ),
                                loadingMore = false,
                                endReached = page.endReached,
                            )
                        }

                        is MyAttentionsPageResult.Failure -> {
                            current.copy(loadingMore = false, notice = page.error)
                        }
                    }
                }
            }
    }

    private fun MyAttentionsPageResult.Loaded.toState(income: IncomeHeader?): MyAttentionsUiState =
        if (attentions.isEmpty() && (income == null || income.period == IncomePeriod.All)) {
            MyAttentionsUiState.Empty
        } else {
            MyAttentionsUiState.Content(attentions = attentions, endReached = endReached, income = income)
        }

    private sealed interface FirstRead {
        data class Read(
            val period: IncomePeriod,
            val state: MyAttentionsUiState,
        ) : FirstRead

        data class Failed(
            val error: ServiceError,
        ) : FirstRead
    }
}
