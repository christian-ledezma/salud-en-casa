package bo.saludencasa.features.services.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// docs/decisions.md, 2026-11-28, HU-32: the shortcuts of the filter and the range the
// engine receives.
class IncomePeriodTest {
    private val laPaz = ZoneId.of("America/La_Paz")

    @Test
    fun allHasNoDays() {
        assertNull(IncomePeriod.All.days(LocalDate.of(2026, 11, 28)))
    }

    @Test
    fun thisMonthRunsFromItsFirstToItsLastDay() {
        assertEquals(
            DayRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)),
            IncomePeriod.ThisMonth.days(LocalDate.of(2026, 11, 28)),
        )
    }

    // The first of the month is still this month, not the previous one.
    @Test
    fun onTheFirstDayThisMonthIsTheNewMonth() {
        assertEquals(
            DayRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)),
            IncomePeriod.ThisMonth.days(LocalDate.of(2026, 12, 1)),
        )
    }

    @Test
    fun thePreviousMonthOfJanuaryIsDecemberOfTheYearBefore() {
        assertEquals(
            DayRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)),
            IncomePeriod.PreviousMonth.days(LocalDate.of(2027, 1, 15)),
        )
    }

    // From the 31st, a month back is the 30th or less; the last day has to be the
    // month's own.
    @Test
    fun thePreviousMonthEndsOnItsOwnLastDay() {
        assertEquals(
            DayRange(LocalDate.of(2028, 2, 1), LocalDate.of(2028, 2, 29)),
            IncomePeriod.PreviousMonth.days(LocalDate.of(2028, 3, 31)),
        )
        assertEquals(
            DayRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)),
            IncomePeriod.PreviousMonth.days(LocalDate.of(2026, 12, 31)),
        )
    }

    @Test
    fun aChosenRangeIsTheOneChosen() {
        val range = DayRange(LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 23))

        assertEquals(range, IncomePeriod.Custom(range).days(LocalDate.of(2026, 11, 28)))
    }

    // Both days count: the engine's bound is exclusive, so it has to be the day after the
    // last one, at midnight in La Paz (UTC-4), not in UTC.
    @Test
    fun theLastDayCountsWholeInLaPaz() {
        val range = DayRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)).toAttentionRange(laPaz)

        assertEquals(Instant.parse("2026-11-01T04:00:00Z"), range.from)
        assertEquals(Instant.parse("2026-12-01T04:00:00Z"), range.to)
    }

    @Test
    fun aSingleDayIsTwentyFourHours() {
        val day = LocalDate.of(2026, 11, 23)
        val range = DayRange(day, day).toAttentionRange(laPaz)

        assertEquals(Instant.parse("2026-11-23T04:00:00Z"), range.from)
        assertEquals(Instant.parse("2026-11-24T04:00:00Z"), range.to)
    }
}
