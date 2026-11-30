package bo.saludencasa.features.registry.domain.repository

import bo.saludencasa.features.registry.domain.model.RegistryQuery
import bo.saludencasa.features.registry.domain.model.RegistryRecordResult
import bo.saludencasa.features.registry.domain.model.RegistryRecordsResult
import bo.saludencasa.features.registry.domain.model.RegistryView

interface IRegistryRepository {
    suspend fun getRecords(
        query: RegistryQuery,
        offset: Int,
        limit: Int,
    ): RegistryRecordsResult

    suspend fun getRecord(
        requestId: String,
        view: RegistryView,
    ): RegistryRecordResult
}
