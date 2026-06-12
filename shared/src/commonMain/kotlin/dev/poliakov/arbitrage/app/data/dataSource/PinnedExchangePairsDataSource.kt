package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.PositionTypeData
import dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences.PinnedExchangePairData
import kotlinx.coroutines.flow.Flow

interface PinnedExchangePairsDataSource {

    val flow: Flow<List<PinnedExchangePairData>>
    suspend fun addPinnedExchangePair(
        token: String,
        exchangeNameDataName1: ExchangeNameData,
        positionTypeDataExchange1: PositionTypeData,
        exchangeNameDataName2: ExchangeNameData,
        positionTypeDataExchange2: PositionTypeData
    )

    suspend fun removePinnedExchangePair(id: Int)
}


