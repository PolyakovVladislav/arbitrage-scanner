package dev.poliakov.arbitrage.app.domain.useCases.remoteConfig

import dev.poliakov.arbitrage.BuildConfig
import dev.poliakov.arbitrage.app.domain.RemoteConfigRepository
import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.log.logError

class IsDemoEnabledUseCaseImpl(
    private val remoteConfigRepository: RemoteConfigRepository
) : IsDemoEnabledUseCase {

    private val tag = "IsDemoEnabledUseCase"

    override operator fun invoke(): DataResult<Boolean> {
        if (BuildConfig.DEBUG) {
            logDebug(tag) { "Debug build detected, returning true" }
            return DataResult.Success(true, getCurrentTimestamp())
        }

        val map = remoteConfigRepository.getDemoEnabledList()
        logDebug(tag) { "is_demo_enabled:$map" }
        return if (map.isException) {
            logError(tag, map.extractException())
            DataResult.Error(
                map.extractException()
            )
        } else {
            val isDemoEnabled = map
                .getOrNull()
                ?.get(BuildConfig.VERSION_NAME)
            if (isDemoEnabled != null) {
                DataResult.Success(isDemoEnabled, getCurrentTimestamp())
            } else {
                val exception = Exception("Version not found")
                logError(tag, exception)
                DataResult.Error(
                    exception
                )
            }
        }
    }
}


