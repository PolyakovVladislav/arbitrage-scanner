package dev.poliakov.arbitrage.app.data.api

import dev.poliakov.arbitrage.app.data.api.models.aster.ApiResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.DepthUpdateResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.ExchangeInformationResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.FundingHistoryRateResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.FundingRateInfoResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.KlineResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.MarkPriceResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.OrderBookResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.SymbolOrderBookTickerResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.Ticker24hResponse
import kotlinx.coroutines.flow.Flow

interface AsterApi {
    fun getExchangeInformation(): ApiResponse<ExchangeInformationResponse>

    fun getMarkPrices(symbol: String? = null): ApiResponse<List<MarkPriceResponse>>

    fun getSymbolOrderBookTickers(symbol: String? = null): ApiResponse<List<SymbolOrderBookTickerResponse>>

    fun get24hTicker(symbol: String? = null): ApiResponse<List<Ticker24hResponse>>

    fun getFundingInfo(symbol: String? = null): ApiResponse<List<FundingRateInfoResponse>>

    fun getFundingHistoryRate(
        symbol: String,
        startTime: Long? = null,
        endTime: Long? = null,
        limit: Int? = null
    ): ApiResponse<List<FundingHistoryRateResponse>>

    fun getKlines(
        symbol: String,
        interval: String,
        startTime: Long? = null,
        endTime: Long? = null,
        limit: Int? = null
    ): ApiResponse<List<KlineResponse>>

    fun getOrderBookDepth(
        symbol: String,
        limit: Int?
    ): ApiResponse<OrderBookResponse>

    fun getFuturesOrderBookFlow(
        symbol: String,
        level: Int,
        updateRateMs: Int
    ): Flow<DepthUpdateResponse>
}
