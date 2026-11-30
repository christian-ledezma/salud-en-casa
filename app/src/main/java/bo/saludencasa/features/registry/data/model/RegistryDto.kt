package bo.saludencasa.features.registry.data.model

import bo.saludencasa.core.network.BigDecimalSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.math.BigDecimal

// A row of admin_request_registry.
@Serializable
data class RequestRecordDto(
    @SerialName("request_id") val requestId: String,
    val status: String,
    val modality: String,
    @SerialName("service_type_name") val serviceTypeName: String,
    @SerialName("patient_name") val patientName: String,
    @SerialName("professional_name") val professionalName: String? = null,
    val city: String,
    @Serializable(with = BigDecimalSerializer::class)
    @SerialName("suggested_budget_bob") val suggestedBudgetBob: BigDecimal? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("offer_count") val offerCount: Int,
    @Serializable(with = BigDecimalSerializer::class)
    @SerialName("last_offer_bob") val lastOfferBob: BigDecimal? = null,
)

// A row of admin_attention_registry.
@Serializable
data class AttentionRecordDto(
    @SerialName("request_id") val requestId: String,
    val status: String,
    val modality: String,
    @SerialName("service_type_name") val serviceTypeName: String,
    @SerialName("patient_name") val patientName: String,
    @SerialName("professional_name") val professionalName: String,
    val city: String,
    @Serializable(with = BigDecimalSerializer::class)
    @SerialName("final_amount_bob") val finalAmountBob: BigDecimal,
    @SerialName("requested_at") val requestedAt: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("finished_at") val finishedAt: String? = null,
    @SerialName("cancelled_at") val cancelledAt: String? = null,
    @SerialName("cancelled_by_patient") val cancelledByPatient: Boolean? = null,
    @SerialName("payment_status") val paymentStatus: String? = null,
    @SerialName("payment_method") val paymentMethod: String? = null,
    @SerialName("patient_confirmed_at") val patientConfirmedAt: String? = null,
    @SerialName("professional_confirmed_at") val professionalConfirmedAt: String? = null,
    @SerialName("disputed_at") val disputedAt: String? = null,
    @SerialName("resolved_at") val resolvedAt: String? = null,
    @SerialName("offer_count") val offerCount: Int,
)
