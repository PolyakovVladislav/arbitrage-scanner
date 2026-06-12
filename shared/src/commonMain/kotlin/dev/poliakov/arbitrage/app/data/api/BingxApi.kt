package dev.poliakov.arbitrage.app.data.api

import dev.poliakov.arbitrage.app.data.api.models.bingx.ApiResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxContractResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxDepthUpdateResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxFundingRateResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxKlinesResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxLeverageResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxPremiumIndexResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxTickerResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxTradingRulesResponse
import kotlinx.coroutines.flow.Flow

interface BingxApi {

    /**
     * Get list of futures contracts.
     * Retrieves all available futures contracts with their specifications.
     *
     * @return [ApiResponse] containing list of [BingxContractResponse.BingxContractData] with contract information
     */
    fun getContracts(): ApiResponse<List<BingxContractResponse.BingxContractData>>

    /**
     * Get 24-hour ticker statistics for all futures contracts.
     * Retrieves price change statistics for all trading pairs in the last 24 hours.
     *
     * @return [ApiResponse] containing list of [BingxTickerResponse.BingxTickerData] with ticker data
     */
    fun getTickers(): ApiResponse<List<BingxTickerResponse.BingxTickerData>>

    /**
     * Get premium index for futures contracts.
     * Retrieves the premium index which indicates the price difference between futures and spot markets.
     *
     * @return [ApiResponse] containing list of [BingxPremiumIndexResponse.BingxPremiumIndexData] with premium index data
     */
    fun getPremiumIndex(): ApiResponse<List<BingxPremiumIndexResponse.BingxPremiumIndexData>>

    /**
     * Get trading rules for a futures contract.
     * Retrieves trading rules including minimum order size, price precision, and other trading parameters.
     *
     * @param symbol Trading pair symbol (e.g., `BTC-USDT`)
     * @param timestamp Current timestamp in milliseconds
     * @return [ApiResponse] containing [BingxTradingRulesResponse.BingxTradingRulesData] with trading rules
     */
    fun getTradingRules(
        symbol: String,
        timestamp: Long
    ): ApiResponse<BingxTradingRulesResponse.BingxTradingRulesData>

    /**
     * Get funding rate history for a futures contract.
     * Retrieves historical funding rate records within the specified time range.
     * When startTime, endTime and limit are null, returns the most recent records.
     *
     * @param symbol Trading pair symbol (e.g., `BTC-USDT`)
     * @param startTime Start timestamp in milliseconds (optional)
     * @param endTime End timestamp in milliseconds (optional)
     * @param limit Number of records to return (optional)
     * @return [ApiResponse] containing list of [BingxFundingRateResponse.BingxFundingRateData] with funding rate history
     */
    fun getFundingRates(
        symbol: String,
        startTime: Long? = null,
        endTime: Long? = null,
        limit: Int? = null
    ): ApiResponse<List<BingxFundingRateResponse.BingxFundingRateData>>

    /**
     * Get K-line (candlestick) data for futures contracts.
     * Retrieves historical price data in candlestick format.
     *
     * @param symbol Trading pair symbol (e.g., `BTC-USDT`)
     * @param interval Time interval: `1m`, `5m`, `15m`, `30m`, `1h`, `4h`, `1d`, `1w`, `1M`
     * @param startTime Start timestamp in milliseconds (optional). This is the lower bound of the data range.
     * @param endTime End timestamp in milliseconds (optional). This is the upper bound of the data range.
     * @param limit Number of candles to return (optional, max 1440)
     * @return [ApiResponse] containing list of [BingxKlinesResponse.BingxKlineData] with candlestick data
     */
    fun getKlines(
        symbol: String,
        interval: String,
        startTime: Long? = null,
        endTime: Long? = null,
        limit: Int? = null
    ): ApiResponse<List<BingxKlinesResponse.BingxKlineData>>

    /**
     * Subscribe to real-time futures order book updates via WebSocket.
     * Returns a Flow that emits order book depth updates.
     *
     * @param symbol Trading pair symbol (e.g., `BTC-USDT`)
     * @param limit Depth limit (number of price levels)
     * @param interval Update interval in milliseconds
     * @return [Flow] of [BingxDepthUpdateResponse] emitting order book depth updates
     */
    fun getFuturesOrderBookFlow(
        symbol: String,
        limit: Int,
        interval: Int
    ): Flow<BingxDepthUpdateResponse>

    /**
     * Get leverage and trading limits for a futures contract.
     * Retrieves current leverage settings and trading limits (requires API authentication).
     *
     * @param symbol Trading pair symbol (e.g., `BTC-USDT`)
     * @param timestamp Current timestamp in milliseconds
     * @param recvWindow Receive window in milliseconds (optional, max 60000)
     * @return [ApiResponse] containing [BingxLeverageResponse.LeverageData] with leverage and limits information
     */
    fun getLeverageAndLimits(
        symbol: String,
        apiPublicKey: String,
        apiSecretKey: String,
        timestamp: Long = System.currentTimeMillis(),
        recvWindow: Long? = null
    ): ApiResponse<BingxLeverageResponse.LeverageData>
}


