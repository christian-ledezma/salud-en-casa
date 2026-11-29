package bo.saludencasa.features.services.domain.model

import bo.saludencasa.features.services.attentionSummary
import org.junit.Assert.assertEquals
import org.junit.Test

// docs/decisions.md, 2026-11-28, HU-32: what the professional's card says about the
// payment, by the same rule my_income sums with.
class PaymentMarkTest {
    private fun completedWith(status: PaymentStatus?) =
        attentionSummary(status = ServiceStatus.COMPLETED, paymentStatus = status).paymentMark

    // HU-28, 2026-11-24: a receipt the professional declared first, a payment both
    // confirmed and a dispute resolved as paid are money in hand.
    @Test
    fun whatHu28CallsCollectedIsCollected() {
        listOf(
            PaymentStatus.PROFESSIONAL_CONFIRMED,
            PaymentStatus.BOTH_CONFIRMED,
            PaymentStatus.RESOLVED_PAID,
        ).forEach { status ->
            assertEquals(status.name, PaymentMark.COLLECTED, completedWith(status))
        }
    }

    // Each of the three that are still owed says why, because each asks something
    // different of the professional.
    @Test
    fun whatIsStillOwedSaysWhyItIsOwed() {
        assertEquals(PaymentMark.TO_COLLECT, completedWith(PaymentStatus.PENDING))
        assertEquals(PaymentMark.TO_CONFIRM, completedWith(PaymentStatus.PATIENT_CONFIRMED))
        assertEquals(PaymentMark.IN_REVIEW, completedWith(PaymentStatus.DISPUTED))
    }

    @Test
    fun aDisputeResolvedAsNotPaidIsNotPaid() {
        assertEquals(PaymentMark.NOT_PAID, completedWith(PaymentStatus.RESOLVED_NOT_PAID))
    }

    // An attention not done yet is not owed: its payment waits as PENDING since the
    // agreement, and «Por cobrar» on an assigned card would count work not done.
    @Test
    fun anAttentionNotCompletedHasNoPaymentMark() {
        listOf(ServiceStatus.ASSIGNED, ServiceStatus.IN_PROGRESS, ServiceStatus.CANCELLED).forEach { status ->
            assertEquals(
                status.name,
                PaymentMark.NONE,
                attentionSummary(status = status, paymentStatus = PaymentStatus.PENDING).paymentMark,
            )
        }
    }

    @Test
    fun aRowWithoutPaymentHasNoPaymentMark() {
        assertEquals(PaymentMark.NONE, completedWith(null))
        assertEquals(PaymentMark.NONE, completedWith(PaymentStatus.CANCELLED))
    }
}
