package bo.saludencasa.features.registry.presentation

import bo.saludencasa.MainDispatcherRule
import bo.saludencasa.features.registry.FakeRegistryRepository
import bo.saludencasa.features.registry.attentionRecord
import bo.saludencasa.features.registry.domain.model.RegistryError
import bo.saludencasa.features.registry.domain.model.RegistryQuery
import bo.saludencasa.features.registry.domain.model.RegistryView
import bo.saludencasa.features.registry.domain.usecase.GetRegistryPageUseCase
import bo.saludencasa.features.registry.requestRecord
import bo.saludencasa.features.requests.domain.model.RequestStatus
import bo.saludencasa.features.services.domain.model.AttentionRange
import bo.saludencasa.features.services.domain.model.IncomePeriod
import bo.saludencasa.features.services.domain.model.ServiceStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class RegistryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeRegistryRepository()
    private var today = LocalDate.of(2026, 11, 29)
    private val november =
        AttentionRange(Instant.parse("2026-11-01T04:00:00Z"), Instant.parse("2026-12-01T04:00:00Z"))

    private fun TestScope.viewModel(): RegistryViewModel {
        val viewModel = RegistryViewModel(GetRegistryPageUseCase(repository)) { today }
        advanceUntilIdle()
        return viewModel
    }

    private fun RegistryViewModel.content() = uiState.value.list as RegistryListState.Content

    private fun requests(count: Int) = List(count) { requestRecord(requestId = "q$it") }

    @Test
    fun theRegistryOpensOnEveryRequestWithoutAttention() =
        runTest {
            repository.requests = requests(2)

            val viewModel = viewModel()

            assertEquals(listOf(RegistryQuery.Requests(null, AttentionRange.All) to 0), repository.queries)
            assertEquals(2, viewModel.content().records.size)
        }

    // docs/decisions.md, 2026-11-29, HU-33: each view filters by its own statuses, so a status
    // chosen for one never reaches the other.
    @Test
    fun eachViewKeepsItsOwnStatus() =
        runTest {
            repository.attentions = listOf(attentionRecord())
            val viewModel = viewModel()

            viewModel.onRequestStatusChange(RequestStatus.EXPIRED)
            advanceUntilIdle()
            viewModel.onViewChange(RegistryView.ATTENTIONS)
            advanceUntilIdle()
            viewModel.onAttentionStatusChange(ServiceStatus.COMPLETED)
            advanceUntilIdle()
            viewModel.onViewChange(RegistryView.REQUESTS)
            advanceUntilIdle()

            assertEquals(
                listOf(
                    RegistryQuery.Requests(null, AttentionRange.All),
                    RegistryQuery.Requests(RequestStatus.EXPIRED, AttentionRange.All),
                    RegistryQuery.Attentions(null, AttentionRange.All),
                    RegistryQuery.Attentions(ServiceStatus.COMPLETED, AttentionRange.All),
                    RegistryQuery.Requests(RequestStatus.EXPIRED, AttentionRange.All),
                ),
                repository.queries.map { it.first },
            )
        }

    // The dates are one filter for both views, in La Paz, as in HU-32.
    @Test
    fun theDatesApplyToBothViews() =
        runTest {
            val viewModel = viewModel()

            viewModel.onPeriodChange(IncomePeriod.ThisMonth)
            advanceUntilIdle()
            viewModel.onViewChange(RegistryView.ATTENTIONS)
            advanceUntilIdle()

            assertEquals(november, repository.queries[1].first.range)
            assertEquals(RegistryQuery.Attentions(null, november), repository.queries[2].first)
        }

    // The next page continues the list on screen: if the month turned in between, it still
    // asks for what the first page was read with.
    @Test
    fun theNextPageAsksForTheQueryOfTheListOnScreen() =
        runTest {
            repository.requests = requests(GetRegistryPageUseCase.PAGE_SIZE + 1)
            val viewModel = viewModel()
            viewModel.onPeriodChange(IncomePeriod.ThisMonth)
            advanceUntilIdle()

            today = LocalDate.of(2026, 12, 1)
            viewModel.onLoadMore()
            advanceUntilIdle()

            assertEquals(
                RegistryQuery.Requests(null, november) to GetRegistryPageUseCase.PAGE_SIZE,
                repository.queries.last(),
            )
            assertEquals(GetRegistryPageUseCase.PAGE_SIZE + 1, viewModel.content().records.size)
            assertTrue(viewModel.content().endReached)
        }

    @Test
    fun aChangedFilterStartsTheListAgain() =
        runTest {
            repository.requests = requests(GetRegistryPageUseCase.PAGE_SIZE + 1)
            val viewModel = viewModel()
            viewModel.onLoadMore()
            advanceUntilIdle()

            viewModel.onRequestStatusChange(RequestStatus.CANCELLED)
            advanceUntilIdle()

            assertEquals(0, repository.queries.last().second)
            assertEquals(GetRegistryPageUseCase.PAGE_SIZE, viewModel.content().records.size)
        }

    // A read on returning to the screen that was started before the filter changed must not
    // bring back the old filter.
    @Test
    fun aRefreshUnderWayDoesNotUndoANewFilter() =
        runTest {
            repository.requests = requests(1)
            repository.attentions = listOf(attentionRecord())
            val viewModel = viewModel()

            val hold = CompletableDeferred<Unit>()
            repository.holdNextRead = hold
            viewModel.refresh()
            advanceUntilIdle()
            viewModel.onViewChange(RegistryView.ATTENTIONS)
            advanceUntilIdle()
            hold.complete(Unit)
            advanceUntilIdle()

            assertEquals(
                "a1",
                viewModel
                    .content()
                    .records
                    .single()
                    .requestId,
            )
        }

    @Test
    fun aFailedFirstReadCanBeRetried() =
        runTest {
            repository.error = RegistryError.NetworkUnavailable
            val viewModel = viewModel()
            assertEquals(RegistryListState.Failed(RegistryError.NetworkUnavailable), viewModel.uiState.value.list)

            repository.error = null
            repository.requests = requests(1)
            viewModel.load()
            advanceUntilIdle()

            assertEquals(1, viewModel.content().records.size)
        }

    @Test
    fun aFilterWithNothingInItIsEmpty() =
        runTest {
            assertEquals(RegistryListState.Empty, viewModel().uiState.value.list)
        }
}
