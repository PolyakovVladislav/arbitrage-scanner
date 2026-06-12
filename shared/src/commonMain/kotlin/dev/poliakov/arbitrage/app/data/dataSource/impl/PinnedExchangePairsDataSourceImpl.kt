package dev.poliakov.arbitrage.app.data.dataSource.impl

import dev.poliakov.arbitrage.app.data.dataBase.dao.PinnedExchangePairsDao
import dev.poliakov.arbitrage.app.data.dataBase.entities.PinnedExchangePairEntity
import dev.poliakov.arbitrage.app.data.dataSource.PinnedExchangePairsDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.PositionTypeData
import dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences.PinnedExchangePairData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class PinnedExchangePairsDataSourceImpl(
    private val dao: PinnedExchangePairsDao
) : PinnedExchangePairsDataSource {

    override val flow: Flow<List<PinnedExchangePairData>>
        get() = dao
            .getAllFlow()
            .map { entities ->
                entities.map { entity ->
                    PinnedExchangePairData(
                        id = entity.id,
                        token = entity.token,
                        exchangeNameDataName1 = ExchangeNameData.valueOf(entity.exchangeName1),
                        positionTypeDataExchange1 = PositionTypeData.valueOf(entity.positionTypeExchange1),
                        exchangeNameDataName2 = ExchangeNameData.valueOf(entity.exchangeName2),
                        positionTypeDataExchange2 = PositionTypeData.valueOf(entity.positionTypeExchange2),
                    )
                }
            }.flowOn(Dispatchers.IO)

    override suspend fun addPinnedExchangePair(
        token: String,
        exchangeNameDataName1: ExchangeNameData,
        positionTypeDataExchange1: PositionTypeData,
        exchangeNameDataName2: ExchangeNameData,
        positionTypeDataExchange2: PositionTypeData
    ) {
        withContext(Dispatchers.IO) {
            dao.insert(
                PinnedExchangePairEntity(
                    token = token,
                    exchangeName1 = exchangeNameDataName1.name,
                    positionTypeExchange1 = positionTypeDataExchange1.name,
                    exchangeName2 = exchangeNameDataName2.name,
                    positionTypeExchange2 = positionTypeDataExchange2.name
                )
            )
        }
    }

    override suspend fun removePinnedExchangePair(id: Int) {
        withContext(Dispatchers.IO) {
            dao.deleteById(id)
        }
    }
}