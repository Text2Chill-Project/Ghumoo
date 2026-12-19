package org.kashi.ghumoo.di

import org.kashi.ghumoo.data.repository.SavedPlacesRepository
import org.kashi.ghumoo.data.repository.TouristPlacesRepository
import org.kashi.ghumoo.presentation.viewmodel.SavedPlacesViewModel
import org.kashi.ghumoo.presentation.viewmodel.TouristPlacesViewModel
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.koin.mp.KoinPlatform

val appModule = module {
    single { TouristPlacesRepository() }
    single { SavedPlacesRepository() }
    // Registered as ViewModels so they are retained across configuration changes (e.g. rotation).
    viewModel { TouristPlacesViewModel(get()) }
    viewModel { SavedPlacesViewModel(get()) }
}

/**
 * Starts Koin once per process. Safe to call every time the UI is (re)created:
 * an Activity recreated on rotation reuses the same container instead of building a new one.
 */
fun initKoin() {
    if (KoinPlatform.getKoinOrNull() == null) {
        startKoin { modules(appModule) }
    }
}
