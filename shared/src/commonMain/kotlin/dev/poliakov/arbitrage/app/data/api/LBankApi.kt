package dev.poliakov.arbitrage.app.data.api

import dev.poliakov.arbitrage.app.data.api.models.lbank.ContractInformationResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.FundingHistoryResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.InstrumentResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.KlineResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.LBankFuturesMarketDataResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.LBankOrderBookResponse
import kotlinx.coroutines.flow.Flow

interface LBankApi {

    /**
     * Get futures market data for all contracts.
     * Fetches real-time market information including prices, volumes, and other trading statistics.
     *
     * @return [LBankFuturesMarketDataResponse] containing market data for all futures contracts
     */
    fun getFuturesMarketData(): LBankFuturesMarketDataResponse

    /**
     * Get futures contract information.
     * Retrieves detailed information about available futures contracts including contract specifications.
     *
     * @return [ContractInformationResponse] containing contract details
     */
    fun getFuturesContractInformation(): ContractInformationResponse

    /**
     * Subscribe to real-time futures order book updates via WebSocket.
     * Returns a Flow that emits order book snapshots with bid and ask prices.
     *
     * @param symbol Trading pair symbol (e.g., `BTCUSDT`)
     * @param priceTick Minimum price movement unit for the contract
     * @param pingToCheckWebSocketInterval Interval in milliseconds to send ping messages to keep WebSocket alive
     * @return [Flow] of [LBankOrderBookResponse] emitting order book updates
     */
    fun getFutureAskBidTicker(
        symbol: String,
        priceTick: Double,
        pingToCheckWebSocketInterval: Long
    ): Flow<LBankOrderBookResponse>

    /**
     * Get funding rate history data for a futures contract.
     * Retrieves historical funding rate records with pagination support.
     *
     * @param symbol Trading pair symbol (e.g., `BTCUSDT`)
     * @param productGroup Product group identifier (e.g., `SwapU`)
     * @param startTime Start timestamp in milliseconds
     * @param endTime End timestamp in milliseconds
     * @param pageSize Number of records per page (max 200)
     * @param pageNo Page number (1-based)
     * @return [FundingHistoryResponse] containing funding rate history
     */
    fun getFundingHistoryData(
        symbol: String,
        productGroup: String,
        startTime: Long,
        endTime: Long,
        pageSize: Int,
        pageNo: Int
    ): FundingHistoryResponse

    /**
     * Get K-line (candlestick) data for futures contracts.
     * Retrieves historical price data in candlestick format.
     *
     * **Important**: The `startDatetime` parameter represents the END of the data range, not the beginning.
     * For example, if you request data for December 10th, the API will return data UP TO December 10th.
     *
     * @param instrumentID Instrument ID (e.g., `BTCUSDT`)
     * @param startDatetime End time in Unix seconds (optional). This is the upper bound of the data range.
     * @param exchangeID Exchange ID
     * @param count Number of candles to retrieve (max 1000, optional)
     * @param type Time interval: `1m`, `5m`, `15m`, `1h`, `4h`, `1d`
     * @return [KlineResponse] containing candlestick data
     */
    fun getKLines(
        instrumentID: String,
        startDatetime: Long?,
        exchangeID: String,
        count: Int?,
        type: String
    ): KlineResponse

    /**
     * Get instrument details for a specific futures contract.
     * Retrieves detailed information about a specific futures instrument.
     *
     * @param instrumentID Instrument ID (e.g., `BTCUSDT`)
     * @return [InstrumentResponse] containing instrument details
     */
    fun getInstrument(instrumentID: String): InstrumentResponse
}


