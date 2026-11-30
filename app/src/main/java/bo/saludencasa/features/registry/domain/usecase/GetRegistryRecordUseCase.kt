package bo.saludencasa.features.registry.domain.usecase

import bo.saludencasa.features.registry.domain.model.RegistryRecordResult
import bo.saludencasa.features.registry.domain.model.RegistryView
import bo.saludencasa.features.registry.domain.repository.IRegistryRepository

class GetRegistryRecordUseCase(
    private val repository: IRegistryRepository,
) {
    suspend operator fun invoke(
        requestId: String,
        view: RegistryView,
    ): RegistryRecordResult = repository.getRecord(requestId, view)
}
