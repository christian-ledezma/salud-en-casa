package bo.saludencasa.features.registry.data.mapper

import bo.saludencasa.features.registry.data.model.AttentionRecordDto
import bo.saludencasa.features.registry.data.model.RequestRecordDto
import bo.saludencasa.features.requests.domain.model.RequestModality
import bo.saludencasa.features.requests.domain.model.RequestStatus
import bo.saludencasa.features.services.domain.model.PaymentMethod
import bo.saludencasa.features.services.domain.model.PaymentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant

class RegistryMapperTest {
    private fun requestDto(
        status: String = "EXPIRED",
        modality: String = "IMMEDIATE",
        budget: BigDecimal? = null,
    ) = RequestRecordDto(
        requestId = "q1",
        status = status,
        modality = modality,
        serviceTypeName = "Curación de heridas",
        patientName = "María Quispe",
        city = "La Paz",
        suggestedBudgetBob = budget,
        createdAt = "2026-11-28T13:10:00.123456+00:00",
        offerCount = 2,
        lastOfferBob = BigDecimal("95.00"),
    )

    private fun attentionDto(
        status: String = "CANCELLED",
        paymentStatus: String? = "CANCELLED",
        paymentMethod: String? = null,
        cancelledAt: String? = "2026-11-23T13:40:00+00:00",
    ) = AttentionRecordDto(
        requestId = "a1",
        status = status,
        modality = "IMMEDIATE",
        serviceTypeName = "Curación de heridas",
        patientName = "María Quispe",
        professionalName = "Ana Flores",
        city = "La Paz",
        finalAmountBob = BigDecimal("110.00"),
        requestedAt = "2026-11-23T13:05:00+00:00",
        createdAt = "2026-11-23T13:21:00+00:00",
        cancelledAt = cancelledAt,
        cancelledByPatient = true,
        paymentStatus = paymentStatus,
        paymentMethod = paymentMethod,
        offerCount = 3,
    )

    @Test
    fun aRequestWithoutBudgetIsReadAsWithoutBudget() {
        val record = requestDto().toRequestRecord()!!

        assertEquals(RequestStatus.EXPIRED, record.status)
        assertEquals(RequestModality.IMMEDIATE, record.modality)
        assertNull(record.suggestedBudgetBob)
        assertEquals(BigDecimal("95.00"), record.lastOfferBob)
    }

    // A row the client cannot read fails the page instead of drawing a card with a hole.
    @Test
    fun aStatusOrModalityTheClientDoesNotKnowRejectsTheRow() {
        assertNull(requestDto(status = "ARCHIVED").toRequestRecord())
        assertNull(requestDto(modality = "LATER").toRequestRecord())
        assertNull(attentionDto(status = "PAUSED").toAttentionRecord())
    }

    @Test
    fun aCancelledAttentionCarriesWhoAndWhen() {
        val record = attentionDto().toAttentionRecord()!!

        assertEquals(Instant.parse("2026-11-23T13:40:00Z"), record.cancelledAt)
        assertEquals(true, record.cancelledByPatient)
        assertEquals(PaymentStatus.CANCELLED, record.payment!!.status)
    }

    @Test
    fun aPaymentTheClientDoesNotKnowRejectsTheRow() {
        assertNull(attentionDto(paymentStatus = "SETTLED").toAttentionRecord())
        assertNull(attentionDto(paymentMethod = "CARD").toAttentionRecord())
        assertEquals(
            PaymentMethod.CASH,
            attentionDto(
                paymentStatus = "BOTH_CONFIRMED",
                paymentMethod = "CASH",
            ).toAttentionRecord()!!.payment!!.method,
        )
    }

    @Test
    fun anUnreadableTimeRejectsTheRow() {
        assertNull(attentionDto(cancelledAt = "ayer").toAttentionRecord())
    }
}
