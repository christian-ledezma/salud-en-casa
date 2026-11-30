package bo.saludencasa.features.registry.domain.usecase

import bo.saludencasa.features.registry.domain.model.RegistryPageResult
import bo.saludencasa.features.registry.domain.model.RegistryQuery
import bo.saludencasa.features.registry.domain.model.RegistryRecordsResult
import bo.saludencasa.features.registry.domain.repository.IRegistryRepository

class GetRegistryPageUseCase(
    private val repository: IRegistryRepository,
) {
    // RNF-08: one bounded page; a short one is the end of the list.
    suspend operator fun invoke(
        query: RegistryQuery,
        offset: Int,
    ): RegistryPageResult =
        when (val result = repository.getRecords(query, offset = offset, limit = PAGE_SIZE)) {
            is RegistryRecordsResult.Loaded -> {
                RegistryPageResult.Loaded(result.records, endReached = result.records.size < PAGE_SIZE)
            }

            is RegistryRecordsResult.Failure -> {
                RegistryPageResult.Failure(result.error)
            }
        }

    companion object {
        const val PAGE_SIZE = 20
    }
}
