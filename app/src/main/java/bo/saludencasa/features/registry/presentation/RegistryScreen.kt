package bo.saludencasa.features.registry.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import bo.saludencasa.core.util.formatBob
import bo.saludencasa.features.registry.domain.model.AttentionRecord
import bo.saludencasa.features.registry.domain.model.RecordPayment
import bo.saludencasa.features.registry.domain.model.RegistryError
import bo.saludencasa.features.registry.domain.model.RegistryRecord
import bo.saludencasa.features.registry.domain.model.RegistryView
import bo.saludencasa.features.registry.domain.model.RequestRecord
import bo.saludencasa.features.registry.domain.model.attentionRegistryStatuses
import bo.saludencasa.features.registry.domain.model.requestRegistryStatuses
import bo.saludencasa.features.requests.domain.model.RequestModality
import bo.saludencasa.features.requests.domain.model.RequestStatus
import bo.saludencasa.features.requests.presentation.labelRes
import bo.saludencasa.features.requests.presentation.requestDateText
import bo.saludencasa.features.requests.presentation.tone
import bo.saludencasa.features.services.domain.model.DayRange
import bo.saludencasa.features.services.domain.model.IncomePeriod
import bo.saludencasa.features.services.domain.model.PaymentStatus
import bo.saludencasa.features.services.domain.model.ServiceStatus
import bo.saludencasa.features.services.presentation.labelRes
import bo.saludencasa.features.services.presentation.tone
import bo.saludencasa.ui.components.DayRangePickerDialog
import bo.saludencasa.ui.components.PrimaryButton
import bo.saludencasa.ui.components.ScreenHeader
import bo.saludencasa.ui.components.SegmentedControl
import bo.saludencasa.ui.components.ServiceCard
import bo.saludencasa.ui.components.ServiceCardAmount
import bo.saludencasa.ui.theme.SaludEnCasaTheme
import bo.saludencasa.ui.theme.Spacing
import org.koin.androidx.compose.koinViewModel
import java.math.BigDecimal
import java.time.Instant

internal data class RegistryActions(
    val onBack: () -> Unit = {},
    val onOpenRecord: (requestId: String, view: RegistryView) -> Unit = { _, _ -> },
    val onViewChange: (RegistryView) -> Unit = {},
    val onRequestStatusChange: (RequestStatus?) -> Unit = {},
    val onAttentionStatusChange: (ServiceStatus?) -> Unit = {},
    val onPeriodChange: (IncomePeriod) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
)

@Composable
fun RegistryScreen(
    onBack: () -> Unit,
    onOpenRecord: (requestId: String, view: RegistryView) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegistryViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    RegistryContent(
        uiState = uiState,
        actions =
            RegistryActions(
                onBack = onBack,
                onOpenRecord = onOpenRecord,
                onViewChange = viewModel::onViewChange,
                onRequestStatusChange = viewModel::onRequestStatusChange,
                onAttentionStatusChange = viewModel::onAttentionStatusChange,
                onPeriodChange = viewModel::onPeriodChange,
                onRetry = viewModel::load,
                onLoadMore = viewModel::onLoadMore,
            ),
        modifier = modifier,
    )
}

@Composable
internal fun RegistryContent(
    uiState: RegistryUiState,
    actions: RegistryActions,
    modifier: Modifier = Modifier,
) {
    val filters = uiState.filters
    val requestsLabel = stringResource(R.string.registry_view_requests)
    val attentionsLabel = stringResource(R.string.registry_view_attentions)

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Spacing.screenMargin, vertical = Spacing.sectionGap),
            verticalArrangement = Arrangement.spacedBy(Spacing.listItemGap),
        ) {
            item(key = "header") {
                ScreenHeader(
                    title = stringResource(R.string.registry_title),
                    onBack = actions.onBack,
                    subtitle = stringResource(R.string.registry_subtitle),
                )
            }
            item(key = "view") {
                SegmentedControl(
                    options = RegistryView.entries,
                    selected = filters.view,
                    onSelectedChange = actions.onViewChange,
                    optionLabel = { if (it == RegistryView.REQUESTS) requestsLabel else attentionsLabel },
                )
            }
            item(key = "status_filter") { StatusFilter(filters = filters, actions = actions) }
            item(key = "date_filter") {
                DateFilter(period = filters.period, days = filters.days, onChange = actions.onPeriodChange)
            }

            when (val list = uiState.list) {
                RegistryListState.Loading -> {
                    item(key = "loading") { CenteredProgress() }
                }

                RegistryListState.Empty -> {
                    item(key = "empty") {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.scale8)) {
                            Text(
                                text = stringResource(R.string.registry_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = stringResource(R.string.registry_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                is RegistryListState.Failed -> {
                    item(key = "failed") {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.scale12)) {
                            Text(
                                text = stringResource(list.error.messageRes()),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                            )
                            PrimaryButton(text = stringResource(R.string.common_retry), onClick = actions.onRetry)
                        }
                    }
                }

                is RegistryListState.Content -> {
                    items(list.records, key = RegistryRecord::requestId) { record ->
                        RecordCard(
                            record = record,
                            onClick = { actions.onOpenRecord(record.requestId, filters.view) },
                        )
                    }
                    item(key = "footer") { Footer(content = list, onLoadMore = actions.onLoadMore) }
                }
            }
        }
    }
}

