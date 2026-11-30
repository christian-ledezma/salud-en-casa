package bo.saludencasa.features.registry.domain.model

import bo.saludencasa.features.registry.attentionRecord
import bo.saludencasa.features.services.domain.model.AttentionDateKind
import bo.saludencasa.features.services.domain.model.PaymentMark
import bo.saludencasa.features.services.domain.model.PaymentStatus
import bo.saludencasa.features.services.domain.model.ServiceStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class AttentionRecordTest {
    private val appointment = Instant.parse("2026-12-02T14:00:00Z")
    private val cancelled = Instant.parse("2026-11-25T05:00:00Z")

    // The timeline is what the administrator reads to supervise a case: what happened, in the
    // order it happened.
    @Test
    fun aCompletedAttentionTellsItsStepsInOrder() {
        val record = attentionRecord(scheduledAt = appointment)

        assertEquals(
            listOf(
                TimelineEvent.Requested(record.requestedAt),
                TimelineEvent.Agreed(record.createdAt, offerCount = 2),
                TimelineEvent.Appointment(appointment),
                TimelineEvent.Started(record.startedAt!!),
                TimelineEvent.Completed(record.finishedAt!!),
            ),
            record.timeline,
        )
    }

    // docs/decisions.md, 2026-11-29, HU-33: who cancelled and when, never why.
    @Test
    fun aCancellationSaysWhoCancelled() {
        val byPatient =
            attentionRecord(
                status = ServiceStatus.CANCELLED,
                startedAt = null,
                finishedAt = null,
                cancelledAt = cancelled,
                cancelledByPatient = true,
            )
        val byProfessional = byPatient.copy(cancelledByPatient = false)

        assertEquals(TimelineEvent.Cancelled(cancelled, byPatient = true), byPatient.timeline.last())
        assertEquals(TimelineEvent.Cancelled(cancelled, byPatient = false), byProfessional.timeline.last())
        assertEquals(2 + 1, byPatient.timeline.size)
    }

    // The same rule as HU-32: only a completed attention is paid or owed.
    @Test
    fun thePaymentMarkFollowsTheRuleOfTheProfessionalsHistory() {
        assertEquals(PaymentMark.COLLECTED, attentionRecord(paymentStatus = PaymentStatus.BOTH_CONFIRMED).paymentMark)
        assertEquals(PaymentMark.NOT_PAID, attentionRecord(paymentStatus = PaymentStatus.RESOLVED_NOT_PAID).paymentMark)
        assertEquals(
            PaymentMark.NONE,
            attentionRecord(status = ServiceStatus.ASSIGNED, paymentStatus = PaymentStatus.PENDING).paymentMark,
        )
    }

    @Test
    fun theCardIsDatedLikeEveryOtherCard() {
        assertEquals(AttentionDateKind.APPOINTMENT, attentionRecord(scheduledAt = appointment).cardDate.kind)
        assertEquals(AttentionDateKind.STARTED, attentionRecord().cardDate.kind)
        assertEquals(AttentionDateKind.AGREED, attentionRecord(startedAt = null, finishedAt = null).cardDate.kind)
    }
}
