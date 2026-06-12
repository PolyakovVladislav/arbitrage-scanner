package dev.poliakov.arbitrage.app.di

import dev.poliakov.arbitrage.app.data.di.dataModule
import dev.poliakov.arbitrage.app.data.worker.di.workerModule
import dev.poliakov.arbitrage.app.domain.useCases.di.androidUseCaseModule
import dev.poliakov.arbitrage.notificationsApi.impl.di.notificationModule
import org.koin.core.module.Module

// Import shared modules - they are in the same package in shared module
// Since androidApp depends on shared, we can access them directly
// The modules are defined in:
// - shared/src/commonMain/.../app/di/SharedKoinModule.kt (sharedKoinModule)
// - shared/src/androidMain/.../app/di/AndroidDataKoinModule.kt (androidDataKoinModule)

/**
 * All Koin modules for the application
 */
val appKoinModules: List<Module> = listOf(
    appModule,
    sharedKoinModule,  // From shared/commonMain
    androidDataKoinModule,  // From shared/androidMain
    dataModule,
    workerModule,
    notificationModule,
    androidUseCaseModule,  // Android-specific use cases (e.g., IsDemoEnabledUseCase)
    viewModelModule
)
