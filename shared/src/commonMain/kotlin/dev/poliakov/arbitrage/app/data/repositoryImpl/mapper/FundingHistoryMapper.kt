package dev.poliakov.arbitrage.app.data.repositoryImpl.mapper

import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.Period
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingPeriodHistory
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp

data class FundingPeriodHistoryBatch(
    val fundingFee12h: FundingPeriodHistory?,
    val fundingFee12hStatus: Byte,
    val fundingFee24h: FundingPeriodHistory?,
    val fundingFee24hStatus: Byte,
    val fundingFee2d: FundingPeriodHistory?,
    val fundingFee2dStatus: Byte,
    val fundingFee3d: FundingPeriodHistory?,
    val fundingFee3dStatus: Byte,
    val fundingFee7d: FundingPeriodHistory?,
    val fundingFee7dStatus: Byte,
    val fundingFee14d: FundingPeriodHistory?,
    val fundingFee14dStatus: Byte,
)

private class FundingWindowSpec(
    @JvmField val startTime: Long,
    @JvmField val period: Period,
    @JvmField val requiredRangeStart: Long,
    @JvmField val requiredRangeEnd: Long,
)

private class FundingWindowState {
    @JvmField
    var hasAnyInWindow: Boolean = false
    @JvmField
    var hasRequiredRangeFunding: Boolean = false
    @JvmField
    var fundingFeeSum: Float = 0f
    @JvmField
    var hasGap: Boolean = false
    @JvmField
    var prevSettleTime: Long = NO_PREVIOUS
    @JvmField
    var prevCycle: Long = NO_PREVIOUS

    companion object {
        const val NO_PREVIOUS = Long.MIN_VALUE
    }
}

fun convertToFundingPeriodHistoryBatch(
    data: FundingHistory?,
    currentTimestamp: Long = getCurrentTimestamp()
): FundingPeriodHistoryBatch {
    if (data == null) {
        return FundingPeriodHistoryBatch(
            fundingFee12h = null,
            fundingFee12hStatus = LoadStatus.LOADING,
            fundingFee24h = null,
            fundingFee24hStatus = LoadStatus.LOADING,
            fundingFee2d = null,
            fundingFee2dStatus = LoadStatus.LOADING,
            fundingFee3d = null,
            fundingFee3dStatus = LoadStatus.LOADING,
            fundingFee7d = null,
            fundingFee7dStatus = LoadStatus.LOADING,
            fundingFee14d = null,
            fundingFee14dStatus = LoadStatus.LOADING,
        )
    }

    val specs = arrayOf(
        FundingWindowSpec(
            startTime = currentTimestamp - Period.TWELVE_HOURS.timeMillis,
            period = Period.TWELVE_HOURS,
            requiredRangeStart = currentTimestamp - Period.TWELVE_HOURS.timeMillis,
            requiredRangeEnd = currentTimestamp
        ),
        FundingWindowSpec(
            startTime = currentTimestamp - Period.TWENTY_FOUR_HOURS.timeMillis,
            period = Period.TWENTY_FOUR_HOURS,
            requiredRangeStart = currentTimestamp - Period.TWENTY_FOUR_HOURS.timeMillis,
            requiredRangeEnd = currentTimestamp
        ),
        FundingWindowSpec(
            startTime = currentTimestamp - Period.TWO_DAYS.timeMillis,
            period = Period.TWO_DAYS,
            requiredRangeStart = currentTimestamp - Period.TWENTY_FOUR_HOURS.timeMillis,
            requiredRangeEnd = currentTimestamp
        ),
        FundingWindowSpec(
            startTime = currentTimestamp - Period.THREE_DAYS.timeMillis,
            period = Period.THREE_DAYS,
            requiredRangeStart = currentTimestamp - Period.TWO_DAYS.timeMillis,
            requiredRangeEnd = currentTimestamp
        ),
        FundingWindowSpec(
            startTime = currentTimestamp - Period.ONE_WEEK.timeMillis,
            period = Period.ONE_WEEK,
            requiredRangeStart = currentTimestamp - Period.THREE_DAYS.timeMillis,
            requiredRangeEnd = currentTimestamp
        ),
        FundingWindowSpec(
            startTime = currentTimestamp - Period.TWO_WEEKS.timeMillis,
            period = Period.TWO_WEEKS,
            requiredRangeStart = currentTimestamp - Period.ONE_WEEK.timeMillis,
            requiredRangeEnd = currentTimestamp
        )
    )
    val states = Array(specs.size) { FundingWindowState() }
    val minStartTime = specs.minOf { it.startTime }

    for (item in data.list) {
        val settleTime = item.settleTime
        if (settleTime > currentTimestamp) continue
        if (settleTime < minStartTime) break

        if (settleTime >= specs[0].startTime) updateWindowState(states[0], specs[0], item)
        if (settleTime >= specs[1].startTime) updateWindowState(states[1], specs[1], item)
        if (settleTime >= specs[2].startTime) updateWindowState(states[2], specs[2], item)
        if (settleTime >= specs[3].startTime) updateWindowState(states[3], specs[3], item)
        if (settleTime >= specs[4].startTime) updateWindowState(states[4], specs[4], item)
        if (settleTime >= specs[5].startTime) updateWindowState(states[5], specs[5], item)
    }

    var v12h: FundingPeriodHistory? = null
    var s12h: Byte = LoadStatus.LOADING
    finalizeWindowResult(data, specs[0], states[0], currentTimestamp) { v, s ->
        v12h = v; s12h = s
    }

    var v24h: FundingPeriodHistory? = null
    var s24h: Byte = LoadStatus.LOADING
    finalizeWindowResult(data, specs[1], states[1], currentTimestamp) { v, s ->
        v24h = v; s24h = s
    }

    var v2d: FundingPeriodHistory? = null
    var s2d: Byte = LoadStatus.LOADING
    finalizeWindowResult(data, specs[2], states[2], currentTimestamp) { v, s ->
        v2d = v; s2d = s
    }

    var v3d: FundingPeriodHistory? = null
    var s3d: Byte = LoadStatus.LOADING
    finalizeWindowResult(data, specs[3], states[3], currentTimestamp) { v, s ->
        v3d = v; s3d = s
    }

    var v7d: FundingPeriodHistory? = null
    var s7d: Byte = LoadStatus.LOADING
    finalizeWindowResult(data, specs[4], states[4], currentTimestamp) { v, s ->
        v7d = v; s7d = s
    }

    var v14d: FundingPeriodHistory? = null
    var s14d: Byte = LoadStatus.LOADING
    finalizeWindowResult(data, specs[5], states[5], currentTimestamp) { v, s ->
        v14d = v; s14d = s
    }

    return FundingPeriodHistoryBatch(
        fundingFee12h = v12h, fundingFee12hStatus = s12h,
        fundingFee24h = v24h, fundingFee24hStatus = s24h,
        fundingFee2d = v2d, fundingFee2dStatus = s2d,
        fundingFee3d = v3d, fundingFee3dStatus = s3d,
        fundingFee7d = v7d, fundingFee7dStatus = s7d,
        fundingFee14d = v14d, fundingFee14dStatus = s14d,
    )
}

