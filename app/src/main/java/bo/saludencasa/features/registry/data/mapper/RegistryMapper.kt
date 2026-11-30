package bo.saludencasa.features.registry.data.mapper

import bo.saludencasa.features.registry.data.model.AttentionRecordDto
import bo.saludencasa.features.registry.data.model.RequestRecordDto
import bo.saludencasa.features.registry.domain.model.AttentionRecord
import bo.saludencasa.features.registry.domain.model.RecordPayment
import bo.saludencasa.features.registry.domain.model.RegistryError
import bo.saludencasa.features.registry.domain.model.RequestRecord
import bo.saludencasa.features.requests.domain.model.RequestModality
import bo.saludencasa.features.requests.domain.model.RequestStatus
import bo.saludencasa.features.services.domain.model.PaymentMethod
import bo.saludencasa.features.services.domain.model.PaymentStatus
import bo.saludencasa.features.services.domain.model.ServiceStatus
import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import java.io.IOException
import java.time.Instant
import java.time.OffsetDateTime

// A status, modality or time the client does not recognise is a contract mismatch: it maps to
// null so the repository reports Unexpected instead of showing a card with a hole.
internal fun RequestRecordDto.toRequestRecord(): RequestRecord? =
    RequestRecord(
        requestId = requestId,
        status = RequestStatus.entries.firstOrNull { it.name == status } ?: return null,
        modality = RequestModality.entries.firstOrNull { it.name == modality } ?: return null,
        serviceTypeName = serviceTypeName,
        patientName = patientName,
        professionalName = professionalName,
        city = city,
        suggestedBudgetBob = suggestedBudgetBob,
        createdAt = parseInstant(createdAt) ?: return null,
        scheduledAt = scheduledAt?.let { parseInstant(it) ?: return null },
        offerCount = offerCount,
        lastOfferBob = lastOfferBob,
    )

internal fun AttentionRecordDto.toAttentionRecord(): AttentionRecord? =
    AttentionRecord(
        requestId = requestId,
        status = ServiceStatus.entries.firstOrNull { it.name == status } ?: return null,
        modality = RequestModality.entries.firstOrNull { it.name == modality } ?: return null,
        serviceTypeName = serviceTypeName,
        patientName = patientName,
        professionalName = professionalName,
        city = city,
        finalAmountBob = finalAmountBob,
        requestedAt = parseInstant(requestedAt) ?: return null,
        createdAt = parseInstant(createdAt) ?: return null,
        scheduledAt = scheduledAt?.let { parseInstant(it) ?: return null },
        startedAt = startedAt?.let { parseInstant(it) ?: return null },
        finishedAt = finishedAt?.let { parseInstant(it) ?: return null },
        cancelledAt = cancelledAt?.let { parseInstant(it) ?: return null },
        cancelledByPatient = cancelledByPatient,
        payment =
            paymentStatus?.let { raw ->
                RecordPayment(
                    status = PaymentStatus.entries.firstOrNull { it.name == raw } ?: return null,
                    method =
                        paymentMethod?.let { m ->
                            PaymentMethod.entries.firstOrNull { it.name == m } ?: return null
                        },
                    patientConfirmedAt = patientConfirmedAt?.let { parseInstant(it) ?: return null },
                    professionalConfirmedAt = professionalConfirmedAt?.let { parseInstant(it) ?: return null },
                    disputedAt = disputedAt?.let { parseInstant(it) ?: return null },
                    resolvedAt = resolvedAt?.let { parseInstant(it) ?: return null },
                )
            },
        offerCount = offerCount,
    )

// PostgREST writes the offset as +00:00, which Instant.parse does not take.
private fun parseInstant(text: String): Instant? = runCatching { OffsetDateTime.parse(text).toInstant() }.getOrNull()

internal fun Throwable.toRegistryError(): RegistryError =
    if (this is HttpRequestTimeoutException || this is HttpRequestException || this is IOException) {
        RegistryError.NetworkUnavailable
    } else {
        RegistryError.Unexpected
    }
