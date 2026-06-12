package dev.poliakov.arbitrage.app.data.api

import dev.poliakov.arbitrage.app.data.api.models.okx.OkxApiResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxCandleResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxFundingRateHistoryResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxFundingRateResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxOrderBookResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxTickerResponse
import kotlinx.coroutines.flow.Flow

interface OkxApi {
    fun getTickers(instType: String = "SWAP"): OkxApiResponse<List<OkxTickerResponse>>

    fun getFundingRate(instId: String): OkxApiResponse<List<OkxFundingRateResponse>>

    fun getFundingRateHistory(
        instId: String,
        before: String? = null,
        after: String? = null,
        limit: Int? = null
    ): OkxApiResponse<List<OkxFundingRateHistoryResponse>>

    fun getCandles(
        instId: String,
        bar: String? = null,
        after: String? = null,
        before: String? = null,
        limit: Int? = null
    ): OkxApiResponse<List<OkxCandleResponse>>

    fun getHistoryCandles(
        instId: String,
        bar: String? = null,
        after: String? = null,
        before: String? = null,
        limit: Int? = null
    ): OkxApiResponse<List<OkxCandleResponse>>

    fun getOrderBook(
        instId: String,
        sz: Int? = null
    ): OkxApiResponse<OkxOrderBookResponse>

    fun getOrderBookFlow(
        instId: String,
        channel: String = "books5"
    ): Flow<OkxOrderBookResponse>
}