private fun updateWindowState(
    state: FundingWindowState,
    spec: FundingWindowSpec,
    funding: FundingHistory.Funding
) {
    state.hasAnyInWindow = true
    val settleTime = funding.settleTime
    if (settleTime >= spec.requiredRangeStart && settleTime <= spec.requiredRangeEnd) {
        state.hasRequiredRangeFunding = true
    }
    state.fundingFeeSum += funding.rate

    val prevSettleTime = state.prevSettleTime
    val prevCycle = state.prevCycle
    if (prevSettleTime != FundingWindowState.NO_PREVIOUS &&
        prevCycle != FundingWindowState.NO_PREVIOUS &&
        prevSettleTime - prevCycle != settleTime
    ) {
        state.hasGap = true
    }

    state.prevSettleTime = funding.settleTime
    state.prevCycle = funding.cycle
}

private inline fun finalizeWindowResult(
    data: FundingHistory,
    spec: FundingWindowSpec,
    state: FundingWindowState,
    currentTimestamp: Long,
    assign: (value: FundingPeriodHistory?, status: Byte) -> Unit
) {
    val endTime = spec.startTime + spec.period.timeMillis
    if (state.hasAnyInWindow.not()) {
        when {
            data.earliestSettleTimeSeen == null ->
                assign(null, LoadStatus.SUCCESS)

            data.earliestSettleTimeSeen > endTime && data.isEarliestSettleTimeInitial ->
                assign(null, LoadStatus.SUCCESS)

            else -> assign(null, LoadStatus.LOADING)
        }
        return
    }

    if (state.hasRequiredRangeFunding.not()) {
        val earliestSettleTimeSeen = data.earliestSettleTimeSeen
        val isInRequiredRange = earliestSettleTimeSeen != null &&
                earliestSettleTimeSeen >= spec.requiredRangeStart &&
                earliestSettleTimeSeen <= spec.requiredRangeEnd
        if (isInRequiredRange.not()) {
            if (data.isEarliestSettleTimeInitial) {
                assign(null, LoadStatus.SUCCESS)
            } else {
                assign(null, LoadStatus.LOADING)
            }
        } else {
            assign(null, LoadStatus.LOADING)
        }
        return
    }

    val isLoadingByOutdatedTimestamp =
        currentTimestamp - data.updateTimestamp >= Period.EIGHT_HOURS.timeMillis &&
                spec.startTime in currentTimestamp..data.updateTimestamp
    val isLoading = isLoadingByOutdatedTimestamp || state.hasGap
    val periodHistory = FundingPeriodHistory(fundingFeeSum = state.fundingFeeSum)
    if (isLoading) {
        assign(periodHistory, LoadStatus.LOADING)
    } else {
        assign(periodHistory, LoadStatus.SUCCESS)
    }
}
