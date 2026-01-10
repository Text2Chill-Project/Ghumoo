package org.kashi.ghumoo.di

import org.kashi.ghumoo.data.repository.TouristPlacesRepository
import org.kashi.ghumoo.presentation.viewmodel.TouristPlacesViewModel
import org.koin.dsl.module

val appModule = module {
    single { TouristPlacesRepository() }
    factory { TouristPlacesViewModel(get()) }
}