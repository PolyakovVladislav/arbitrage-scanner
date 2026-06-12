package dev.poliakov.arbitrage.app.data.mapper

import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.convertToFundingPeriodHistoryBatch
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.Period
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class FundingHistoryMapperTest {

    private val now = 1_700_000_000_000L
    private val eightHours = Period.EIGHT_HOURS.timeMillis

    private fun history(
        items: List<FundingHistory.Funding>,
        earliestSettleTimeSeen: Long? = items.minOfOrNull { it.settleTime },
        isEarliestSettleTimeInitial: Boolean = true,
        updateTimestamp: Long = now
    ) = FundingHistory(
        id = 0,
        token = "BTC",
        exchangeName = ExchangeName.Binance,
        list = items,
        updateTimestamp = updateTimestamp,
        earliestSettleTimeSeen = earliestSettleTimeSeen,
        isEarliestSettleTimeInitial = isEarliestSettleTimeInitial
    )

    /** Descending by settle time, spaced exactly one cycle apart — the "no gaps" shape. */
    private fun contiguousItems(count: Int, rate: Float = 0.001f): List<FundingHistory.Funding> =
        (0 until count).map { index ->
            FundingHistory.Funding(
                cycle = eightHours,
                rate = rate,
                settleTime = now - index * eightHours
            )
        }

    @Test
    fun `null history reports every window as loading`() {
        val batch = convertToFundingPeriodHistoryBatch(null, now)

        assertNull(batch.fundingFee12h)
        assertNull(batch.fundingFee14d)
        assertEquals(LoadStatus.LOADING, batch.fundingFee12hStatus)
        assertEquals(LoadStatus.LOADING, batch.fundingFee14dStatus)
    }

    @Test
    fun `contiguous history sums rates per window without reporting a gap`() {
        val batch = convertToFundingPeriodHistoryBatch(history(contiguousItems(count = 42)), now)

        val twelveHour = assertNotNull(batch.fundingFee12h)
        assertEquals(LoadStatus.SUCCESS, batch.fundingFee12hStatus)
        // 12h window holds the settlements at now and now-8h.
        assertEquals(0.002f, twelveHour.fundingFeeSum, 1e-6f)

        val twentyFourHour = assertNotNull(batch.fundingFee24h)
        assertEquals(LoadStatus.SUCCESS, batch.fundingFee24hStatus)
        assertEquals(0.004f, twentyFourHour.fundingFeeSum, 1e-6f)
    }

    @Test
    fun `a missing settlement in the middle degrades the window to loading`() {
        val withGap = contiguousItems(count = 42).toMutableList().apply { removeAt(2) }

        val batch = convertToFundingPeriodHistoryBatch(history(withGap), now)

        assertEquals(LoadStatus.LOADING, batch.fundingFee24hStatus)
    }

    @Test
    fun `the first item of a window never counts as a gap on its own`() {
        val single = listOf(
            FundingHistory.Funding(cycle = eightHours, rate = 0.001f, settleTime = now)
        )

        val batch = convertToFundingPeriodHistoryBatch(history(single), now)

        val twelveHour = assertNotNull(batch.fundingFee12h)
        assertEquals(0.001f, twelveHour.fundingFeeSum, 1e-6f)
        assertEquals(LoadStatus.SUCCESS, batch.fundingFee12hStatus)
    }

    @Test
    fun `a window with no settlements at all resolves by what the history knows`() {
        // Everything is older than three days, so the 12h window has nothing in it while the
        // 7d window still does.
        val threeDays = 3 * 24 * 60 * 60 * 1000L
        val oldOnly = (0 until 3).map { index ->
            FundingHistory.Funding(
                cycle = eightHours,
                rate = 0.001f,
                settleTime = now - threeDays - index * eightHours
            )
        }

        val nothingKnownEarlier = convertToFundingPeriodHistoryBatch(
            history(oldOnly, earliestSettleTimeSeen = null),
            now
        )
        assertNull(nothingKnownEarlier.fundingFee12h)
        assertEquals(LoadStatus.SUCCESS, nothingKnownEarlier.fundingFee12hStatus)

        val olderDataExists = convertToFundingPeriodHistoryBatch(
            history(oldOnly, earliestSettleTimeSeen = now - threeDays - 2 * eightHours),
            now
        )
        assertNull(olderDataExists.fundingFee12h)
        assertEquals(LoadStatus.LOADING, olderDataExists.fundingFee12hStatus)

        // The 7d window covers the data, so it still produces a sum.
        val sevenDay = assertNotNull(olderDataExists.fundingFee7d)
        assertEquals(0.003f, sevenDay.fundingFeeSum, 1e-6f)
    }
}
