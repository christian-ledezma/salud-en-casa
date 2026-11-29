package bo.saludencasa.features.services.domain.repository

import bo.saludencasa.features.services.domain.model.ActiveAttentionResult
import bo.saludencasa.features.services.domain.model.AdvanceAttentionResult
import bo.saludencasa.features.services.domain.model.AnswerPaymentResult
import bo.saludencasa.features.services.domain.model.AttentionRange
import bo.saludencasa.features.services.domain.model.AttentionResult
import bo.saludencasa.features.services.domain.model.AttentionSide
import bo.saludencasa.features.services.domain.model.AttentionStep
import bo.saludencasa.features.services.domain.model.CancelAttentionResult
import bo.saludencasa.features.services.domain.model.ConfirmPaymentResult
import bo.saludencasa.features.services.domain.model.IncomeResult
import bo.saludencasa.features.services.domain.model.MyAttentionsResult
import bo.saludencasa.features.services.domain.model.PaymentAnswer
import bo.saludencasa.features.services.domain.model.PaymentMethod
import bo.saludencasa.features.services.domain.vo.CancellationReason
import kotlinx.coroutines.flow.Flow

interface IServiceRepository {
    // The sealed agreement of a request, read by whichever of its two parties
    // opens it (RF-08.5, RF-08.6).
    suspend fun getAttention(requestId: String): AttentionResult

    suspend fun getMyAttentions(
        side: AttentionSide,
        offset: Int,
        limit: Int,
        range: AttentionRange,
    ): MyAttentionsResult

    // RF-13.2: summed in the engine, because the list is paginated (RNF-08).
    suspend fun getMyIncome(range: AttentionRange): IncomeResult

    suspend fun getActiveAttention(side: AttentionSide): ActiveAttentionResult

    suspend fun advance(
        requestId: String,
        step: AttentionStep,
    ): AdvanceAttentionResult

    suspend fun cancel(
        requestId: String,
        reason: CancellationReason,
    ): CancelAttentionResult

    // RF-11.2: the patient's side. The engine seals when.
    suspend fun confirmPayment(
        serviceId: String,
        method: PaymentMethod,
    ): ConfirmPaymentResult

    // RF-11.3: the professional's side when they declare first.
    suspend fun confirmReceipt(
        serviceId: String,
        method: PaymentMethod,
    ): ConfirmPaymentResult

    suspend fun answerPayment(
        serviceId: String,
        answer: PaymentAnswer,
    ): AnswerPaymentResult

    suspend fun acceptReceipt(serviceId: String): AnswerPaymentResult

    fun attentionSignals(requestId: String): Flow<Unit>
}
