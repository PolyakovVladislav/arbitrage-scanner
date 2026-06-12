package dev.poliakov.arbitrage.app.domain.useCases.remoteConfig

import dev.poliakov.arbitrage.app.domain.RemoteConfigRepository

class InitializeRemoteConfigUseCase(
    private val remoteConfigRepository: RemoteConfigRepository
) {

    suspend operator fun invoke() {
        remoteConfigRepository.init()
    }
}
