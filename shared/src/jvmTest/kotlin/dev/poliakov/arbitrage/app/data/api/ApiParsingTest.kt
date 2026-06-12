package dev.poliakov.arbitrage.app.data.api

import dev.poliakov.arbitrage.app.data.api.models.okx.OkxCandleResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxEnvelope
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxFundingRateHistoryResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxOrderBookResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxStatusEnvelope
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxTickerResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxWsMessage
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ApiParsingTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `okx envelope decodes tickers in one pass`() {
        val body = """
            {"code":"0","msg":"","data":[
              {"instId":"BTC-USDT-SWAP","last":"95000.1","askPx":"95000.5","bidPx":"94999.5","volCcy24h":"1234.5","extraKey":"ignored"}
            ]}
        """.trimIndent()

        val envelope = json.decodeFromString<OkxEnvelope<OkxTickerResponse>>(body)

        assertEquals("0", envelope.code)
        val ticker = envelope.data.single()
        assertEquals("BTC-USDT-SWAP", ticker.instId)
        assertEquals(95000.1, ticker.last)
        assertEquals(95000.5, ticker.askPx)
        assertEquals(94999.5, ticker.bidPx)
        assertEquals(1234.5, ticker.volCcy24h)
    }

    @Test
    fun `okx status envelope skips the data payload`() {
        val body = """{"code":"51001","msg":"Instrument does not exist","data":[{"anything":1}]}"""

        val status = json.decodeFromString<OkxStatusEnvelope>(body)

        assertEquals("51001", status.code)
        assertEquals("Instrument does not exist", status.msg)
    }

    @Test
    fun `okx funding history decodes quoted numbers into typed fields`() {
        val body = """
            {"code":"0","msg":"","data":[
              {"fundingRate":"0.0001","fundingTime":"1700000000000","realizedRate":"0.00009"}
            ]}
        """.trimIndent()

        val entry =
            json.decodeFromString<OkxEnvelope<OkxFundingRateHistoryResponse>>(body).data.single()

        assertEquals(0.0001f, entry.fundingRate)
        assertEquals(1700000000000L, entry.fundingTime)
    }

    @Test
    fun `okx candles decode from positional arrays`() {
        val body = """
            {"code":"0","msg":"","data":[
              ["1700000000000","95000.1","95500.0","94000.0","95200.0","10","20","30","1"]
            ]}
        """.trimIndent()

        val candle = json.decodeFromString<OkxEnvelope<OkxCandleResponse>>(body).data.single()

        assertEquals(1700000000000L, candle.ts)
        assertEquals("95000.1", candle.open)
    }

    @Test
    fun `okx order book decodes nested level arrays into doubles`() {
        val body = """
            {"code":"0","msg":"","data":[
              {"asks":[["95001.0","3","0","1"],["95002.0","1","0","2"]],
               "bids":[["94999.0","5","0","3"]],
               "ts":"1700000000000"}
            ]}
        """.trimIndent()

        val book = json.decodeFromString<OkxEnvelope<OkxOrderBookResponse>>(body).data.single()

        assertEquals(1700000000000L, book.ts)
        assertEquals(2, book.asks.size)
        assertEquals(95001.0, book.asks[0].price)
        assertEquals(3.0, book.asks[0].size)
        assertEquals(94999.0, book.bids.single().price)
    }

    @Test
    fun `okx websocket frames separate events from book updates`() {
        val event = """{"event":"subscribe","arg":{"channel":"books5","instId":"BTC-USDT-SWAP"}}"""
        val update = """
            {"arg":{"channel":"books5"},"data":[
              {"asks":[["1.5","2","0","1"]],"bids":[["1.4","3","0","1"]],"ts":"1700000000000"}
            ]}
        """.trimIndent()

        assertEquals("subscribe", json.decodeFromString<OkxWsMessage>(event).event)
        assertTrue(json.decodeFromString<OkxWsMessage>(event).data.isEmpty())

        val book = json.decodeFromString<OkxWsMessage>(update)
        assertNull(book.event)
        assertEquals(1.5, book.data.single().asks.single().price)
    }

    @Test
    fun `nullable serializers yield null for unparseable and explicit null`() {
        val unparseable =
            """{"code":"0","msg":"","data":[{"instId":"X-USDT-SWAP","last":"","askPx":"n/a"}]}"""
        val explicitNull =
            """{"code":"0","msg":"","data":[{"instId":"X-USDT-SWAP","last":null,"askPx":"1.0"}]}"""

        val fromUnparseable =
            json.decodeFromString<OkxEnvelope<OkxTickerResponse>>(unparseable).data.single()
        assertNull(fromUnparseable.last)
        assertNull(fromUnparseable.askPx)
        assertNull(fromUnparseable.volCcy24h, "missing key should stay null")

        val fromNull =
            json.decodeFromString<OkxEnvelope<OkxTickerResponse>>(explicitNull).data.single()
        assertNull(fromNull.last)
        assertEquals(1.0, fromNull.askPx)
    }

    @Test
    fun `strict serializers still fail on unparseable input as the old toFloat did`() {
        val body = """{"code":"0","msg":"","data":[{"fundingRate":"oops","fundingTime":"1"}]}"""

        val entry =
            json.decodeFromString<OkxEnvelope<OkxFundingRateHistoryResponse>>(body).data.single()
        assertNull(entry.fundingRate)

        assertFailsWith<NumberFormatException> {
            json.decodeFromString<StrictHolder>("""{"value":"oops"}""")
        }
    }

    @kotlinx.serialization.Serializable
    private data class StrictHolder(
        @kotlinx.serialization.Serializable(with = dev.poliakov.arbitrage.app.data.api.models.FloatAsString::class)
        val value: Float
    )
}
