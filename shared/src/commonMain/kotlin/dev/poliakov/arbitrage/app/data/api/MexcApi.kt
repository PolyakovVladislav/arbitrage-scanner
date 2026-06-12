package dev.poliakov.arbitrage.app.data.api

import dev.poliakov.arbitrage.app.data.api.models.mexc.KlineResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcContractListResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcFundingHistoryResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcFundingRateResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcSupportedCurrenciesResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcTickersResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.OrderBookResponse
import kotlinx.coroutines.flow.Flow

interface MexcApi {

    /**
     * Get list of supported currencies for futures trading.
     * Retrieves all available base currencies that can be traded as futures contracts.
     *
     * @return [MexcSupportedCurrenciesResponse] containing list of supported currencies
     */
    fun getAvailableTokens(): MexcSupportedCurrenciesResponse

    /**
     * Get futures contract information.
     * Retrieves detailed information about all available futures contracts including contract specifications.
     *
     * @return [MexcContractListResponse] containing contract details
     */
    fun getContractInformation(): MexcContractListResponse

    /**
     * Subscribe to real-time futures order book updates via WebSocket.
     * Returns a Flow that emits order book snapshots with bid and ask prices.
     *
     * @param contract Contract symbol (e.g., `BTC_USDT`)
     * @param limit Number of price levels to include in the order book
     * @param pingToCheckWebSocketInterval Interval in milliseconds to send ping messages to keep WebSocket alive
     * @return [Flow] of [OrderBookResponse] emitting order book updates
     */
    fun getFuturesOrderBookTicker(
        contract: String,
        limit: Int,
        pingToCheckWebSocketInterval: Long
    ): Flow<OrderBookResponse>

    /**
     * Get 24-hour ticker statistics for all futures contracts.
     * Retrieves price change statistics for all trading pairs in the last 24 hours.
     *
     * @return [MexcTickersResponse] containing ticker data for all contracts
     */
    fun getTickers(): MexcTickersResponse

    /**
     * Get current funding rate for a specific futures contract.
     * Retrieves the latest funding rate information for the specified symbol.
     *
     * @param symbol Trading pair symbol (e.g., `BTC_USDT`)
     * @return [MexcFundingRateResponse] containing current funding rate
     */
    fun getFundingRates(symbol: String): MexcFundingRateResponse

    /**
     * Get K-line (candlestick) data for futures contracts.
     * Retrieves historical price data in candlestick format.
     *
     * @param symbol Contract symbol (e.g., `BTC_USDT`)
     * @param interval Time interval: `Min1`, `Min5`, `Min15`, `Min30`, `Min60`, `Hour4`, `Hour8`, `Day1`, `Week1`, `Month1`
     * @param start Start timestamp in milliseconds (optional)
     * @param end End timestamp in milliseconds (optional)
     * @return [KlineResponse] containing candlestick data
     */
    fun getKLines(
        symbol: String,
        interval: String,
        start: Long? = null,
        end: Long? = null
    ): KlineResponse

    /**
     * Get funding rate history data for a futures contract.
     * Retrieves historical funding rate records with pagination support.
     *
     * @param symbol Trading pair symbol (e.g., `BTC_USDT`)
     * @param pageNum Page number (1-based)
     * @param pageSize Number of records per page
     * @return [MexcFundingHistoryResponse] containing funding rate history
     */
    fun getFundingHistoryData(
        symbol: String,
        pageNum: Int,
        pageSize: Int
    ): MexcFundingHistoryResponse
}


