package dev.poliakov.arbitrage.app.data.api

import dev.poliakov.arbitrage.app.data.api.models.binance.ApiResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.DepthUpdateResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.ExchangeInformationResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.FundingHistoryRateResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.FundingRateInfoResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.KlineResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.MarkPriceResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.OrderBookResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.SymbolOrderBookTickerResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.Ticker24hResponse
import kotlinx.coroutines.flow.Flow


interface BinanceApi {

    /**
     * Get exchange information.
     * Retrieves exchange trading rules and symbol information for futures contracts.
     *
     * @return [ApiResponse] containing [ExchangeInformationResponse] with exchange and symbol details
     */
    fun getExchangeInformation(): ApiResponse<ExchangeInformationResponse>

    /**
     * Get mark price and funding rate for futures contracts.
     * Retrieves the mark price and funding rate for a specific symbol or all symbols.
     *
     * @param symbol Trading pair symbol (e.g., `BTCUSDT`). If null, returns data for all symbols.
     * @return [ApiResponse] containing list of [MarkPriceResponse] with mark price and funding rate
     */
    fun getMarkPrices(symbol: String? = null): ApiResponse<List<MarkPriceResponse>>

    /**
     * Get best bid/ask price and quantity for futures contracts.
     * Retrieves the best bid and ask prices along with quantities for a specific symbol or all symbols.
     *
     * @param symbol Trading pair symbol (e.g., `BTCUSDT`). If null, returns data for all symbols.
     * @return [ApiResponse] containing list of [SymbolOrderBookTickerResponse] with best bid/ask data
     */
    fun getSymbolOrderBookTickers(symbol: String? = null): ApiResponse<List<SymbolOrderBookTickerResponse>>

    /**
     * Get 24-hour ticker price change statistics for futures contracts.
     * Retrieves 24-hour price change statistics for a specific symbol or all symbols.
     *
     * @param symbol Trading pair symbol (e.g., `BTCUSDT`). If null, returns data for all symbols.
     * @return [ApiResponse] containing list of [Ticker24hResponse] with 24-hour statistics
     */
    fun get24hTicker(symbol: String? = null): ApiResponse<List<Ticker24hResponse>>

    /**
     * Get current funding rate information for all futures contracts.
     * Retrieves the latest funding rate information for all trading pairs.
     *
     * @return [ApiResponse] containing list of [FundingRateInfoResponse] with funding rate data
     */
    fun getFundingInfo(): ApiResponse<List<FundingRateInfoResponse>>

    /**
     * Get funding rate history for a futures contract.
     * Retrieves historical funding rate records for the specified symbol.
     *
     * @param symbol Trading pair symbol (e.g., `BTCUSDT`)
     * @param startTime Start timestamp in milliseconds (optional)
     * @param endTime End timestamp in milliseconds (optional)
     * @param limit Number of records to return (max 1000, optional)
     * @return [ApiResponse] containing list of [FundingHistoryRateResponse] with funding rate history
     */
    fun getFundingHistoryRate(
        symbol: String,
        startTime: Long? = null,
        endTime: Long? = null,
        limit: Int? = null
    ): ApiResponse<List<FundingHistoryRateResponse>>

    /**
     * Get K-line (candlestick) data for futures contracts.
     * Retrieves historical price data in candlestick format.
     *
     * @param symbol Trading pair symbol (e.g., `BTCUSDT`)
     * @param interval Time interval: `1m`, `3m`, `5m`, `15m`, `30m`, `1h`, `2h`, `4h`, `6h`, `8h`, `12h`, `1d`, `3d`, `1w`, `1M`
     * @param startTime Start timestamp in milliseconds (optional)
     * @param endTime End timestamp in milliseconds (optional)
     * @param limit Number of candles to return (max 1500, optional)
     * @return [ApiResponse] containing list of [KlineResponse] with candlestick data
     */
    fun getKlines(
        symbol: String,
        interval: String,
        startTime: Long? = null,
        endTime: Long? = null,
        limit: Int? = null
    ): ApiResponse<List<KlineResponse>>

    /**
     * Get order book depth for a futures contract.
     * Retrieves the current order book with bid and ask prices and quantities.
     *
     * @param symbol Trading pair symbol (e.g., `BTCUSDT`)
     * @param limit Number of price levels to return (optional, valid values: 5, 10, 20, 50, 100, 500, 1000)
     * @return [ApiResponse] containing [OrderBookResponse] with order book data
     */
    fun getOrderBookDepth(
        symbol: String,
        limit: Int?
    ): ApiResponse<OrderBookResponse>

    /**
     * Subscribe to real-time futures order book updates via WebSocket.
     * Returns a Flow that emits order book depth updates.
     *
     * @param symbol Trading pair symbol (e.g., `BTCUSDT`)
     * @param level Depth limit (number of price levels): valid values are 5, 10, 20
     * @param updateRateMs Update interval in milliseconds. Only 100, 250, 500 are available
     * @return [Flow] of [DepthUpdateResponse] emitting order book depth updates
     */
    fun getFuturesOrderBookFlow(
        symbol: String,
        level: Int,
        updateRateMs: Int
    ): Flow<DepthUpdateResponse>
}