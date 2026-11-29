package bo.saludencasa.features.services.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bo.saludencasa.R
import bo.saludencasa.core.util.ListRefresh
import bo.saludencasa.core.util.formatAppointment
import bo.saludencasa.core.util.formatBob
import bo.saludencasa.features.services.domain.model.AttentionDateKind
import bo.saludencasa.features.services.domain.model.AttentionSide
import bo.saludencasa.features.services.domain.model.AttentionSummary
import bo.saludencasa.features.services.domain.model.DayRange
import bo.saludencasa.features.services.domain.model.IncomePeriod
import bo.saludencasa.features.services.domain.model.PaymentMark
import bo.saludencasa.features.services.domain.model.PaymentStatus
import bo.saludencasa.features.services.domain.model.ReviewMark
import bo.saludencasa.features.services.domain.model.ServiceError
import bo.saludencasa.features.services.domain.model.ServiceStatus
import bo.saludencasa.ui.components.PrimaryButton
import bo.saludencasa.ui.components.RefreshFailedNotice
import bo.saludencasa.ui.components.RefreshableContent
import bo.saludencasa.ui.components.ServiceCard
import bo.saludencasa.ui.components.ServiceCardAmount
import bo.saludencasa.ui.theme.SaludEnCasaTheme
import bo.saludencasa.ui.theme.Spacing
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

internal data class MyAttentionsActions(
    val onOpenAttention: (String) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onPullToRefresh: () -> Unit = {},
    val onSelectPeriod: (IncomePeriod) -> Unit = {},
)

// docs/decisions.md, 2026-11-04, HT-27, the view model is keyed on the side.
@Composable
fun MyAttentionsScreen(
    side: AttentionSide,
    onOpenAttention: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MyAttentionsViewModel = koinViewModel(key = side.name) { parametersOf(side) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listRefresh by viewModel.listRefresh.collectAsStateWithLifecycle()

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    MyAttentionsContent(
        uiState = uiState,
        listRefresh = listRefresh,
        actions =
            MyAttentionsActions(
                onOpenAttention = onOpenAttention,
                onRetry = viewModel::load,
                onLoadMore = viewModel::onLoadMore,
                onPullToRefresh = viewModel::onPullToRefresh,
                onSelectPeriod = viewModel::onSelectPeriod,
            ),
        modifier = modifier,
    )
}

@Composable
internal fun MyAttentionsContent(
    uiState: MyAttentionsUiState,
    actions: MyAttentionsActions,
    modifier: Modifier = Modifier,
    listRefresh: ListRefresh = ListRefresh(),
) {
    if (uiState is MyAttentionsUiState.Loading) {
        val description = stringResource(R.string.cd_loading)
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = description })
        }
        return
    }

    RefreshableContent(
        refreshing = listRefresh.refreshing,
        onRefresh = actions.onPullToRefresh,
        modifier = modifier,
    ) {
        when (uiState) {
            MyAttentionsUiState.Loading -> {}

            MyAttentionsUiState.Empty -> {
                MessageColumn {
                    if (listRefresh.failed) RefreshFailedNotice()
                    Text(
                        text = stringResource(R.string.my_attentions_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.my_attentions_empty_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is MyAttentionsUiState.Failed -> {
                MessageColumn {
                    Text(
                        text = stringResource(uiState.error.listMessageRes()),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    PrimaryButton(text = stringResource(R.string.common_retry), onClick = actions.onRetry)
                }
            }

            is MyAttentionsUiState.Content -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.screenMargin),
                    verticalArrangement = Arrangement.spacedBy(Spacing.listItemGap),
                    contentPadding = PaddingValues(vertical = Spacing.scale16),
                ) {
                    if (listRefresh.failed) {
                        item(key = "refresh_failed") { RefreshFailedNotice() }
                    }
                    uiState.income?.let { header ->
                        item(key = "period_filter") {
                            PeriodFilter(header = header, onSelectPeriod = actions.onSelectPeriod)
                        }
                        item(key = "income_summary") { IncomeSummaryCard(header = header) }
                        if (uiState.attentions.isEmpty()) {
                            item(key = "empty_in_range") {
                                EmptyInRange(onShowAll = { actions.onSelectPeriod(IncomePeriod.All) })
                            }
                        }
                    }
                    items(uiState.attentions, key = AttentionSummary::requestId) { attention ->
                        AttentionCard(
                            attention = attention,
                            // Only the professional's list carries income (2026-11-28, HU-32).
                            showsPayment = uiState.income != null,
                            onClick = { actions.onOpenAttention(attention.requestId) },
                        )
                    }
                    item(key = "footer") {
                        Footer(content = uiState, onLoadMore = actions.onLoadMore)
                    }
                }
            }
        }
    }
}

@Composable
private fun AttentionCard(
    attention: AttentionSummary,
    showsPayment: Boolean,
    onClick: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val payment = attention.paymentMark.takeIf { showsPayment } ?: PaymentMark.NONE

    ServiceCard(
        title = attention.serviceTypeName,
        statusLabel = stringResource(attention.status.labelRes()),
        statusTone = attention.status.tone(),
        date = attention.cardDateText(),
        counterpart = attention.counterpartName,
        review = attention.reviewMark.takeIf { it != ReviewMark.None }?.let { mark -> { ReviewMarkLine(mark) } },
        amount =
            ServiceCardAmount(
                label = stringResource(payment.labelRes() ?: R.string.service_card_amount_agreed),
                value = formatBob(attention.finalAmountBob, locale),
                agreed = true,
                labelTone = payment.labelTone(),
            ),
        onClick = onClick,
    )
}

@Composable
internal fun AttentionSummary.cardDateText(): String {
    val date = cardDate
    val text = formatAppointment(date.at, LocalConfiguration.current.locales[0])
    return stringResource(
        when (date.kind) {
            AttentionDateKind.APPOINTMENT -> R.string.service_card_appointment
            AttentionDateKind.STARTED -> R.string.service_card_started
            AttentionDateKind.AGREED -> R.string.service_card_agreed
        },
        text,
    )
}

@Composable
private fun Footer(
    content: MyAttentionsUiState.Content,
    onLoadMore: () -> Unit,
) {
    val description = stringResource(R.string.cd_loading)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.scale8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            content.loadingMore -> {
                CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = description })
            }

            content.notice != null -> {
                Text(
                    text = stringResource(content.notice.listMessageRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                LoadMoreButton(onLoadMore = onLoadMore)
            }

            !content.endReached -> {
                LoadMoreButton(onLoadMore = onLoadMore)
            }
        }
    }
}

