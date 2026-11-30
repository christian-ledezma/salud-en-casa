package bo.saludencasa.di

import bo.saludencasa.features.registry.data.datasource.SupabaseRegistryDataSource
import bo.saludencasa.features.registry.data.repository.RegistryRepository
import bo.saludencasa.features.registry.domain.model.RegistryView
import bo.saludencasa.features.registry.domain.repository.IRegistryRepository
import bo.saludencasa.features.registry.domain.usecase.GetRegistryPageUseCase
import bo.saludencasa.features.registry.domain.usecase.GetRegistryRecordUseCase
import bo.saludencasa.features.registry.presentation.RegistryDetailViewModel
import bo.saludencasa.features.registry.presentation.RegistryViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val registryModule =
    module {
        single { SupabaseRegistryDataSource(supabase = get()) }
        single<IRegistryRepository> { RegistryRepository(get()) }

        factory { GetRegistryPageUseCase(get()) }
        factory { GetRegistryRecordUseCase(get()) }

        viewModel { RegistryViewModel(get()) }
        viewModel { (requestId: String, view: RegistryView) -> RegistryDetailViewModel(requestId, view, get()) }
    }
