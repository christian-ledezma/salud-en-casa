package bo.saludencasa.features.registry.presentation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import bo.saludencasa.R
import bo.saludencasa.core.util.formatAppointment
import bo.saludencasa.core.util.formatDayMonth
import bo.saludencasa.features.registry.domain.model.AttentionRecord
import bo.saludencasa.features.registry.domain.model.RegistryError
import bo.saludencasa.features.services.domain.model.AttentionDateKind
import bo.saludencasa.features.services.domain.model.IncomePeriod
import bo.saludencasa.features.services.domain.model.PaymentMark
import bo.saludencasa.features.services.domain.model.PaymentStatus
import bo.saludencasa.ui.components.AmountLabelTone

// docs/decisions.md, 2026-11-29, HU-33: the payment seen from outside the attention, not from
// the professional's side as in HU-32.
@StringRes
internal fun PaymentMark.registryLabelRes(): Int? =
    when (this) {
        PaymentMark.COLLECTED -> R.string.registry_payment_paid
        PaymentMark.TO_COLLECT -> R.string.registry_payment_pending
        PaymentMark.TO_CONFIRM -> R.string.registry_payment_to_confirm
        PaymentMark.IN_REVIEW -> R.string.registry_payment_disputed
        PaymentMark.NOT_PAID -> R.string.registry_payment_not_paid
        PaymentMark.NONE -> null
    }

internal fun PaymentMark.registryTone(): AmountLabelTone =
    when (this) {
        PaymentMark.COLLECTED -> {
            AmountLabelTone.POSITIVE
        }

        PaymentMark.NOT_PAID -> {
            AmountLabelTone.NEGATIVE
        }

        PaymentMark.TO_COLLECT,
        PaymentMark.TO_CONFIRM,
        PaymentMark.IN_REVIEW,
        PaymentMark.NONE,
        -> {
            AmountLabelTone.NEUTRAL
        }
    }

// The detail names the payment also before the attention is completed.
@StringRes
internal fun PaymentStatus.registryLabelRes(): Int =
    when (this) {
        PaymentStatus.PENDING -> R.string.registry_payment_pending

        PaymentStatus.PATIENT_CONFIRMED -> R.string.registry_payment_to_confirm

        PaymentStatus.PROFESSIONAL_CONFIRMED,
        PaymentStatus.BOTH_CONFIRMED,
        PaymentStatus.RESOLVED_PAID,
        -> R.string.registry_payment_paid

        PaymentStatus.DISPUTED -> R.string.registry_payment_disputed

        PaymentStatus.RESOLVED_NOT_PAID -> R.string.registry_payment_not_paid

        PaymentStatus.CANCELLED -> R.string.registry_payment_cancelled
    }

@Composable
internal fun AttentionRecord.cardDateText(): String {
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
internal fun IncomePeriod.filterLabel(): String =
    when (this) {
        IncomePeriod.All -> {
            stringResource(R.string.date_filter_all)
        }

        IncomePeriod.ThisMonth -> {
            stringResource(R.string.date_filter_this_month)
        }

        IncomePeriod.PreviousMonth -> {
            stringResource(R.string.date_filter_previous_month)
        }

        is IncomePeriod.Custom -> {
            val locale = LocalConfiguration.current.locales[0]
            stringResource(
                R.string.date_filter_custom,
                formatDayMonth(range.first, locale),
                formatDayMonth(range.last, locale),
            )
        }
    }

@StringRes
internal fun RegistryError.messageRes(): Int =
    when (this) {
        RegistryError.NetworkUnavailable -> R.string.error_network_unavailable
        RegistryError.NotSignedIn, RegistryError.Unexpected -> R.string.error_unexpected
    }