@Composable
private fun LoadMoreButton(onLoadMore: () -> Unit) {
    OutlinedButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
        Text(text = stringResource(R.string.my_attentions_load_more))
    }
}

@Composable
private fun MessageColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenMargin, vertical = Spacing.scale16),
        verticalArrangement = Arrangement.spacedBy(Spacing.scale16),
    ) {
        content()
    }
}

@StringRes
private fun ServiceError.listMessageRes(): Int =
    when (this) {
        ServiceError.NetworkUnavailable -> R.string.error_network_unavailable
        ServiceError.NotSignedIn, ServiceError.AttentionChanged, ServiceError.Unexpected -> R.string.error_unexpected
    }

private val previewAttentions =
    listOf(
        AttentionSummary(
            requestId = "r3",
            status = ServiceStatus.COMPLETED,
            finalAmountBob = BigDecimal("55.00"),
            serviceTypeName = "Aplicación de inyectables",
            counterpartName = "María Fernanda Quispe",
            createdAt = Instant.parse("2026-11-24T13:00:00Z"),
            scheduledAt = null,
            startedAt = Instant.parse("2026-11-24T14:30:00Z"),
            myRating = 4,
            paymentStatus = PaymentStatus.PENDING,
        ),
        AttentionSummary(
            requestId = "r4",
            status = ServiceStatus.COMPLETED,
            finalAmountBob = BigDecimal("45.00"),
            serviceTypeName = "Curación de heridas",
            counterpartName = "Jorge Mamani",
            createdAt = Instant.parse("2026-11-22T13:00:00Z"),
            scheduledAt = null,
            startedAt = Instant.parse("2026-11-22T16:00:00Z"),
            paymentStatus = PaymentStatus.BOTH_CONFIRMED,
        ),
        AttentionSummary(
            requestId = "r1",
            status = ServiceStatus.ASSIGNED,
            finalAmountBob = BigDecimal("150.00"),
            serviceTypeName = "Colocación y control de vía venosa",
            counterpartName = "María Fernanda Quispe",
            createdAt = Instant.parse("2026-11-03T13:00:00Z"),
            scheduledAt = Instant.parse("2026-11-05T14:30:00Z"),
            startedAt = null,
            paymentStatus = PaymentStatus.PENDING,
        ),
        AttentionSummary(
            requestId = "r2",
            status = ServiceStatus.CANCELLED,
            finalAmountBob = BigDecimal("45.00"),
            serviceTypeName = "Aplicación de inyectables",
            counterpartName = "Jorge Mamani",
            createdAt = Instant.parse("2026-11-01T13:00:00Z"),
            scheduledAt = null,
            startedAt = null,
        ),
    )

