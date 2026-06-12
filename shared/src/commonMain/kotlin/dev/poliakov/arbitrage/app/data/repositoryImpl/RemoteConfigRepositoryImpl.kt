package dev.poliakov.arbitrage.app.data.repositoryImpl

import dev.poliakov.arbitrage.app.data.dataSource.RemoteConfigDataSource
import dev.poliakov.arbitrage.app.domain.RemoteConfigRepository
import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.utils.executeSafeWithLogging

class RemoteConfigRepositoryImpl(
    private val remoteConfigDataSource: RemoteConfigDataSource
) : RemoteConfigRepository {

    private val tag = "RemoteConfigRepositoryImpl"

    override suspend fun init(): DataResult<Boolean> {
        return executeSafeWithLogging(tag = tag) {
            remoteConfigDataSource.initialize()
        }
    }

    override fun getDemoEnabledList(): DataResult<Map<String, Boolean>> {
        return executeSafeWithLogging(tag = tag) {
            remoteConfigDataSource.getDemoEnabledList()
        }
    }
}