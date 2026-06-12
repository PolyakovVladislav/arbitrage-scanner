package dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences

import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.PositionTypeData

data class PinnedExchangePairData(
    val id: Int,
    val token: String,
    val exchangeNameDataName1: ExchangeNameData,
    val positionTypeDataExchange1: PositionTypeData,
    val exchangeNameDataName2: ExchangeNameData,
    val positionTypeDataExchange2: PositionTypeData
)