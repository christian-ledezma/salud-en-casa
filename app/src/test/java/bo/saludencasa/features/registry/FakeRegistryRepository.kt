package bo.saludencasa.features.registry

import bo.saludencasa.features.registry.domain.model.AttentionRecord
import bo.saludencasa.features.registry.domain.model.RecordPayment
import bo.saludencasa.features.registry.domain.model.RegistryError
import bo.saludencasa.features.registry.domain.model.RegistryQuery
import bo.saludencasa.features.registry.domain.model.RegistryRecord
import bo.saludencasa.features.registry.domain.model.RegistryRecordResult
import bo.saludencasa.features.registry.domain.model.RegistryRecordsResult
import bo.saludencasa.features.registry.domain.model.RegistryView
import bo.saludencasa.features.registry.domain.model.RequestRecord
import bo.saludencasa.features.registry.domain.repository.IRegistryRepository
import bo.saludencasa.features.requests.domain.model.RequestModality
import bo.saludencasa.features.requests.domain.model.RequestStatus
import bo.saludencasa.features.services.domain.model.PaymentStatus
import bo.saludencasa.features.services.domain.model.ServiceStatus
import kotlinx.coroutines.CompletableDeferred
import java.math.BigDecimal
import java.time.Instant

class FakeRegistryRepository : IRegistryRepository {
    var requests: List<RegistryRecord> = emptyList()
    var attentions: List<RegistryRecord> = emptyList()
    var error: RegistryError? = null
    val queries = mutableListOf<Pair<RegistryQuery, Int>>()

    // Holds only the next read, so a later one can overtake it.
    var holdNextRead: CompletableDeferred<Unit>? = null

    override suspend fun getRecords(
        query: RegistryQuery,
        offset: Int,
        limit: Int,
    ): RegistryRecordsResult {
        queries += query to offset
        holdNextRead?.let { hold ->
            holdNextRead = null
            hold.await()
        }
        error?.let { return RegistryRecordsResult.Failure(it) }
        val rows =
            when (query) {
                is RegistryQuery.Requests -> requests
                is RegistryQuery.Attentions -> attentions
            }
        return RegistryRecordsResult.Loaded(rows.drop(offset).take(limit))
    }

    override suspend fun getRecord(
        requestId: String,
        view: RegistryView,
    ): RegistryRecordResult {
        error?.let { return RegistryRecordResult.Failure(it) }
        val rows = if (view == RegistryView.REQUESTS) requests else attentions
        return rows.firstOrNull { it.requestId == requestId }?.let(RegistryRecordResult::Loaded)
            ?: RegistryRecordResult.NotFound
    }
}

fun requestRecord(
    requestId: String = "q1",
    status: RequestStatus = RequestStatus.EXPIRED,
    professionalName: String? = null,
    budget: BigDecimal? = BigDecimal("80.00"),
    offerCount: Int = 0,
    lastOfferBob: BigDecimal? = null,
): RequestRecord =
    RequestRecord(
        requestId = requestId,
        status = status,
        modality = if (professionalName == null) RequestModality.IMMEDIATE else RequestModality.SCHEDULED,
        serviceTypeName = "Curación de heridas",
        patientName = "María Quispe",
        professionalName = professionalName,
        city = "La Paz",
        suggestedBudgetBob = budget,
        createdAt = Instant.parse("2026-11-28T13:10:00Z"),
        scheduledAt = professionalName?.let { Instant.parse("2026-12-02T14:00:00Z") },
        offerCount = offerCount,
        lastOfferBob = lastOfferBob,
    )

fun attentionRecord(
    requestId: String = "a1",
    status: ServiceStatus = ServiceStatus.COMPLETED,
    paymentStatus: PaymentStatus? = PaymentStatus.PENDING,
    scheduledAt: Instant? = null,
    startedAt: Instant? = Instant.parse("2026-11-25T04:46:00Z"),
    finishedAt: Instant? = Instant.parse("2026-11-25T05:30:00Z"),
    cancelledAt: Instant? = null,
    cancelledByPatient: Boolean? = null,
): AttentionRecord =
    AttentionRecord(
        requestId = requestId,
        status = status,
        modality = RequestModality.IMMEDIATE,
        serviceTypeName = "Aplicación de inyectables",
        patientName = "María Quispe",
        professionalName = "Ana Flores",
        city = "La Paz",
        finalAmountBob = BigDecimal("55.00"),
        requestedAt = Instant.parse("2026-11-25T04:30:00Z"),
        createdAt = Instant.parse("2026-11-25T04:40:00Z"),
        scheduledAt = scheduledAt,
        startedAt = startedAt,
        finishedAt = finishedAt,
        cancelledAt = cancelledAt,
        cancelledByPatient = cancelledByPatient,
        payment =
            paymentStatus?.let {
                RecordPayment(
                    status = it,
                    method = null,
                    patientConfirmedAt = null,
                    professionalConfirmedAt = null,
                    disputedAt = null,
                    resolvedAt = null,
                )
            },
        offerCount = 2,
    )