@Composable
private fun MyAttentionsPreviewFrame(uiState: MyAttentionsUiState) {
    SaludEnCasaTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            MyAttentionsContent(uiState = uiState, actions = MyAttentionsActions())
        }
    }
}

@Preview(name = "My attentions", showBackground = true)
@Composable
private fun MyAttentionsPreview() {
    MyAttentionsPreviewFrame(MyAttentionsUiState.Content(previewAttentions, endReached = false))
}

@Preview(
    name = "My attentions dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun MyAttentionsDarkPreview() {
    MyAttentionsPreviewFrame(MyAttentionsUiState.Content(previewAttentions, endReached = true))
}

@Preview(name = "My attentions large font", showBackground = true, fontScale = 2f, widthDp = 320)
@Composable
private fun MyAttentionsLargeFontPreview() {
    MyAttentionsPreviewFrame(MyAttentionsUiState.Content(previewAttentions, endReached = false))
}

private val previewProfessionalAttentions =
    previewAttentions +
        listOf(
            AttentionSummary(
                requestId = "r5",
                status = ServiceStatus.COMPLETED,
                finalAmountBob = BigDecimal("45.00"),
                serviceTypeName = "Aplicación de inyectables",
                counterpartName = "Jorge Mamani",
                createdAt = Instant.parse("2026-10-30T13:00:00Z"),
                scheduledAt = null,
                startedAt = Instant.parse("2026-10-30T14:00:00Z"),
                paymentStatus = PaymentStatus.RESOLVED_NOT_PAID,
            ),
            AttentionSummary(
                requestId = "r6",
                status = ServiceStatus.COMPLETED,
                finalAmountBob = BigDecimal("80.00"),
                serviceTypeName = "Curación de heridas",
                counterpartName = "María Fernanda Quispe",
                createdAt = Instant.parse("2026-10-28T13:00:00Z"),
                scheduledAt = null,
                startedAt = Instant.parse("2026-10-28T14:00:00Z"),
                paymentStatus = PaymentStatus.DISPUTED,
            ),
        )

private val previewProfessionalContent =
    MyAttentionsUiState.Content(previewProfessionalAttentions, endReached = false, income = previewIncome)

@Preview(name = "My attentions professional", showBackground = true)
@Composable
private fun MyAttentionsProfessionalPreview() {
    MyAttentionsPreviewFrame(previewProfessionalContent)
}

@Preview(
    name = "My attentions professional dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun MyAttentionsProfessionalDarkPreview() {
    MyAttentionsPreviewFrame(
        previewProfessionalContent.copy(
            income =
                previewIncome.copy(
                    period = IncomePeriod.ThisMonth,
                    days = DayRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)),
                ),
        ),
    )
}

@Preview(name = "My attentions professional large font", showBackground = true, fontScale = 2f, widthDp = 320)
@Composable
private fun MyAttentionsProfessionalLargeFontPreview() {
    MyAttentionsPreviewFrame(previewProfessionalContent)
}

@Preview(name = "My attentions professional empty range", showBackground = true)
@Composable
private fun MyAttentionsProfessionalEmptyRangePreview() {
    val range = DayRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 7))
    MyAttentionsPreviewFrame(
        MyAttentionsUiState.Content(
            attentions = emptyList(),
            endReached = true,
            income =
                previewIncome.copy(
                    period = IncomePeriod.Custom(range),
                    days = range,
                    income = previewIncome.income.copy(collectedBob = BigDecimal.ZERO, toCollectBob = BigDecimal.ZERO),
                ),
        ),
    )
}

@Preview(name = "My attentions empty", showBackground = true)
@Composable
private fun MyAttentionsEmptyPreview() {
    MyAttentionsPreviewFrame(MyAttentionsUiState.Empty)
}

@Preview(name = "My attentions failed", showBackground = true)
@Composable
private fun MyAttentionsFailedPreview() {
    MyAttentionsPreviewFrame(MyAttentionsUiState.Failed(ServiceError.NetworkUnavailable))
}
