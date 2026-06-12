package dev.poliakov.arbitrage.app.domain.useCases

import dev.poliakov.arbitrage.app.domain.UserPreferencesRepository

class UpdateBingxApiCredentialsUseCase(
    private val userPreferencesRepository: UserPreferencesRepository
) {
    suspend operator fun invoke(publicKey: String, secretKey: String) {
        userPreferencesRepository.updateBingxApiCredentials(
            publicKey = publicKey,
            secretKey = secretKey
        )
    }
}
