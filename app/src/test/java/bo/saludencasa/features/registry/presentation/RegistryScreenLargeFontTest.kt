package bo.saludencasa.features.registry.presentation

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import bo.saludencasa.R
import bo.saludencasa.core.util.formatBob
import bo.saludencasa.features.registry.attentionRecord
import bo.saludencasa.features.registry.domain.model.RegistryRecord
import bo.saludencasa.features.registry.domain.model.RegistryView
import bo.saludencasa.features.registry.requestRecord
import bo.saludencasa.features.requests.domain.model.RequestStatus
import bo.saludencasa.features.services.domain.model.IncomePeriod
import bo.saludencasa.features.services.domain.model.PaymentStatus
import bo.saludencasa.features.services.domain.model.ServiceStatus
import bo.saludencasa.ui.assertFitsTheScreen
import bo.saludencasa.ui.assertFitsTheScreenWithoutScrolling
import bo.saludencasa.ui.plural
import bo.saludencasa.ui.setContentAtDoubleFontScale
import bo.saludencasa.ui.string
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.Instant
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class RegistryScreenLargeFontTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(
        uiState: RegistryUiState,
        actions: RegistryActions = RegistryActions(),
    ) {
        composeRule.setContentAtDoubleFontScale { RegistryContent(uiState = uiState, actions = actions) }
    }

    private fun content(
        vararg records: RegistryRecord,
        filters: RegistryFilters = RegistryFilters(),
    ) = RegistryUiState(filters = filters, list = RegistryListState.Content(records.toList(), endReached = true))

    // docs/decisions.md, 2026-11-29, HU-33: the two filters say what is applied and stay on
    // screen at 200 % and 320 dp.
    @Test
    fun bothFiltersSayWhatIsApplied() {
        show(content(requestRecord(), filters = RegistryFilters(requestStatus = RequestStatus.EXPIRED)))

        composeRule.assertFitsTheScreen(
            composeRule.onNodeWithText(
                string(R.string.registry_status_filter, string(R.string.request_status_expired)),
            ),
        )
        composeRule.assertFitsTheScreen(
            composeRule.onNodeWithText(string(R.string.registry_date_filter, string(R.string.date_filter_all))),
        )
    }

    // RF-13.3: state, participants and amounts.
    @Test
    fun aRequestShowsItsPatientItsProfessionalAndItsBudget() {
        show(content(requestRecord(professionalName = "Ana Flores", status = RequestStatus.PUBLISHED)))

        listOf(
            string(R.string.registry_patient, "María Quispe"),
            string(R.string.registry_professional, "Ana Flores"),
            string(R.string.request_status_published),
            string(R.string.registry_budget),
            formatBob(BigDecimal("80.00"), Locale.getDefault()),
        ).forEach { composeRule.assertFitsTheScreen(composeRule.onNodeWithText(it)) }
    }

    @Test
    fun aRequestWithoutBudgetSaysSo() {
        show(content(requestRecord(budget = null)))

        composeRule.assertFitsTheScreen(composeRule.onNodeWithText(string(R.string.registry_no_budget)))
        composeRule.onNodeWithText(string(R.string.registry_professional, "Ana Flores")).assertDoesNotExist()
    }

    // The payment seen from outside: «Pagado», not the professional's «Cobrado».
    @Test
    fun anAttentionSaysWhereItsPaymentStandsFromOutside() {
        show(
            content(
                attentionRecord(paymentStatus = PaymentStatus.BOTH_CONFIRMED),
                filters = RegistryFilters(view = RegistryView.ATTENTIONS),
            ),
        )

        composeRule.assertFitsTheScreen(composeRule.onNodeWithText(string(R.string.registry_payment_paid)))
        composeRule.assertFitsTheScreen(
            composeRule.onNodeWithText(string(R.string.registry_professional, "Ana Flores")),
        )
        composeRule.onNodeWithText(string(R.string.attention_payment_mark_collected)).assertDoesNotExist()
    }

    @Test
    fun theStatusMenuOffersOnlyTheStatusesOfItsView() {
        val chosen = mutableListOf<ServiceStatus?>()
        show(
            content(attentionRecord(), filters = RegistryFilters(view = RegistryView.ATTENTIONS)),
            RegistryActions(onAttentionStatusChange = { chosen += it }),
        )

        composeRule
            .onNodeWithText(string(R.string.registry_status_filter, string(R.string.registry_status_all)))
            .performClick()
        composeRule.onNodeWithText(string(R.string.request_status_expired)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.attention_status_in_progress)).performClick()

        assertEquals(listOf<ServiceStatus?>(ServiceStatus.IN_PROGRESS), chosen)
    }

    @Test
    fun theDateMenuHasTheShortcutsAndOpensTheCalendar() {
        val chosen = mutableListOf<IncomePeriod>()
        show(content(requestRecord()), RegistryActions(onPeriodChange = { chosen += it }))

        val button = composeRule.onNodeWithText(string(R.string.registry_date_filter, string(R.string.date_filter_all)))
        button.performClick()
        composeRule.onNodeWithText(string(R.string.date_filter_this_month)).performClick()
        assertEquals(listOf<IncomePeriod>(IncomePeriod.ThisMonth), chosen)

        button.performClick()
        composeRule.onNodeWithText(string(R.string.date_filter_choose)).performClick()
        composeRule.assertFitsTheScreenWithoutScrolling(composeRule.onNodeWithText(string(R.string.date_filter_apply)))
    }

    @Test
    fun tappingACardOpensItsRecordInItsView() {
        var opened: Pair<String, RegistryView>? = null
        show(
            content(attentionRecord(requestId = "a9"), filters = RegistryFilters(view = RegistryView.ATTENTIONS)),
            RegistryActions(onOpenRecord = { id, view -> opened = id to view }),
        )

        composeRule.onNodeWithText(string(R.string.registry_patient, "María Quispe")).performClick()

        assertEquals("a9" to RegistryView.ATTENTIONS, opened)
    }

    @Test
    fun anEmptyFilterExplainsItself() {
        show(RegistryUiState(list = RegistryListState.Empty))

        composeRule.assertFitsTheScreen(composeRule.onNodeWithText(string(R.string.registry_empty_title)))
    }

    // INV-12, RN-11: the detail of a cancelled attention says who cancelled and when, and says
    // that the conversation and the reason belong to the parties.
    @Test
    fun theDetailSaysWhoCancelledButNotWhy() {
        val record =
            attentionRecord(
                status = ServiceStatus.CANCELLED,
                paymentStatus = PaymentStatus.CANCELLED,
                startedAt = null,
                finishedAt = null,
                cancelledAt = Instant.parse("2026-11-23T13:40:00Z"),
                cancelledByPatient = true,
            )
        composeRule.setContentAtDoubleFontScale {
            RegistryDetailContent(RegistryDetailUiState.Content(record), RegistryView.ATTENTIONS, onBack = {})
        }

        listOf(
            string(R.string.registry_event_cancelled_by_patient),
            plural(R.plurals.registry_event_agreed, 2, 2),
            string(R.string.registry_payment_cancelled),
            string(R.string.registry_private_note),
        ).forEach { composeRule.assertFitsTheScreen(composeRule.onNodeWithText(it)) }
    }

    @Test
    fun theDetailOfARequestTellsItsOffers() {
        composeRule.setContentAtDoubleFontScale {
            RegistryDetailContent(
                RegistryDetailUiState.Content(requestRecord(offerCount = 2, lastOfferBob = BigDecimal("95.00"))),
                RegistryView.REQUESTS,
                onBack = {},
            )
        }

        listOf(
            plural(R.plurals.registry_offers_count, 2, 2),
            string(R.string.registry_last_offer),
            formatBob(BigDecimal("95.00"), Locale.getDefault()),
            string(R.string.registry_private_note),
        ).forEach { composeRule.assertFitsTheScreen(composeRule.onNodeWithText(it)) }
    }
}
