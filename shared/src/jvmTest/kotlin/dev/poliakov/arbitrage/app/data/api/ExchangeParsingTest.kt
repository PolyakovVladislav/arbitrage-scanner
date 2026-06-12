package dev.poliakov.arbitrage.app.data.api

import dev.poliakov.arbitrage.app.data.api.models.binance.DepthUpdateResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.ExchangeInformationResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.FundingHistoryRateResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.MarkPriceResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.OrderBookResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.LBankFuturesMarketDataResponse
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExchangeParsingTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `slim exchange info reads the request weight limit and skips symbols`() {
        val body = """
            {
              "timezone":"UTC","serverTime":1700000000000,"futuresType":"U_MARGINED",
              "rateLimits":[
                {"rateLimitType":"REQUEST_WEIGHT","interval":"MINUTE","intervalNum":1,"limit":2400},
                {"rateLimitType":"ORDERS","interval":"MINUTE","intervalNum":1,"limit":1200}
              ],
              "assets":[{"asset":"USDT","marginAvailable":true,"autoAssetExchange":"-10000"}],
              "symbols":[
                {"symbol":"BTCUSDT","pair":"BTCUSDT","contractType":"PERPETUAL",
                 "filters":[{"filterType":"PRICE_FILTER","minPrice":"1","maxPrice":"2","tickSize":"0.1"}],
                 "orderTypes":["LIMIT","MARKET"]}
              ]
            }
        """.trimIndent()

        val parsed = json.decodeFromString<ExchangeInformationResponse>(body)

        val weightLimit = parsed.rateLimits
            .find { it.rateLimitType == ExchangeInformationResponse.REQUEST_WEIGHT }
            ?.limit

        assertEquals(2400, weightLimit)
    }

    @Test
    fun `binance depth update decodes nested price arrays into doubles`() {
        val body = """
            {"e":"depthUpdate","E":1700000000000,
             "b":[["94999.10","0.5"],["94998.00","1.25"]],
             "a":[["95001.20","2.0"]]}
        """.trimIndent()

        val update = json.decodeFromString<DepthUpdateResponse>(body)

        assertEquals(1700000000000L, update.eventTime)
        assertEquals(2, update.bids.size)
        assertEquals(94999.10, update.bids[0].price)
        assertEquals(0.5, update.bids[0].quantity)
        assertEquals(95001.20, update.asks.single().price)
        assertEquals(2.0, update.asks.single().quantity)
    }

    @Test
    fun `binance rest order book decodes nested price arrays`() {
        val body = """
            {"lastUpdateId":42,"E":1700000000000,"T":1700000000001,
             "bids":[["94999.10","0.5"]],"asks":[["95001.20","2.0"]]}
        """.trimIndent()

        val book = json.decodeFromString<OrderBookResponse>(body)

        assertEquals(42L, book.lastUpdateId)
        assertEquals(94999.10, book.bids.single().price)
        assertEquals(2.0, book.asks.single().quantity)
    }

    @Test
    fun `binance mark price and funding history decode quoted numbers`() {
        val markPrice = json.decodeFromString<MarkPriceResponse>(
            """{"symbol":"BTCUSDT","markPrice":"95000","lastFundingRate":"0.00012","nextFundingTime":1700000000000}"""
        )
        assertEquals(0.00012f, markPrice.lastFundingRate)
        assertEquals(1700000000000L, markPrice.nextFundingTime)

        val history = json.decodeFromString(
            ListSerializer(FundingHistoryRateResponse.serializer()),
            """[{"symbol":"BTCUSDT","fundingTime":1700000000000,"fundingRate":"-0.00005"}]"""
        )
        assertEquals(-0.00005f, history.single().fundingRate)
    }

    @Test
    fun `lbank market data keeps tolerant parsing for optional numbers`() {
        val body = """
            {"success":true,"msg":"ok","data":[
              {"symbol":"BTCUSDT","turnover":"1234.5","positionFeeTime":8,
               "lastPrice":"95000.0","nextFeeTime":1700000000000,"fundingRate":"0.0001"},
              {"symbol":"BADUSDT","turnover":"","positionFeeTime":8,
               "nextFeeTime":1700000000000,"fundingRate":null}
            ]}
        """.trimIndent()

        val parsed = json.decodeFromString<LBankFuturesMarketDataResponse>(body)

        val good = parsed.data[0]
        assertEquals(1234.5, good.turnover)
        assertEquals(95000.0, good.lastPrice)
        assertEquals(0.0001f, good.fundingRate)

        val bad = parsed.data[1]
        assertNull(bad.turnover)
        assertNull(bad.lastPrice)
        assertNull(bad.fundingRate)
    }
}
