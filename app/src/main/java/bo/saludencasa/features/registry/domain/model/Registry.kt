package bo.saludencasa.features.registry.domain.model

import bo.saludencasa.features.requests.domain.model.RequestModality
import bo.saludencasa.features.requests.domain.model.RequestStatus
import bo.saludencasa.features.services.domain.model.AttentionCardDate
import bo.saludencasa.features.services.domain.model.AttentionDateKind
import bo.saludencasa.features.services.domain.model.AttentionRange
import bo.saludencasa.features.services.domain.model.PaymentMark
import bo.saludencasa.features.services.domain.model.PaymentMethod
import bo.saludencasa.features.services.domain.model.PaymentStatus
import bo.saludencasa.features.services.domain.model.ServiceStatus
import bo.saludencasa.features.services.domain.model.paymentMarkOf
import java.math.BigDecimal
import java.time.Instant

// docs/decisions.md, 2026-11-29, HU-33: a request that reached an attention is listed only as
// an attention, so each view filters by its own statuses.
enum class RegistryView {
    REQUESTS,
    ATTENTIONS,
}

// The statuses a request without attention can be in; the other three belong to a request
// that reached an attention.
val requestRegistryStatuses: List<RequestStatus> =
    listOf(RequestStatus.PUBLISHED, RequestStatus.NEGOTIATING, RequestStatus.CANCELLED, RequestStatus.EXPIRED)

val attentionRegistryStatuses: List<ServiceStatus> = ServiceStatus.entries

// What one page asks the engine for. A null status is every status.
sealed interface RegistryQuery {
    val range: AttentionRange

    data class Requests(
        val status: RequestStatus?,
        override val range: AttentionRange,
    ) : RegistryQuery

    data class Attentions(
        val status: ServiceStatus?,
        override val range: AttentionRange,
    ) : RegistryQuery
}

// Neither the conversation, nor the cancellation reason, nor anyone's contact reaches the
// administrator (INV-12, RN-11; 2026-11-29, HU-33).
sealed interface RegistryRecord {
    val requestId: String
    val modality: RequestModality
    val serviceTypeName: String
    val patientName: String
    val professionalName: String?
    val city: String
}

data class RequestRecord(
    override val requestId: String,
    val status: RequestStatus,
    override val modality: RequestModality,
    override val serviceTypeName: String,
    override val patientName: String,
    // Only a scheduled request names the professional it was aimed at.
    override val professionalName: String?,
    override val city: String,
    val suggestedBudgetBob: BigDecimal?,
    val createdAt: Instant,
    val scheduledAt: Instant?,
    val offerCount: Int,
    val lastOfferBob: BigDecimal?,
) : RegistryRecord

data class AttentionRecord(
    override val requestId: String,
    val status: ServiceStatus,
    override val modality: RequestModality,
    override val serviceTypeName: String,
    override val patientName: String,
    override val professionalName: String,
    override val city: String,
    val finalAmountBob: BigDecimal,
    val requestedAt: Instant,
    val createdAt: Instant,
    val scheduledAt: Instant?,
    val startedAt: Instant?,
    val finishedAt: Instant?,
    val cancelledAt: Instant?,
    val cancelledByPatient: Boolean?,
    val payment: RecordPayment?,
    val offerCount: Int,
) : RegistryRecord {
    val paymentMark: PaymentMark
        get() = paymentMarkOf(status, payment?.status)

    // docs/decisions.md, 2026-11-04, HT-27, the date of the card.
    val cardDate: AttentionCardDate
        get() =
            when {
                scheduledAt != null -> AttentionCardDate(AttentionDateKind.APPOINTMENT, scheduledAt)
                startedAt != null -> AttentionCardDate(AttentionDateKind.STARTED, startedAt)
                else -> AttentionCardDate(AttentionDateKind.AGREED, createdAt)
            }

    // What happened, in the order it happened. Who cancelled, never why.
    val timeline: List<TimelineEvent>
        get() =
            buildList {
                add(TimelineEvent.Requested(requestedAt))
                add(TimelineEvent.Agreed(createdAt, offerCount))
                scheduledAt?.let { add(TimelineEvent.Appointment(it)) }
                startedAt?.let { add(TimelineEvent.Started(it)) }
                finishedAt?.let { add(TimelineEvent.Completed(it)) }
                cancelledAt?.let { add(TimelineEvent.Cancelled(it, byPatient = cancelledByPatient)) }
            }
}

data class RecordPayment(
    val status: PaymentStatus,
    val method: PaymentMethod?,
    val patientConfirmedAt: Instant?,
    val professionalConfirmedAt: Instant?,
    val disputedAt: Instant?,
    val resolvedAt: Instant?,
)

sealed interface TimelineEvent {
    val at: Instant

    data class Requested(
        override val at: Instant,
    ) : TimelineEvent

    data class Agreed(
        override val at: Instant,
        val offerCount: Int,
    ) : TimelineEvent

    data class Appointment(
        override val at: Instant,
    ) : TimelineEvent

    data class Started(
        override val at: Instant,
    ) : TimelineEvent

    data class Completed(
        override val at: Instant,
    ) : TimelineEvent

    // A null author is a profile that no longer exists.
    data class Cancelled(
        override val at: Instant,
        val byPatient: Boolean?,
    ) : TimelineEvent
}

sealed interface RegistryError {
    data object NetworkUnavailable : RegistryError

    data object NotSignedIn : RegistryError

    data object Unexpected : RegistryError
}

sealed interface RegistryPageResult {
    data class Loaded(
        val records: List<RegistryRecord>,
        val endReached: Boolean,
    ) : RegistryPageResult

    data class Failure(
        val error: RegistryError,
    ) : RegistryPageResult
}

sealed interface RegistryRecordResult {
    data class Loaded(
        val record: RegistryRecord,
    ) : RegistryRecordResult

    data object NotFound : RegistryRecordResult

    data class Failure(
        val error: RegistryError,
    ) : RegistryRecordResult
}

sealed interface RegistryRecordsResult {
    data class Loaded(
        val records: List<RegistryRecord>,
    ) : RegistryRecordsResult

    data class Failure(
        val error: RegistryError,
    ) : RegistryRecordsResult
}
