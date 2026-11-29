package bo.saludencasa.features.services.data.model

import bo.saludencasa.core.network.BigDecimalSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.math.BigDecimal

// The single named argument of my_attention.
@Serializable
data class AttentionRequestIdParam(
    @SerialName("p_request_id") val requestId: String,
)

@Serializable
data class MyAttentionsParams(
    @SerialName("p_role") val role: String,
    @SerialName("p_limit") val limit: Int,
    @SerialName("p_offset") val offset: Int,
    @SerialName("p_from") val from: String? = null,
    @SerialName("p_to") val to: String? = null,
)

@Serializable
data class MyIncomeParams(
    @SerialName("p_from") val from: String?,
    @SerialName("p_to") val to: String?,
)

@Serializable
data class IncomeDto(
    @Serializable(with = BigDecimalSerializer::class)
    @SerialName("collected_bob") val collectedBob: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class)
    @SerialName("to_collect_bob") val toCollectBob: BigDecimal,
)

@Serializable
data class ActiveAttentionParams(
    @SerialName("p_role") val role: String,
)

// A row of my_attentions and of my_active_attention.
@Serializable
data class AttentionSummaryDto(
    @SerialName("request_id") val requestId: String,
    val status: String,
    @Serializable(with = BigDecimalSerializer::class)
    @SerialName("final_amount_bob") val finalAmountBob: BigDecimal,
    @SerialName("service_type_name") val serviceTypeName: String,
    @SerialName("counterpart_name") val counterpartName: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("my_rating") val myRating: Int? = null,
    @SerialName("payment_status") val paymentStatus: String? = null,
)

// A row of my_attention: the service, the frozen amount and the counterpart
// relative to the caller. The amount rides through BigDecimalSerializer so the
// stored scale is not lost through a double.
@Serializable
data class AttentionDto(
    @SerialName("service_id") val serviceId: String,
    @SerialName("request_id") val requestId: String,
    val status: String,
    @Serializable(with = BigDecimalSerializer::class)
    @SerialName("final_amount_bob") val finalAmountBob: BigDecimal,
    @SerialName("service_type_name") val serviceTypeName: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("counterpart_id") val counterpartId: String,
    @SerialName("counterpart_name") val counterpartName: String,
    @SerialName("counterpart_photo_url") val counterpartPhotoUrl: String? = null,
    @SerialName("i_am_patient") val iAmPatient: Boolean,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("finished_at") val finishedAt: String? = null,
    val description: String? = null,
    val city: String,
    @SerialName("address_text") val addressText: String? = null,
    val reference: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("conversation_open") val conversationOpen: Boolean,
    @SerialName("conversation_writable_until") val conversationWritableUntil: String? = null,
    @SerialName("cancellation_reason") val cancellationReason: String? = null,
    @SerialName("cancelled_by_me") val cancelledByMe: Boolean? = null,
    @SerialName("cancelled_at") val cancelledAt: String? = null,
    @SerialName("payment_status") val paymentStatus: String,
    @SerialName("payment_method") val paymentMethod: String? = null,
    @SerialName("patient_confirmed_at") val patientConfirmedAt: String? = null,
    @SerialName("professional_confirmed_at") val professionalConfirmedAt: String? = null,
    @SerialName("disputed_at") val disputedAt: String? = null,
    @SerialName("resolved_at") val resolvedAt: String? = null,
    @SerialName("my_rating") val myRating: Int? = null,
    @SerialName("my_review_comment") val myReviewComment: String? = null,
    @SerialName("my_reviewed_at") val myReviewedAt: String? = null,
)

@Serializable
data class ServiceStatusRow(
    val status: String,
)
