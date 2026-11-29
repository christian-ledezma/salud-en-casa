package bo.saludencasa.features.services.presentation

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import bo.saludencasa.R
import bo.saludencasa.core.util.formatAppointment
import bo.saludencasa.core.util.formatBob
import bo.saludencasa.core.util.formatDayMonth
import bo.saludencasa.features.services.attentionSummary
import bo.saludencasa.features.services.domain.model.AttentionSummary
import bo.saludencasa.features.services.domain.model.DayRange
import bo.saludencasa.features.services.domain.model.Income
import bo.saludencasa.features.services.domain.model.IncomePeriod
import bo.saludencasa.features.services.domain.model.PaymentStatus
import bo.saludencasa.features.services.domain.model.ServiceError
import bo.saludencasa.features.services.domain.model.ServiceStatus
import bo.saludencasa.ui.assertFitsTheScreen
import bo.saludencasa.ui.assertFitsTheScreenWithoutScrolling
import bo.saludencasa.ui.setContentAtDoubleFontScale
import bo.saludencasa.ui.string
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class MyAttentionsScreenLargeFontTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val appointment = Instant.parse("2026-11-05T14:30:00Z")

    private fun show(
        uiState: MyAttentionsUiState,
        actions: MyAttentionsActions = MyAttentionsActions(),
    ) {
        composeRule.setContentAtDoubleFontScale {
            MyAttentionsContent(uiState = uiState, actions = actions)
        }
    }

    // What the professional needs to recognise the attention, all of it reachable
    // at 200 %.
    @Test
    fun aCardShowsWhatWasAgreed() {
        show(
            MyAttentionsUiState.Content(
                attentions = listOf(attentionSummary(scheduledAt = appointment)),
                endReached = true,
            ),
        )

        val locale = Locale.getDefault()
        listOf(
            "Curación de heridas",
            string(R.string.attention_status_assigned),
            "María Quispe",
            formatBob(BigDecimal("150.00"), locale),
            string(R.string.service_card_amount_agreed),
            string(R.string.service_card_appointment, formatAppointment(appointment, locale)),
        ).forEach { text ->
            composeRule.assertFitsTheScreenWithoutScrolling(composeRule.onNodeWithText(text))
        }
    }

    @Test
    fun aCancelledAttentionSaysSo() {
        show(
            MyAttentionsUiState.Content(
                attentions = listOf(attentionSummary(status = ServiceStatus.CANCELLED)),
                endReached = true,
            ),
        )

        composeRule.assertFitsTheScreenWithoutScrolling(
            composeRule.onNodeWithText(string(R.string.attention_status_cancelled)),
        )
    }

    // docs/decisions.md, 2026-11-28, HU-31: both marks reachable at 200 % and 320 dp.
    @Test
    fun aRatedAttentionShowsMyStarsAndAnUnratedOneSaysItIsToRate() {
        show(
            MyAttentionsUiState.Content(
                attentions =
                    listOf(
                        attentionSummary(requestId = "r1", status = ServiceStatus.COMPLETED, myRating = 4),
                        attentionSummary(requestId = "r2", status = ServiceStatus.COMPLETED),
                    ),
                endReached = true,
            ),
        )

        composeRule.assertFitsTheScreenWithoutScrolling(
            composeRule.onNodeWithText(string(R.string.review_mine_title)),
        )
        composeRule.assertFitsTheScreenWithoutScrolling(
            composeRule.onNodeWithContentDescription(string(R.string.cd_review_rating_out_of_five, 4)),
        )
        composeRule.assertFitsTheScreenWithoutScrolling(
            composeRule.onNodeWithText(string(R.string.review_to_rate_mark)),
        )
    }

    @Test
    fun anAttentionThatCannotBeRatedYetSaysNothingAboutIt() {
        show(
            MyAttentionsUiState.Content(
                attentions = listOf(attentionSummary(status = ServiceStatus.IN_PROGRESS)),
                endReached = true,
            ),
        )

        composeRule.onNodeWithText(string(R.string.review_to_rate_mark)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.review_mine_title)).assertDoesNotExist()
    }

    // The card is the way back to the attention and its conversation: the hole
    // this list exists to close.
    @Test
    fun tappingACardOpensItsAttention() {
        var opened: String? = null
        show(
            MyAttentionsUiState.Content(listOf(attentionSummary(requestId = "r9")), endReached = true),
            MyAttentionsActions(onOpenAttention = { opened = it }),
        )

        composeRule.onNodeWithText("María Quispe").performClick()

        assertEquals("r9", opened)
    }

    @Test
    fun theNextPageStaysReachableBelowTheCards() {
        show(
            MyAttentionsUiState.Content(
                attentions = List(3) { attentionSummary(requestId = "r$it") },
                endReached = false,
            ),
        )

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(3)
        composeRule.assertFitsTheScreenWithoutScrolling(
            composeRule.onNodeWithText(string(R.string.my_attentions_load_more)),
        )
    }

    // The card and its list have to answer the gesture, and pulling from a card is
    // where the finger usually starts.
    @Test
    fun aListCanBePulledFromACard() {
        var pulled = 0
        show(
            MyAttentionsUiState.Content(listOf(attentionSummary()), endReached = true),
            MyAttentionsActions(onPullToRefresh = { pulled++ }),
        )

        composeRule.onNodeWithText("María Quispe").performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        assertEquals(1, pulled)
    }

    @Test
    fun anEmptyListCanBePulled() {
        var pulled = 0
        show(MyAttentionsUiState.Empty, MyAttentionsActions(onPullToRefresh = { pulled++ }))

        composeRule.onRoot().performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        assertEquals(1, pulled)
    }

    // A screen reader cannot always pull, so the same refresh is an action.
    @Test
    fun theRefreshIsAlsoAnAccessibilityAction() {
        var pulled = 0
        show(MyAttentionsUiState.Empty, MyAttentionsActions(onPullToRefresh = { pulled++ }))

        val label = string(R.string.cd_refresh_list)
        composeRule
            .onNode(
                SemanticsMatcher("has the refresh action") { node ->
                    node.config.getOrNull(SemanticsActions.CustomActions)?.any { it.label == label } == true
                },
            ).fetchSemanticsNode()
            .config[SemanticsActions.CustomActions]
            .single { it.label == label }
            .action()

        assertEquals(1, pulled)
    }

    @Test
    fun theEmptyStateExplainsItself() {
        show(MyAttentionsUiState.Empty)

        composeRule.assertFitsTheScreenWithoutScrolling(
            composeRule.onNodeWithText(string(R.string.my_attentions_empty_title)),
        )
    }

    @Test
    fun aFailureKeepsItsRetryOnScreen() {
        show(MyAttentionsUiState.Failed(ServiceError.NetworkUnavailable))

        composeRule.assertFitsTheScreenWithoutScrolling(composeRule.onNodeWithText(string(R.string.common_retry)))
    }

    private val header =
        IncomeHeader(
            period = IncomePeriod.All,
            days = null,
            income = Income(BigDecimal("175.00"), BigDecimal("55.00")),
        )

    private fun professional(
        attentions: List<AttentionSummary>,
        income: IncomeHeader = header,
    ) = MyAttentionsUiState.Content(attentions = attentions, endReached = true, income = income)

    // docs/decisions.md, 2026-11-28, HU-32: the four shortcuts wrap instead of being cut,
    // and both sums stay on screen at 200 % and 320 dp.
    @Test
    fun theFilterAndTheSumsFitAtDoubleFont() {
        show(professional(listOf(attentionSummary())))

        val locale = Locale.getDefault()
        listOf(
            string(R.string.my_attentions_period_all),
            string(R.string.my_attentions_period_this_month),
            string(R.string.my_attentions_period_previous_month),
            string(R.string.my_attentions_period_choose),
            string(R.string.my_attentions_income_all_title),
            formatBob(BigDecimal("175.00"), locale),
            formatBob(BigDecimal("55.00"), locale),
        ).forEach { text ->
            composeRule.assertFitsTheScreen(composeRule.onNodeWithText(text))
        }
    }

    // Each completed card says where its payment stands in place of «Acordado»; one not
    // done yet keeps «Acordado».
    @Test
    fun eachCompletedCardSaysWhereItsPaymentStands() {
        val marks =
            listOf(
                PaymentStatus.BOTH_CONFIRMED to R.string.attention_payment_mark_collected,
                PaymentStatus.PATIENT_CONFIRMED to R.string.attention_payment_mark_to_confirm,
                PaymentStatus.DISPUTED to R.string.attention_payment_mark_in_review,
                PaymentStatus.RESOLVED_NOT_PAID to R.string.attention_payment_mark_not_paid,
            )
        show(
            professional(
                marks.mapIndexed { index, (status, _) ->
                    attentionSummary(requestId = "r$index", status = ServiceStatus.COMPLETED, paymentStatus = status)
                } + attentionSummary(requestId = "assigned", paymentStatus = PaymentStatus.PENDING),
            ),
        )

        val list = composeRule.onNode(hasScrollToIndexAction())
        marks.forEachIndexed { index, (_, label) ->
            list.performScrollToIndex(index + 2)
            // «Cobrado» is also the summary's label; the card's comes after it.
            composeRule.assertFitsTheScreenWithoutScrolling(composeRule.onAllNodesWithText(string(label)).onLast())
        }
        list.performScrollToIndex(marks.size + 2)
        composeRule.assertFitsTheScreenWithoutScrolling(
            composeRule.onNodeWithText(string(R.string.service_card_amount_agreed)),
        )
    }

    // RF-13.2 is the professional's: the patient's card says «Acordado» whatever the
    // payment, as HU-31 left it.
    @Test
    fun thePatientsCardSaysNothingAboutThePayment() {
        show(
            MyAttentionsUiState.Content(
                attentions =
                    listOf(
                        attentionSummary(
                            status = ServiceStatus.COMPLETED,
                            paymentStatus = PaymentStatus.BOTH_CONFIRMED,
                        ),
                    ),
                endReached = true,
            ),
        )

        composeRule.onNodeWithText(string(R.string.attention_payment_mark_collected)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.my_attentions_period_all)).assertDoesNotExist()
        composeRule.assertFitsTheScreen(composeRule.onNodeWithText(string(R.string.service_card_amount_agreed)))
    }

    @Test
    fun aShortcutAsksForItsPeriod() {
        val chosen = mutableListOf<IncomePeriod>()
        show(
            professional(listOf(attentionSummary())),
            MyAttentionsActions(onSelectPeriod = { chosen += it }),
        )

        composeRule.onNodeWithText(string(R.string.my_attentions_period_this_month)).performClick()
        composeRule.onNodeWithText(string(R.string.my_attentions_period_previous_month)).performClick()

        assertEquals(listOf(IncomePeriod.ThisMonth, IncomePeriod.PreviousMonth), chosen)
    }

    // The calendar opens over the list and cannot apply half a range.
    @Test
    fun choosingDatesOpensTheCalendarThatNeedsBothDays() {
        show(professional(listOf(attentionSummary())))

        composeRule.onNodeWithText(string(R.string.my_attentions_period_choose)).performClick()

        val apply = composeRule.onNodeWithText(string(R.string.my_attentions_period_apply))
        composeRule.assertFitsTheScreenWithoutScrolling(apply)
        apply.assertIsNotEnabled()
        composeRule.assertFitsTheScreenWithoutScrolling(
            composeRule.onNodeWithContentDescription(string(R.string.cd_close_date_picker)),
        )
    }

    // A day of the calendar carries the whole date as its text, such as «Tuesday, November 10, 2026».
    private fun dayOfMonth(day: Int) =
        hasClickAction() and
            SemanticsMatcher("is day $day") { node ->
                node.config.getOrNull(SemanticsProperties.Text).orEmpty().any {
                    Regex(" $day,").containsMatchIn(it.text)
                }
            }

    // The first day alone is half a range: «Aplicar» waits for the second. The days are
    // pressed through their click action: an injected touch does not reach the dialog's
    // window under Robolectric.
    @Test
    fun applyWaitsForTheSecondDay() {
        val applied = mutableListOf<IncomePeriod>()
        show(professional(listOf(attentionSummary())), MyAttentionsActions(onSelectPeriod = { applied += it }))
        composeRule.onNodeWithText(string(R.string.my_attentions_period_choose)).performClick()

        composeRule.onAllNodes(dayOfMonth(10)).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText(string(R.string.my_attentions_period_apply)).assertIsNotEnabled()

        composeRule.onAllNodes(dayOfMonth(12)).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        composeRule
            .onNodeWithText(string(R.string.my_attentions_period_apply))
            .assertIsEnabled()
            .performSemanticsAction(SemanticsActions.OnClick)

        val range = (applied.single() as IncomePeriod.Custom).range
        assertEquals(2L, ChronoUnit.DAYS.between(range.first, range.last))
    }

    // A chosen range is named on its own chip, and tapping it opens the calendar again.
    @Test
    fun aChosenRangeIsNamedOnItsChip() {
        val range = DayRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 7))
        show(professional(listOf(attentionSummary()), header.copy(period = IncomePeriod.Custom(range), days = range)))

        val locale = Locale.getDefault()
        val chip =
            composeRule.onNodeWithText(
                string(
                    R.string.my_attentions_period_custom,
                    formatDayMonth(range.first, locale),
                    formatDayMonth(range.last, locale),
                ),
            )
        composeRule.assertFitsTheScreen(chip)
        chip.performClick()

        composeRule.onNodeWithText(string(R.string.my_attentions_period_apply)).assertIsEnabled()
    }

    @Test
    fun aRangeWithoutAttentionsOffersToSeeEverything() {
        val chosen = mutableListOf<IncomePeriod>()
        val range = DayRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 7))
        show(
            professional(emptyList(), header.copy(period = IncomePeriod.Custom(range), days = range)),
            MyAttentionsActions(onSelectPeriod = { chosen += it }),
        )

        composeRule.assertFitsTheScreen(composeRule.onNodeWithText(string(R.string.my_attentions_empty_in_range_title)))
        val showAll = composeRule.onNodeWithText(string(R.string.my_attentions_show_all))
        composeRule.assertFitsTheScreen(showAll)
        showAll.performClick()

        assertEquals(listOf<IncomePeriod>(IncomePeriod.All), chosen)
    }
}
