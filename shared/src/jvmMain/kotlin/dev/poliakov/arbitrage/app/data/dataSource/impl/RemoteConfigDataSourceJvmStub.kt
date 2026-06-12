package dev.poliakov.arbitrage.app.data.dataSource.impl

import dev.poliakov.arbitrage.app.data.dataSource.RemoteConfigDataSource

class RemoteConfigDataSourceJvmStub : RemoteConfigDataSource {
    override suspend fun initialize(): Boolean = false

    override fun getDemoEnabledList(): Map<String, Boolean> = emptyMap()

    override fun getLbankApiMistakes(): Map<String, String> = emptyMap()

    override fun getMexcApiMistakes(): Map<String, String> = emptyMap()
}
