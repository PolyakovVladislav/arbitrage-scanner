package dev.poliakov.arbitrage.app.data.api

import dev.poliakov.arbitrage.app.data.api.models.gate.OrderBookResponse
import io.gate.gateapi.ApiResponse
import io.gate.gateapi.models.Contract
import io.gate.gateapi.models.FundingRateRecord
import io.gate.gateapi.models.FuturesCandlestick
import io.gate.gateapi.models.FuturesTicker
import kotlinx.coroutines.flow.Flow

interface GateApi {

    /**
     * Get list of futures contracts.
     * Retrieves all available futures contracts for the specified settlement currency.
     *
     * @param settle Settlement currency (e.g., `usdt`). Pass in lowercase.
     * @param limit Maximum number of contracts to return (max 100, optional)
     * @param offset Number of contracts to skip for pagination (optional)
     * @return List of [Contract] objects containing contract information
     */
    fun getFuturesContractsData(settle: String, limit: Int?, offset: Int?): List<Contract>

    /**
     * Get 24-hour ticker statistics for all futures contracts.
     * Retrieves price change statistics for all trading pairs in the last 24 hours.
     *
     * @param settle Settlement currency (e.g., `usdt`). Pass in lowercase.
     * @return List of [FuturesTicker] containing ticker data for all contracts
     */
    fun getTickerData(settle: String): List<FuturesTicker>

    /**
     * Get K-line (candlestick) data for futures contracts.
     * Retrieves historical price data in candlestick format.
     *
     * @param settle Settlement currency (e.g., `usdt`). Pass in lowercase.
     * @param contract Futures contract symbol (e.g., `BTC_USDT`). Pass in uppercase. For mark or index price, prefix with `mark_` or `index_`.
     * @param interval Time interval: `1m`, `5m`, `15m`, `30m`, `1h`, `4h`, `8h`, `1d`, `7d`, `1w`
     * @param limit Maximum number of recent data points to return (max 1000). Conflicts with start and end parameters.
     * @param start Start timestamp in Unix seconds (optional). Must be paired with `end`, and `limit` cannot be used.
     * @param end End timestamp in Unix seconds (optional). Must be paired with `start`, and `limit` cannot be used.
     * @return [ApiResponse] containing list of [FuturesCandlestick] data
     */
    fun getKLineData(
        settle: String,
        contract: String,
        interval: String,
        limit: Int? = null,
        start: Long? = null,
        end: Long? = null
    ): ApiResponse<List<FuturesCandlestick>>

    /**
     * Subscribe to real-time futures order book updates via WebSocket.
     * Returns a Flow that emits order book snapshots with bid and ask prices.
     *
     * @param settle Settlement currency (e.g., `usdt`). Pass in lowercase.
     * @param contract Futures contract symbol (e.g., `BTC_USDT`). Pass in uppercase.
     * @param level Depth limit (number of price levels): allowed values are 1, 5, 10, 20, 50, 100
     * @param interval Update interval in milliseconds (e.g., 0 for on-change updates, or 100 for updates every 100ms)
     * @return [Flow] of [OrderBookResponse] emitting order book updates
     */
    fun getFuturesAskBidTicker(
        settle: String,
        contract: String,
        level: Int,
        interval: Int
    ): Flow<OrderBookResponse>

    /**
     * Get funding rate history data for a futures contract.
     * Retrieves historical funding rate records. Returns last month only if `from` and `to` are not provided.
     *
     * @param settle Settlement currency (e.g., `usdt`). Pass in lowercase.
     * @param contract Futures contract symbol (e.g., `BTC_USDT`). Pass in uppercase.
     * @param limit Maximum number of records to return (max 1000, optional)
     * @param from Start timestamp in Unix seconds (optional)
     * @param to End timestamp in Unix seconds (optional)
     * @return List of [FundingRateRecord] containing funding rate history
     */
    fun getFuturesFundingRateHistoryData(
        settle: String,
        contract: String,
        limit: Int?,
        from: Long?,
        to: Long?
    ): List<FundingRateRecord>
}


