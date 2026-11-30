package bo.saludencasa.features.registry.data.repository

import bo.saludencasa.features.registry.data.datasource.SupabaseRegistryDataSource
import bo.saludencasa.features.registry.data.mapper.toAttentionRecord
import bo.saludencasa.features.registry.data.mapper.toRegistryError
import bo.saludencasa.features.registry.data.mapper.toRequestRecord
import bo.saludencasa.features.registry.domain.model.RegistryError
import bo.saludencasa.features.registry.domain.model.RegistryQuery
import bo.saludencasa.features.registry.domain.model.RegistryRecord
import bo.saludencasa.features.registry.domain.model.RegistryRecordResult
import bo.saludencasa.features.registry.domain.model.RegistryRecordsResult
import bo.saludencasa.features.registry.domain.model.RegistryView
import bo.saludencasa.features.registry.domain.repository.IRegistryRepository
import kotlinx.coroutines.CancellationException

class RegistryRepository(
    private val dataSource: SupabaseRegistryDataSource,
) : IRegistryRepository {
    override suspend fun getRecords(
        query: RegistryQuery,
        offset: Int,
        limit: Int,
    ): RegistryRecordsResult {
        if (dataSource.currentUserId() == null) {
            return RegistryRecordsResult.Failure(RegistryError.NotSignedIn)
        }
        val from = query.range.from?.toString()
        val to = query.range.to?.toString()

        return try {
            val records: List<RegistryRecord> =
                when (query) {
                    is RegistryQuery.Requests -> {
                        dataSource
                            .fetchRequests(query.status?.name, from, to, offset.toLong(), limit.toLong())
                            .map {
                                it.toRequestRecord()
                                    ?: return RegistryRecordsResult.Failure(RegistryError.Unexpected)
                            }
                    }

                    is RegistryQuery.Attentions -> {
                        dataSource
                            .fetchAttentions(query.status?.name, from, to, offset.toLong(), limit.toLong())
                            .map {
                                it.toAttentionRecord()
                                    ?: return RegistryRecordsResult.Failure(RegistryError.Unexpected)
                            }
                    }
                }
            RegistryRecordsResult.Loaded(records)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Exception) {
            RegistryRecordsResult.Failure(failure.toRegistryError())
        }
    }

    override suspend fun getRecord(
        requestId: String,
        view: RegistryView,
    ): RegistryRecordResult {
        if (dataSource.currentUserId() == null) {
            return RegistryRecordResult.Failure(RegistryError.NotSignedIn)
        }

        return try {
            val record: RegistryRecord? =
                when (view) {
                    RegistryView.REQUESTS -> {
                        val dto = dataSource.fetchRequest(requestId) ?: return RegistryRecordResult.NotFound
                        dto.toRequestRecord()
                    }

                    RegistryView.ATTENTIONS -> {
                        val dto = dataSource.fetchAttention(requestId) ?: return RegistryRecordResult.NotFound
                        dto.toAttentionRecord()
                    }
                }
            record?.let(RegistryRecordResult::Loaded) ?: RegistryRecordResult.Failure(RegistryError.Unexpected)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Exception) {
            RegistryRecordResult.Failure(failure.toRegistryError())
        }
    }
}
