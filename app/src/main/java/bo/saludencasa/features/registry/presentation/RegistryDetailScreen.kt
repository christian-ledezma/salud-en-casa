package bo.saludencasa.features.registry.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bo.saludencasa.R
import bo.saludencasa.core.util.formatAppointment
import bo.saludencasa.core.util.formatBob
import bo.saludencasa.features.registry.domain.model.AttentionRecord
import bo.saludencasa.features.registry.domain.model.RegistryError
import bo.saludencasa.features.registry.domain.model.RegistryRecord
import bo.saludencasa.features.registry.domain.model.RegistryView
import bo.saludencasa.features.registry.domain.model.RequestRecord
import bo.saludencasa.features.registry.domain.model.TimelineEvent
import bo.saludencasa.features.requests.domain.model.RequestModality
import bo.saludencasa.features.requests.presentation.labelRes
import bo.saludencasa.features.services.domain.model.PaymentMethod
import bo.saludencasa.features.services.domain.model.PaymentStatus
import bo.saludencasa.features.services.domain.model.ServiceStatus
import bo.saludencasa.ui.components.PrimaryButton
import bo.saludencasa.ui.components.ScreenHeader
import bo.saludencasa.ui.theme.SaludEnCasaTheme
import bo.saludencasa.ui.theme.Spacing
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.math.BigDecimal
import java.time.Instant

