package dev.poliakov.arbitrage.app.domain

import dev.poliakov.arbitrage.app.domain.models.DataResult

interface RemoteConfigRepository {
    suspend fun init(): DataResult<Boolean>
    fun getDemoEnabledList(): DataResult<Map<String, Boolean>>
}