@Composable
private fun StatusFilter(
    filters: RegistryFilters,
    actions: RegistryActions,
) {
    val all = stringResource(R.string.registry_status_all)
    when (filters.view) {
        RegistryView.REQUESTS -> {
            MenuButton(
                label =
                    stringResource(
                        R.string.registry_status_filter,
                        filters.requestStatus?.let { stringResource(it.labelRes()) } ?: all,
                    ),
                options = listOf(null) + requestRegistryStatuses,
                selected = filters.requestStatus,
                optionLabel = { status -> status?.let { stringResource(it.labelRes()) } ?: all },
                onSelect = actions.onRequestStatusChange,
            )
        }

        RegistryView.ATTENTIONS -> {
            MenuButton(
                label =
                    stringResource(
                        R.string.registry_status_filter,
                        filters.attentionStatus?.let { stringResource(it.labelRes()) } ?: all,
                    ),
                options = listOf(null) + attentionRegistryStatuses,
                selected = filters.attentionStatus,
                optionLabel = { status -> status?.let { stringResource(it.labelRes()) } ?: all },
                onSelect = actions.onAttentionStatusChange,
            )
        }
    }
}

// The shortcuts of HU-32 behind one button (docs/decisions.md, 2026-11-29, HU-33).
@Composable
private fun DateFilter(
    period: IncomePeriod,
    days: DayRange?,
    onChange: (IncomePeriod) -> Unit,
) {
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    val custom = period as? IncomePeriod.Custom
    val options =
        listOf(IncomePeriod.All, IncomePeriod.ThisMonth, IncomePeriod.PreviousMonth).map(DateOption::Shortcut) +
            DateOption.Choose

    MenuButton(
        label = stringResource(R.string.registry_date_filter, period.filterLabel()),
        options = options,
        selected = if (custom != null) DateOption.Choose else DateOption.Shortcut(period),
        optionLabel = { option ->
            when (option) {
                is DateOption.Shortcut -> option.period.filterLabel()
                DateOption.Choose -> custom?.filterLabel() ?: stringResource(R.string.date_filter_choose)
            }
        },
        onSelect = { option ->
            when (option) {
                is DateOption.Shortcut -> onChange(option.period)
                DateOption.Choose -> pickerOpen = true
            }
        },
    )

    if (pickerOpen) {
        DayRangePickerDialog(
            initialFirst = days?.first.takeIf { custom != null },
            initialLast = days?.last.takeIf { custom != null },
            onDismiss = { pickerOpen = false },
            onApply = { first, last ->
                pickerOpen = false
                onChange(IncomePeriod.Custom(DayRange(first, last)))
            },
        )
    }
}

private sealed interface DateOption {
    data class Shortcut(
        val period: IncomePeriod,
    ) : DateOption

    data object Choose : DateOption
}

@Composable
private fun <T> MenuButton(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }

    Box {
        OutlinedButton(
            onClick = { open = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.minTouchTarget),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.scale8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = label, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(text = optionLabel(option)) },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                    leadingIcon =
                        if (option == selected) {
                            { Icon(Icons.Filled.Check, contentDescription = null) }
                        } else {
                            null
                        },
                )
            }
        }
    }
}

@Composable
internal fun RecordCard(
    record: RegistryRecord,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val locale = LocalConfiguration.current.locales[0]
    val patient = stringResource(R.string.registry_patient, record.patientName)
    val professional = record.professionalName?.let { stringResource(R.string.registry_professional, it) }

    when (record) {
        is RequestRecord -> {
            ServiceCard(
                title = record.serviceTypeName,
                statusLabel = stringResource(record.status.labelRes()),
                statusTone = record.status.tone(),
                date = requestDateText(scheduledAt = record.scheduledAt, createdAt = record.createdAt),
                counterpart = patient,
                secondPerson = professional,
                amount =
                    record.suggestedBudgetBob?.let {
                        ServiceCardAmount(
                            label = stringResource(R.string.registry_budget),
                            value = formatBob(it, locale),
                            agreed = false,
                        )
                    }
                        ?: ServiceCardAmount(
                            label = stringResource(R.string.registry_no_budget),
                            value = "",
                            agreed = false,
                        ),
                onClick = onClick,
                modifier = modifier,
            )
        }

        is AttentionRecord -> {
            val mark = record.paymentMark
            ServiceCard(
                title = record.serviceTypeName,
                statusLabel = stringResource(record.status.labelRes()),
                statusTone = record.status.tone(),
                date = record.cardDateText(),
                counterpart = patient,
                secondPerson = professional,
                amount =
                    ServiceCardAmount(
                        label = stringResource(mark.registryLabelRes() ?: R.string.service_card_amount_agreed),
                        value = formatBob(record.finalAmountBob, locale),
                        agreed = true,
                        labelTone = mark.registryTone(),
                    ),
                onClick = onClick,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun Footer(
    content: RegistryListState.Content,
    onLoadMore: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.scale8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            content.loadingMore -> {
                CenteredProgress()
            }

            content.notice != null -> {
                Text(
                    text = stringResource(content.notice.messageRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                LoadMoreButton(onLoadMore)
            }

            !content.endReached -> {
                LoadMoreButton(onLoadMore)
            }
        }
    }
}

@Composable
private fun LoadMoreButton(onLoadMore: () -> Unit) {
    OutlinedButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
        Text(text = stringResource(R.string.registry_load_more))
    }
}

@Composable
internal fun CenteredProgress() {
    val description = stringResource(R.string.cd_loading)
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = description })
    }
}

