package bo.saludencasa.features.services.domain.usecase

import bo.saludencasa.features.services.domain.model.AttentionRange
import bo.saludencasa.features.services.domain.model.IncomeResult
import bo.saludencasa.features.services.domain.repository.IServiceRepository

class GetMyIncomeUseCase(
    private val repository: IServiceRepository,
) {
    suspend operator fun invoke(range: AttentionRange): IncomeResult = repository.getMyIncome(range)
}
