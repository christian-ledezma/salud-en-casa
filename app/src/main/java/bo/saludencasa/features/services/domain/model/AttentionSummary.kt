package bo.saludencasa.features.services.domain.model

import java.math.BigDecimal
import java.time.Instant

// INV-17: someone with both roles reads one side at a time.
enum class AttentionSide {
    PATIENT,
    PROFESSIONAL,
}

// A row of «Mis atenciones»: only what its card shows, so neither the counterpart's
// identifier nor their photo leaves the engine (docs/decisions.md, 2026-11-03, HT-26).
data class AttentionSummary(
    val requestId: String,
    val status: ServiceStatus,
    val finalAmountBob: BigDecimal,
    val serviceTypeName: String,
    val counterpartName: String,
    val createdAt: Instant,
    val scheduledAt: Instant?,
    val startedAt: Instant?,
    val myRating: Int? = null,
    val paymentStatus: PaymentStatus? = null,
) {
    val paymentMark: PaymentMark
        get() = paymentMarkOf(status, paymentStatus)

    // docs/decisions.md, 2026-11-28, HU-31, what the card says about the rating.
    val reviewMark: ReviewMark
        get() =
            when {
                myRating != null -> ReviewMark.Rated(myRating)
                status == ServiceStatus.COMPLETED -> ReviewMark.ToRate
                else -> ReviewMark.None
            }

    // docs/decisions.md, 2026-11-04, HT-27, the date of the card.
    val cardDate: AttentionCardDate
        get() =
            when {
                scheduledAt != null -> AttentionCardDate(AttentionDateKind.APPOINTMENT, scheduledAt)
                startedAt != null -> AttentionCardDate(AttentionDateKind.STARTED, startedAt)
                else -> AttentionCardDate(AttentionDateKind.AGREED, createdAt)
            }
}

sealed interface ReviewMark {
    data class Rated(
        val rating: Int,
    ) : ReviewMark

    data object ToRate : ReviewMark

    data object None : ReviewMark
}

// docs/decisions.md, 2026-11-28, HU-32, the payment mark. my_income sums by this rule, and the
// administrator's registry reads it too (2026-11-29, HU-33).
fun paymentMarkOf(
    status: ServiceStatus,
    paymentStatus: PaymentStatus?,
): PaymentMark =
    if (status != ServiceStatus.COMPLETED) {
        PaymentMark.NONE
    } else {
        when (paymentStatus) {
            PaymentStatus.PROFESSIONAL_CONFIRMED,
            PaymentStatus.BOTH_CONFIRMED,
            PaymentStatus.RESOLVED_PAID,
            -> PaymentMark.COLLECTED

            PaymentStatus.PENDING -> PaymentMark.TO_COLLECT

            PaymentStatus.PATIENT_CONFIRMED -> PaymentMark.TO_CONFIRM

            PaymentStatus.DISPUTED -> PaymentMark.IN_REVIEW

            PaymentStatus.RESOLVED_NOT_PAID -> PaymentMark.NOT_PAID

            PaymentStatus.CANCELLED, null -> PaymentMark.NONE
        }
    }

enum class PaymentMark {
    COLLECTED,
    TO_COLLECT,
    TO_CONFIRM,
    IN_REVIEW,
    NOT_PAID,
    NONE,
}

enum class AttentionDateKind {
    APPOINTMENT,
    STARTED,
    AGREED,
}

data class AttentionCardDate(
    val kind: AttentionDateKind,
    val at: Instant,
)

sealed interface ActiveAttentionResult {
    data class Found(
        val attention: AttentionSummary,
    ) : ActiveAttentionResult

    data object None : ActiveAttentionResult

    data class Failure(
        val error: ServiceError,
    ) : ActiveAttentionResult
}

sealed interface MyAttentionsResult {
    data class Loaded(
        val attentions: List<AttentionSummary>,
    ) : MyAttentionsResult

    data class Failure(
        val error: ServiceError,
    ) : MyAttentionsResult
}

sealed interface MyAttentionsPageResult {
    data class Loaded(
        val attentions: List<AttentionSummary>,
        val endReached: Boolean,
    ) : MyAttentionsPageResult

    data class Failure(
        val error: ServiceError,
    ) : MyAttentionsPageResult
}
