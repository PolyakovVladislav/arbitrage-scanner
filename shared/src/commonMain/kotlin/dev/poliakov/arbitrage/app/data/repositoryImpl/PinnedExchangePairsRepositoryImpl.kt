package dev.poliakov.arbitrage.app.data.repositoryImpl

import dev.poliakov.arbitrage.app.data.dataSource.PinnedExchangePairsDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.PositionTypeData
import dev.poliakov.arbitrage.app.domain.PinnedExchangePairsRepository
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.app.domain.models.userPreferences.PinnedExchangePair
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PinnedExchangePairsRepositoryImpl(
    private val dataSource: PinnedExchangePairsDataSource
) : PinnedExchangePairsRepository {

    override val flow: Flow<List<PinnedExchangePair>>
        get() = dataSource
            .flow
            .map { entities ->
                entities.map { entity ->
                    PinnedExchangePair(
                        id = entity.id,
                        token = entity.token,
                        exchangeName1 = ExchangeName.valueOf(entity.exchangeNameDataName1.name),
                        positionTypeExchange1 = PositionType.valueOf(entity.positionTypeDataExchange1.name),
                        exchangeName2 = ExchangeName.valueOf(entity.exchangeNameDataName2.name),
                        positionTypeExchange2 = PositionType.valueOf(entity.positionTypeDataExchange2.name),
                    )
                }
            }

    override suspend fun addPinnedExchangePair(
        token: String,
        exchangeName1: ExchangeName,
        positionTypeExchange1: PositionType,
        exchangeName2: ExchangeName,
        positionTypeExchange2: PositionType
    ) {
        dataSource.addPinnedExchangePair(
            token = token,
            exchangeNameDataName1 = ExchangeNameData.valueOf(exchangeName1.name),
            positionTypeDataExchange1 = PositionTypeData.valueOf(positionTypeExchange1.name),
            exchangeNameDataName2 = ExchangeNameData.valueOf(exchangeName2.name),
            positionTypeDataExchange2 = PositionTypeData.valueOf(positionTypeExchange2.name)
        )
    }

    override suspend fun removePinnedExchangePair(id: Int) {
        dataSource.removePinnedExchangePair(id)
    }
}