package dev.poliakov.arbitrage.app.domain.useCases

import dev.poliakov.arbitrage.app.domain.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class BingxApiCredentialsFlowUseCase(
    private val userPreferencesRepository: UserPreferencesRepository
) {
    operator fun invoke(): Flow<Pair<String, String>> {
        return userPreferencesRepository
            .userPreferencesFlow
            .map { preferences ->
                preferences.bingxApiPublicKey to preferences.bingxApiSecretKey
            }
            .distinctUntilChanged()
    }
}
