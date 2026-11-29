package bo.saludencasa.features.services.domain.model

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// What the engine filters on: from inclusive, to exclusive, null for no bound.
data class AttentionRange(
    val from: Instant?,
    val to: Instant?,
) {
    companion object {
        val All = AttentionRange(from = null, to = null)
    }
}

// Both days count, as the person chose them.
data class DayRange(
    val first: LocalDate,
    val last: LocalDate,
) {
    fun toAttentionRange(zone: ZoneId): AttentionRange =
        AttentionRange(
            from = first.atStartOfDay(zone).toInstant(),
            to = last.plusDays(1).atStartOfDay(zone).toInstant(),
        )
}

// docs/decisions.md, 2026-11-28, HU-32, the shortcuts of the filter.
sealed interface IncomePeriod {
    fun days(today: LocalDate): DayRange?

    data object All : IncomePeriod {
        override fun days(today: LocalDate): DayRange? = null
    }

    data object ThisMonth : IncomePeriod {
        override fun days(today: LocalDate): DayRange = monthOf(today)
    }

    data object PreviousMonth : IncomePeriod {
        override fun days(today: LocalDate): DayRange = monthOf(today.minusMonths(1))
    }

    data class Custom(
        val range: DayRange,
    ) : IncomePeriod {
        override fun days(today: LocalDate): DayRange = range
    }
}

private fun monthOf(day: LocalDate): DayRange =
    DayRange(first = day.withDayOfMonth(1), last = day.withDayOfMonth(day.lengthOfMonth()))

// The amount is the frozen one, whole for the professional (INV-04, INV-10).
data class Income(
    val collectedBob: BigDecimal,
    val toCollectBob: BigDecimal,
)

sealed interface IncomeResult {
    data class Loaded(
        val income: Income,
    ) : IncomeResult

    data class Failure(
        val error: ServiceError,
    ) : IncomeResult
}
