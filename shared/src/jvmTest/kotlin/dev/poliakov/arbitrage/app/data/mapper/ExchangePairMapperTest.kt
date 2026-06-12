package dev.poliakov.arbitrage.app.data.mapper

import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.combineAllExchangePairs
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.createExchangePair
import dev.poliakov.arbitrage.app.domain.models.exchange.Exchange
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExchangePairMapperTest {

    private val now = 1_700_000_000_000L
    private val eightHours = 8 * 60 * 60 * 1000L

    private fun exchange(
        name: ExchangeName,
        token: String = "BTC",
        ask1: Double = Double.NaN,
        bid1: Double = Double.NaN,
        fundingFee: Float = Float.NaN,
        fundingClock: Long = Long.MIN_VALUE,
        fundingTimeRate: Long = Long.MIN_VALUE
    ) = Exchange(
        exchangeName = name,
        token = token,
        status = LoadStatus.SUCCESS,
        ask1 = ask1,
        ask1Status = LoadStatus.SUCCESS,
        bid1 = bid1,
        bid1Status = LoadStatus.SUCCESS,
        fundingFee = fundingFee,
        fundingFeeStatus = LoadStatus.SUCCESS,
        fundingClock = fundingClock,
        fundingClockStatus = LoadStatus.SUCCESS,
        fundingTimeRate = fundingTimeRate,
        fundingTimeRateStatus = LoadStatus.SUCCESS
    )

    @Test
    fun `spread comes from the short bid against the long ask`() {
        val pair = createExchangePair(
            exchangeShort = exchange(ExchangeName.Binance, bid1 = 101.0, ask1 = 100.0),
            exchangeLong = exchange(ExchangeName.Mexc, bid1 = 99.0, ask1 = 100.0)
        )

        assertEquals(0.01f, pair.spread, 1e-6f)
        assertEquals(LoadStatus.SUCCESS, pair.spreadStatus)
    }

    @Test
    fun `absent prices leave the spread as NaN and loading`() {
        val pair = createExchangePair(
            exchangeShort = exchange(ExchangeName.Binance, bid1 = Double.NaN),
            exchangeLong = exchange(ExchangeName.Mexc, ask1 = 100.0)
        )

        assertTrue(pair.spread.isNaN())
        assertEquals(LoadStatus.LOADING, pair.spreadStatus)
    }

    @Test
    fun `predicted 8h funding normalises both sides to an eight hour cycle`() {
        val pair = createExchangePair(
            exchangeShort = exchange(
                ExchangeName.Binance,
                fundingFee = 0.001f,
                fundingClock = now,
                fundingTimeRate = eightHours
            ),
            exchangeLong = exchange(
                ExchangeName.Mexc,
                fundingFee = 0.001f,
                fundingClock = now,
                fundingTimeRate = eightHours / 2
            )
        )

        // short pays 0.001 per 8h, long pays 0.001 per 4h -> 0.002 per 8h.
        assertEquals(-0.001f, pair.predictedFundingFee8h, 1e-6f)
        assertEquals(LoadStatus.SUCCESS, pair.predictedFundingFee8hStatus)
    }

    @Test
    fun `funding spread only counts the side settling in the same window`() {
        val aligned = createExchangePair(
            exchangeShort = exchange(
                ExchangeName.Binance,
                fundingFee = 0.003f,
                fundingClock = now,
                fundingTimeRate = eightHours
            ),
            exchangeLong = exchange(
                ExchangeName.Mexc,
                fundingFee = 0.001f,
                fundingClock = now + 1000,
                fundingTimeRate = eightHours
            )
        )
        assertEquals(0.002f, aligned.fundingFeeSpread, 1e-6f)

        val farApart = createExchangePair(
            exchangeShort = exchange(
                ExchangeName.Binance,
                fundingFee = 0.003f,
                fundingClock = now,
                fundingTimeRate = eightHours
            ),
            exchangeLong = exchange(
                ExchangeName.Mexc,
                fundingFee = 0.001f,
                fundingClock = now + 60_000,
                fundingTimeRate = eightHours
            )
        )
        // The long side settles outside the 5s window, so only the short fee counts.
        assertEquals(0.003f, farApart.fundingFeeSpread, 1e-6f)
    }

    @Test
    fun `missing funding inputs keep funding values NaN`() {
        val pair = createExchangePair(
            exchangeShort = exchange(ExchangeName.Binance, fundingFee = 0.001f),
            exchangeLong = exchange(ExchangeName.Mexc, fundingFee = 0.001f)
        )

        assertTrue(pair.fundingFeeSpread.isNaN())
        assertTrue(pair.predictedFundingFee8h.isNaN())
        assertEquals(LoadStatus.LOADING, pair.fundingFeeSpreadStatus)
    }

    @Test
    fun `combine builds both directions for every shared token and skips failed sources`() {
        fun snapshot(name: ExchangeName, tokens: List<String>, status: Byte = LoadStatus.SUCCESS) =
            ExchangesSnapshot(
                status,
                now,
                exchanges = tokens.map { exchange(name, token = it, bid1 = 100.0, ask1 = 100.0) }
            )

        val result = combineAllExchangePairs(
            lbankExchanges = snapshot(ExchangeName.LBank, emptyList(), LoadStatus.ERROR),
            mexcExchanges = snapshot(ExchangeName.Mexc, listOf("BTC", "ETH")),
            gateExchanges = snapshot(ExchangeName.Gate, listOf("BTC")),
            binanceExchanges = snapshot(ExchangeName.Binance, listOf("BTC", "ETH", "SOL")),
            bingxExchanges = snapshot(ExchangeName.Bingx, emptyList(), LoadStatus.ERROR),
            asterExchanges = snapshot(ExchangeName.Aster, emptyList(), LoadStatus.ERROR),
            okxExchanges = snapshot(ExchangeName.Okx, emptyList(), LoadStatus.ERROR)
        )

        assertEquals(LoadStatus.SUCCESS, result.status)
        // Mexc/Gate share BTC, Mexc/Binance share BTC+ETH, Gate/Binance share BTC -> 4 tokens, both directions.
        assertEquals(8, result.pairs.size)
        assertTrue(result.pairs.none { it.exchangeOne.exchangeName == ExchangeName.LBank })
    }
}