internal val previewRequestRecord =
    RequestRecord(
        requestId = "q1",
        status = RequestStatus.EXPIRED,
        modality = RequestModality.IMMEDIATE,
        serviceTypeName = "Curación de heridas",
        patientName = "María Quispe",
        professionalName = null,
        city = "La Paz",
        suggestedBudgetBob = BigDecimal("80.00"),
        createdAt = Instant.parse("2026-11-28T13:10:00Z"),
        scheduledAt = null,
        offerCount = 2,
        lastOfferBob = BigDecimal("95.00"),
    )

internal val previewAttentionRecord =
    AttentionRecord(
        requestId = "a1",
        status = ServiceStatus.COMPLETED,
        modality = RequestModality.IMMEDIATE,
        serviceTypeName = "Aplicación de inyectables",
        patientName = "María Quispe",
        professionalName = "Ana Flores",
        city = "La Paz",
        finalAmountBob = BigDecimal("55.00"),
        requestedAt = Instant.parse("2026-11-25T04:30:00Z"),
        createdAt = Instant.parse("2026-11-25T04:40:00Z"),
        scheduledAt = null,
        startedAt = Instant.parse("2026-11-25T04:46:00Z"),
        finishedAt = Instant.parse("2026-11-25T05:30:00Z"),
        cancelledAt = null,
        cancelledByPatient = null,
        payment =
            RecordPayment(
                status = PaymentStatus.PENDING,
                method = null,
                patientConfirmedAt = null,
                professionalConfirmedAt = null,
                disputedAt = null,
                resolvedAt = null,
            ),
        offerCount = 1,
    )

private val previewRequests =
    RegistryUiState(
        list =
            RegistryListState.Content(
                records =
                    listOf(
                        previewRequestRecord,
                        previewRequestRecord.copy(
                            requestId = "q2",
                            status = RequestStatus.PUBLISHED,
                            modality = RequestModality.SCHEDULED,
                            serviceTypeName = "Aplicación de inyectables",
                            professionalName = "Ana Flores",
                            suggestedBudgetBob = null,
                            scheduledAt = Instant.parse("2026-12-02T14:00:00Z"),
                            offerCount = 0,
                            lastOfferBob = null,
                        ),
                    ),
                endReached = false,
            ),
    )

private val previewAttentions =
    RegistryUiState(
        filters =
            RegistryFilters(
                view = RegistryView.ATTENTIONS,
                attentionStatus = ServiceStatus.COMPLETED,
                period = IncomePeriod.ThisMonth,
            ),
        list =
            RegistryListState.Content(
                records =
                    listOf(
                        previewAttentionRecord,
                        previewAttentionRecord.copy(
                            requestId = "a2",
                            finalAmountBob = BigDecimal("45.00"),
                            payment = previewAttentionRecord.payment?.copy(status = PaymentStatus.RESOLVED_NOT_PAID),
                        ),
                    ),
                endReached = true,
            ),
    )

@Composable
private fun RegistryPreviewFrame(
    uiState: RegistryUiState,
    darkTheme: Boolean = false,
) {
    SaludEnCasaTheme(darkTheme = darkTheme) {
        RegistryContent(uiState = uiState, actions = RegistryActions())
    }
}

@Preview(name = "Registry requests", showBackground = true)
@Composable
private fun RegistryRequestsPreview() {
    RegistryPreviewFrame(previewRequests)
}

@Preview(name = "Registry attentions dark", showBackground = true)
@Composable
private fun RegistryAttentionsDarkPreview() {
    RegistryPreviewFrame(previewAttentions, darkTheme = true)
}

@Preview(name = "Registry large font", showBackground = true, fontScale = 2f, widthDp = 320)
@Composable
private fun RegistryLargeFontPreview() {
    RegistryPreviewFrame(previewRequests)
}

@Preview(name = "Registry empty", showBackground = true)
@Composable
private fun RegistryEmptyPreview() {
    RegistryPreviewFrame(RegistryUiState(list = RegistryListState.Empty))
}

@Preview(name = "Registry failed", showBackground = true)
@Composable
private fun RegistryFailedPreview() {
    RegistryPreviewFrame(RegistryUiState(list = RegistryListState.Failed(RegistryError.NetworkUnavailable)))
}
