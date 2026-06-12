package dev.poliakov.arbitrage.app.domain.useCases.remoteConfig

import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp

/**
 * Desktop stub for IsDemoEnabledUseCase.
 * Returns false (demo disabled) since RemoteConfig/Firebase is not available on desktop.
 */
class IsDemoEnabledUseCaseDesktop : IsDemoEnabledUseCase {
    override fun invoke(): DataResult<Boolean> =
        DataResult.Success(false, getCurrentTimestamp())
}