@Composable
fun RegistryDetailScreen(
    requestId: String,
    view: RegistryView,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegistryDetailViewModel = koinViewModel(key = "$view:$requestId") { parametersOf(requestId, view) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RegistryDetailContent(
        uiState = uiState,
        view = view,
        onBack = onBack,
        onRetry = viewModel::load,
        modifier = modifier,
    )
}

// Read only. Nothing from the conversation, not even how many messages it holds, nor the
// cancellation reason (INV-12, RN-11; docs/decisions.md, 2026-11-29, HU-33).
@Composable
internal fun RegistryDetailContent(
    uiState: RegistryDetailUiState,
    view: RegistryView,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.screenMargin, vertical = Spacing.sectionGap),
            verticalArrangement = Arrangement.spacedBy(Spacing.scale16),
        ) {
            ScreenHeader(
                title =
                    stringResource(
                        if (view == RegistryView.REQUESTS) {
                            R.string.registry_detail_request_title
                        } else {
                            R.string.registry_detail_attention_title
                        },
                    ),
                onBack = onBack,
            )
            when (uiState) {
                RegistryDetailUiState.Loading -> {
                    CenteredProgress()
                }

                RegistryDetailUiState.NotFound -> {
                    Text(
                        text = stringResource(R.string.registry_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                is RegistryDetailUiState.Failed -> {
                    Text(
                        text = stringResource(uiState.error.messageRes()),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    PrimaryButton(text = stringResource(R.string.common_retry), onClick = onRetry)
                }

                is RegistryDetailUiState.Content -> {
                    RecordDetail(uiState.record)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.RecordDetail(record: RegistryRecord) {
    RecordCard(record = record)
    Text(
        text =
            stringResource(
                if (record.modality == RequestModality.SCHEDULED) {
                    R.string.registry_modality_scheduled
                } else {
                    R.string.registry_modality_immediate
                },
                record.city,
            ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    when (record) {
        is RequestRecord -> RequestDetail(record)
        is AttentionRecord -> AttentionDetail(record)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.scale8)) {
        Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Spacing.scale20),
        )
        Text(
            text = stringResource(R.string.registry_private_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RequestDetail(record: RequestRecord) {
    val locale = LocalConfiguration.current.locales[0]
    Section(R.string.registry_timeline_title) {
        Entry(stringResource(R.string.registry_event_published), formatAppointment(record.createdAt, locale))
        record.scheduledAt?.let {
            Entry(
                stringResource(R.string.registry_event_appointment),
                formatAppointment(it, locale),
            )
        }
        Entry(stringResource(R.string.registry_current_status), stringResource(record.status.labelRes()))
    }
    Section(R.string.registry_offers_title) {
        if (record.offerCount == 0) {
            Entry(stringResource(R.string.registry_offers_none), null)
        } else {
            Entry(pluralStringResource(R.plurals.registry_offers_count, record.offerCount, record.offerCount), null)
            record.lastOfferBob?.let { Entry(stringResource(R.string.registry_last_offer), formatBob(it, locale)) }
        }
    }
}

@Composable
private fun AttentionDetail(record: AttentionRecord) {
    val locale = LocalConfiguration.current.locales[0]
    Section(R.string.registry_timeline_title) {
        record.timeline.forEach { event ->
            Entry(event.label(), formatAppointment(event.at, locale))
        }
    }
    record.payment?.let { payment ->
        Section(R.string.registry_payment_title) {
            Entry(stringResource(payment.status.registryLabelRes()), null)
            payment.method?.let {
                Entry(stringResource(R.string.registry_payment_method, stringResource(it.labelRes())), null)
            }
            payment.patientConfirmedAt?.let {
                Entry(stringResource(R.string.registry_payment_patient_confirmed), formatAppointment(it, locale))
            }
            payment.professionalConfirmedAt?.let {
                Entry(stringResource(R.string.registry_payment_professional_confirmed), formatAppointment(it, locale))
            }
            payment.disputedAt?.let {
                Entry(stringResource(R.string.registry_payment_dispute_opened), formatAppointment(it, locale))
            }
            payment.resolvedAt?.let {
                Entry(stringResource(R.string.registry_payment_dispute_resolved), formatAppointment(it, locale))
            }
        }
    }
}

@Composable
private fun TimelineEvent.label(): String =
    when (this) {
        is TimelineEvent.Requested -> {
            stringResource(R.string.registry_event_requested)
        }

        is TimelineEvent.Agreed -> {
            pluralStringResource(R.plurals.registry_event_agreed, offerCount, offerCount)
        }

        is TimelineEvent.Appointment -> {
            stringResource(R.string.registry_event_appointment)
        }

        is TimelineEvent.Started -> {
            stringResource(R.string.registry_event_started)
        }

        is TimelineEvent.Completed -> {
            stringResource(R.string.registry_event_completed)
        }

        is TimelineEvent.Cancelled -> {
            stringResource(
                when (byPatient) {
                    true -> R.string.registry_event_cancelled_by_patient
                    false -> R.string.registry_event_cancelled_by_professional
                    null -> R.string.registry_event_cancelled
                },
            )
        }
    }

@StringRes
private fun PaymentMethod.labelRes(): Int =
    when (this) {
        PaymentMethod.CASH -> R.string.payment_method_cash
        PaymentMethod.DIRECT_QR -> R.string.payment_method_direct_qr
        PaymentMethod.GATEWAY -> error("unreachable: a person never chooses GATEWAY (FA-02)")
    }

@Composable
private fun Section(
    @StringRes title: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.scale8)) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.padding(Spacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(Spacing.scale12),
                content = content,
            )
        }
    }
}

@Composable
private fun Entry(
    label: String,
    value: String?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.scale4)) {
        Text(
            text = label,
            style = if (value == null) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.labelMedium,
            color =
                if (value ==
                    null
                ) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
        )
        value?.let {
            Text(text = it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

private val previewCancelled =
    previewAttentionRecord.copy(
        requestId = "a3",
        status = ServiceStatus.CANCELLED,
        serviceTypeName = "Curación de heridas",
        finalAmountBob = BigDecimal("110.00"),
        requestedAt = Instant.parse("2026-11-23T13:05:00Z"),
        createdAt = Instant.parse("2026-11-23T13:21:00Z"),
        startedAt = null,
        finishedAt = null,
        cancelledAt = Instant.parse("2026-11-23T13:40:00Z"),
        cancelledByPatient = true,
        payment = previewAttentionRecord.payment?.copy(status = PaymentStatus.CANCELLED),
        offerCount = 3,
    )

@Composable
private fun DetailPreviewFrame(
    uiState: RegistryDetailUiState,
    view: RegistryView,
    darkTheme: Boolean = false,
) {
    SaludEnCasaTheme(darkTheme = darkTheme) {
        RegistryDetailContent(uiState = uiState, view = view, onBack = {})
    }
}

@Preview(name = "Registry detail attention", showBackground = true, heightDp = 1100)
@Composable
private fun RegistryDetailAttentionPreview() {
    DetailPreviewFrame(RegistryDetailUiState.Content(previewCancelled), RegistryView.ATTENTIONS)
}

@Preview(name = "Registry detail attention dark", showBackground = true, heightDp = 1100)
@Composable
private fun RegistryDetailAttentionDarkPreview() {
    DetailPreviewFrame(RegistryDetailUiState.Content(previewAttentionRecord), RegistryView.ATTENTIONS, darkTheme = true)
}

@Preview(
    name = "Registry detail request large font",
    showBackground = true,
    fontScale = 2f,
    widthDp = 320,
    heightDp = 1600,
)
@Composable
private fun RegistryDetailRequestLargeFontPreview() {
    DetailPreviewFrame(RegistryDetailUiState.Content(previewRequestRecord), RegistryView.REQUESTS)
}

@Preview(name = "Registry detail failed", showBackground = true)
@Composable
private fun RegistryDetailFailedPreview() {
    DetailPreviewFrame(RegistryDetailUiState.Failed(RegistryError.NetworkUnavailable), RegistryView.ATTENTIONS)
}
