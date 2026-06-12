package dev.poliakov.arbitrage.app.domain.useCases.remoteConfig

import dev.poliakov.arbitrage.app.domain.models.DataResult

/**
 * Contract for checking if demo mode is enabled.
 * Android: uses RemoteConfig/Firebase. Desktop: stub returns false.
 */
interface IsDemoEnabledUseCase {
    operator fun invoke(): DataResult<Boolean>
}
