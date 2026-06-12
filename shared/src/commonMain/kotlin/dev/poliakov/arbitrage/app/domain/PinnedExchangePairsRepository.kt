package dev.poliakov.arbitrage.app.domain

import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.app.domain.models.userPreferences.PinnedExchangePair
import kotlinx.coroutines.flow.Flow

interface PinnedExchangePairsRepository {

    val flow: Flow<List<PinnedExchangePair>>

    suspend fun addPinnedExchangePair(
        token: String,
        exchangeName1: ExchangeName,
        positionTypeExchange1: PositionType,
        exchangeName2: ExchangeName,
        positionTypeExchange2: PositionType
    )

    suspend fun removePinnedExchangePair(id: Int)
}