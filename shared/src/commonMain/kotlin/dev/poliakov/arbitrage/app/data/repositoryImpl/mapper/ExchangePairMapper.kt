package dev.poliakov.arbitrage.app.data.repositoryImpl.mapper

import dev.poliakov.arbitrage.app.domain.models.exchange.Exchange
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangePair
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangePairsSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.Period
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistorySpread
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingPeriodHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.hasAsk1
import dev.poliakov.arbitrage.app.domain.models.exchange.hasBid1
import dev.poliakov.arbitrage.app.domain.models.exchange.hasFundingClock
import dev.poliakov.arbitrage.app.domain.models.exchange.hasFundingFee
import dev.poliakov.arbitrage.app.domain.models.exchange.hasFundingTimeRate

private const val tag = "ExchangePairMapper"

fun combineAllExchangePairs(
    lbankExchanges: ExchangesSnapshot,
    mexcExchanges: ExchangesSnapshot,
    gateExchanges: ExchangesSnapshot,
    binanceExchanges: ExchangesSnapshot,
    bingxExchanges: ExchangesSnapshot,
    asterExchanges: ExchangesSnapshot,
    okxExchanges: ExchangesSnapshot
): ExchangePairsSnapshot {
    val sources = listOf(
        lbankExchanges,
        mexcExchanges,
        gateExchanges,
        binanceExchanges,
        bingxExchanges,
        asterExchanges,
        okxExchanges
    )

    var successSources = 0
    var hasNonExceptionSource = false
    var maxTimestamp = 0L
    for (source in sources) {
        if (source.status == LoadStatus.SUCCESS) {
            successSources++
            hasNonExceptionSource = true
        } else if (source.status == LoadStatus.LOADING) {
            hasNonExceptionSource = true
        }
        if (source.status == LoadStatus.SUCCESS || source.status == LoadStatus.LOADING) {
            val timestamp = source.timestamp
            if (timestamp > maxTimestamp) {
                maxTimestamp = timestamp
            }
        }
    }

    val sourceIndexes = sources.map { source ->
        if (source.status == LoadStatus.ERROR) emptyMap() else buildExchangeByTokenIndex(source)
    }

    var estimatedPairs = 0
    for (i in 0 until sources.lastIndex) {
        for (j in i + 1..sources.lastIndex) {
            if (sources[i].status == LoadStatus.ERROR || sources[j].status == LoadStatus.ERROR) continue
            estimatedPairs += minOf(sources[i].exchanges.size, sourceIndexes[j].size) * 2
        }
    }

    val allPairs = ArrayList<ExchangePair>(estimatedPairs)
    for (i in 0 until sources.lastIndex) {
        for (j in i + 1..sources.lastIndex) {
            if (sources[i].status == LoadStatus.ERROR || sources[j].status == LoadStatus.ERROR) continue
            appendExchangePairs(sources[i], sourceIndexes[j], allPairs)
        }
    }

    return when {
        hasNonExceptionSource.not() -> {
            val ex = sources
                .firstNotNullOfOrNull { it.error }
                ?: Exception("Unknown data source error")
            ExchangePairsSnapshot(LoadStatus.ERROR, 0, ex)
        }

        successSources >= 2 -> {
            ExchangePairsSnapshot(LoadStatus.SUCCESS, maxTimestamp, pairs = allPairs)
        }

        else -> {
            ExchangePairsSnapshot(LoadStatus.LOADING, maxTimestamp, pairs = allPairs)
        }
    }
}

fun createExchangePairList(
    exchangeResult1: ExchangesSnapshot,
    exchangeResult2: ExchangesSnapshot,
): List<ExchangePair> {
    if (exchangeResult1.status == LoadStatus.ERROR || exchangeResult2.status == LoadStatus.ERROR) return emptyList()

    val exchange2ByToken = buildExchangeByTokenIndex(exchangeResult2)
    val destination = ArrayList<ExchangePair>(
        minOf(exchangeResult1.exchanges.size, exchange2ByToken.size) * 2
    )
    appendExchangePairs(exchangeResult1, exchange2ByToken, destination)
    return destination
}

private fun appendExchangePairs(
    exchangeResult1: ExchangesSnapshot,
    exchange2ByToken: Map<String, Exchange>,
    destination: MutableList<ExchangePair>,
) {
    val exchangeRatesListResult1 = exchangeResult1.exchanges
    if (exchangeRatesListResult1.isEmpty() || exchange2ByToken.isEmpty()) return

    exchangeRatesListResult1.forEach { exchange1 ->
        val token = exchange1.token
        val exchange2 = exchange2ByToken[token] ?: return@forEach
        destination.add(createExchangePair(exchange1, exchange2))
        destination.add(createExchangePair(exchange2, exchange1))
    }
}

private fun buildExchangeByTokenIndex(
    exchangeResult: ExchangesSnapshot
): HashMap<String, Exchange> {
    val exchangeRatesList = exchangeResult.exchanges
    val exchangeByToken = HashMap<String, Exchange>(exchangeRatesList.size)
    exchangeRatesList.forEach { exchange ->
        val token = exchange.token
        if (exchangeByToken.containsKey(token).not()) {
            exchangeByToken[token] = exchange
        }
    }
    return exchangeByToken
}

fun createExchangePair(
    exchangeShort: Exchange,
    exchangeLong: Exchange
): ExchangePair {

    val shortBid1 = exchangeShort.bid1
    val longAsk1 = exchangeLong.ask1
    val shortFundingFee = exchangeShort.fundingFee
    val longFundingFee = exchangeLong.fundingFee
    val shortFundingClock = exchangeShort.fundingClock
    val longFundingClock = exchangeLong.fundingClock
    val shortFundingTimeRate = exchangeShort.fundingTimeRate
    val longFundingTimeRate = exchangeLong.fundingTimeRate

    val sprValue: Float
    val sprStatus: Byte
    if (exchangeShort.hasBid1() && exchangeLong.hasAsk1()) {
        sprValue = (shortBid1 / longAsk1 - 1).toFloat()
        sprStatus =
            if (exchangeShort.bid1Status == LoadStatus.LOADING || exchangeLong.ask1Status == LoadStatus.LOADING) {
                LoadStatus.LOADING
            } else {
                LoadStatus.SUCCESS
            }
    } else {
        sprValue = Float.NaN
        sprStatus = LoadStatus.LOADING
    }


    val requiredFundingValuesAvailable =
        exchangeShort.hasFundingTimeRate() &&
                exchangeLong.hasFundingTimeRate() &&
                exchangeShort.hasFundingFee() &&
                exchangeLong.hasFundingFee() &&
                exchangeShort.hasFundingClock() &&
                exchangeLong.hasFundingClock()

    val isAnyLoading =
        exchangeShort.fundingTimeRateStatus == LoadStatus.LOADING ||
                exchangeLong.fundingTimeRateStatus == LoadStatus.LOADING ||
                exchangeShort.fundingFeeStatus == LoadStatus.LOADING ||
                exchangeLong.fundingFeeStatus == LoadStatus.LOADING ||
                exchangeShort.fundingClockStatus == LoadStatus.LOADING ||
                exchangeLong.fundingClockStatus == LoadStatus.LOADING

    val ffsValue: Float
    val ffsStatus: Byte
    if (!requiredFundingValuesAvailable) {
        ffsValue = Float.NaN
        ffsStatus = LoadStatus.LOADING
    } else {
        val nextFundingTime = minOf(shortFundingClock, longFundingClock)
        val windowStart = nextFundingTime - 5000
        val windowEnd = nextFundingTime + 5000

        val nextFundingExchangeShort =
            if (shortFundingClock in windowStart..windowEnd) shortFundingFee else 0f

        val nextFundingExchangeLong =
            if (longFundingClock in windowStart..windowEnd) longFundingFee else 0f

        ffsValue = nextFundingExchangeShort - nextFundingExchangeLong
        ffsStatus = if (isAnyLoading) LoadStatus.LOADING else LoadStatus.SUCCESS
    }

    val pfValue: Float
    val pfStatus: Byte
    if (
        exchangeShort.hasFundingTimeRate().not() ||
        exchangeLong.hasFundingTimeRate().not() ||
        exchangeShort.hasFundingFee().not() ||
        exchangeLong.hasFundingFee().not()
    ) {
        pfValue = Float.NaN
        pfStatus = LoadStatus.LOADING
    } else {
        pfValue =
            shortFundingFee * (28800000f / shortFundingTimeRate) -
                    longFundingFee * (28800000f / longFundingTimeRate)
        pfStatus = if (isAnyLoading) LoadStatus.LOADING else LoadStatus.SUCCESS
    }

    var ff24hValue: FundingHistorySpread? = null
    var ff24hStatus: Byte = LoadStatus.LOADING
    convertTwoFundingHistoryItemsInFundingHistorySpread(
        exchangeShort.fundingFee24h,
        exchangeShort.fundingFee24hStatus,
        exchangeLong.fundingFee24h,
        exchangeLong.fundingFee24hStatus,
        Period.TWENTY_FOUR_HOURS,
        exchangeShort.fundingFee12h,
        exchangeShort.fundingFee12hStatus,
        exchangeLong.fundingFee12h,
        exchangeLong.fundingFee12hStatus,
        Period.TWELVE_HOURS
    ) { v, s -> ff24hValue = v; ff24hStatus = s }

    var ff2dValue: FundingHistorySpread? = null
    var ff2dStatus: Byte = LoadStatus.LOADING
    convertTwoFundingHistoryItemsInFundingHistorySpread(
        exchangeShort.fundingFee2d,
        exchangeShort.fundingFee2dStatus,
        exchangeLong.fundingFee2d,
        exchangeLong.fundingFee2dStatus,
        Period.TWO_DAYS,
        exchangeShort.fundingFee24h,
        exchangeShort.fundingFee24hStatus,
        exchangeLong.fundingFee24h,
        exchangeLong.fundingFee24hStatus,
        Period.TWENTY_FOUR_HOURS
    ) { v, s -> ff2dValue = v; ff2dStatus = s }

    var ff3dValue: FundingHistorySpread? = null
    var ff3dStatus: Byte = LoadStatus.LOADING
    convertTwoFundingHistoryItemsInFundingHistorySpread(
        exchangeShort.fundingFee3d, exchangeShort.fundingFee3dStatus,
        exchangeLong.fundingFee3d, exchangeLong.fundingFee3dStatus,
        Period.THREE_DAYS,
        exchangeShort.fundingFee2d, exchangeShort.fundingFee2dStatus,
        exchangeLong.fundingFee2d, exchangeLong.fundingFee2dStatus,
        Period.TWO_DAYS
    ) { v, s -> ff3dValue = v; ff3dStatus = s }

    var ff7dValue: FundingHistorySpread? = null
    var ff7dStatus: Byte = LoadStatus.LOADING
    convertTwoFundingHistoryItemsInFundingHistorySpread(
        exchangeShort.fundingFee7d, exchangeShort.fundingFee7dStatus,
        exchangeLong.fundingFee7d, exchangeLong.fundingFee7dStatus,
        Period.ONE_WEEK,
        exchangeShort.fundingFee3d, exchangeShort.fundingFee3dStatus,
        exchangeLong.fundingFee3d, exchangeLong.fundingFee3dStatus,
        Period.THREE_DAYS
    ) { v, s -> ff7dValue = v; ff7dStatus = s }

    var ff14dValue: FundingHistorySpread? = null
    var ff14dStatus: Byte = LoadStatus.LOADING
    convertTwoFundingHistoryItemsInFundingHistorySpread(
        exchangeShort.fundingFee14d,
        exchangeShort.fundingFee14dStatus,
        exchangeLong.fundingFee14d,
        exchangeLong.fundingFee14dStatus,
        Period.TWO_WEEKS,
        exchangeShort.fundingFee7d,
        exchangeShort.fundingFee7dStatus,
        exchangeLong.fundingFee7d,
        exchangeLong.fundingFee7dStatus,
        Period.ONE_WEEK
    ) { v, s -> ff14dValue = v; ff14dStatus = s }

    val pairStatus =
        if (exchangeShort.status == LoadStatus.LOADING || exchangeLong.status == LoadStatus.LOADING) {
            LoadStatus.LOADING
        } else {
            LoadStatus.SUCCESS
        }

    return ExchangePair(
        tokenName = exchangeShort.token,
        exchangeOne = exchangeShort,
        exchangeOnePositionType = PositionType.Short,
        exchangeTwo = exchangeLong,
        exchangeTwoPositionType = PositionType.Long,
        status = pairStatus,
        fundingFeeSpread = ffsValue,
        fundingFeeSpreadStatus = ffsStatus,
        predictedFundingFee8h = pfValue,
        predictedFundingFee8hStatus = pfStatus,
        spread = sprValue,
        spreadStatus = sprStatus,
        fundingFee24hSpread = ff24hValue,
        fundingFee24hSpreadStatus = ff24hStatus,
        fundingFee2dSpread = ff2dValue,
        fundingFee2dSpreadStatus = ff2dStatus,
        fundingFee3dSpread = ff3dValue,
        fundingFee3dSpreadStatus = ff3dStatus,
        fundingFee7dSpread = ff7dValue,
        fundingFee7dSpreadStatus = ff7dStatus,
        fundingFee14dSpread = ff14dValue,
        fundingFee14dSpreadStatus = ff14dStatus,
    )
}

inline fun convertTwoFundingHistoryItemsInFundingHistorySpread(
    shortItem: FundingPeriodHistory?,
    shortItemStatus: Byte,
    longItem: FundingPeriodHistory?,
    longItemStatus: Byte,
    period: Period,
    shortPeriodShortItem: FundingPeriodHistory?,
    shortPeriodShortItemStatus: Byte,
    shortPeriodLongItem: FundingPeriodHistory?,
    shortPeriodLongItemStatus: Byte,
    shortPeriod: Period,
    assign: (value: FundingHistorySpread?, status: Byte) -> Unit
) {

    val longPeriodShortItem = shortItem
    val longPeriodLongItem = longItem
    if (longPeriodShortItem == null || longPeriodLongItem == null) {
        assign(null, LoadStatus.LOADING)
        return
    }

    val fundingFeeSpreadSum = longPeriodShortItem.fundingFeeSum - longPeriodLongItem.fundingFeeSum

    val stabilityRate: Float?

    if (shortPeriodShortItem == null || shortPeriodLongItem == null) {
        stabilityRate = null
    } else {

        val shortPeriodFundingFeeSpreadSum =
            shortPeriodShortItem.fundingFeeSum - shortPeriodLongItem.fundingFeeSum

        stabilityRate = run {

            val longDuration = period.timeMillis.toFloat()
            val shortDuration = shortPeriod.timeMillis.toFloat()

            val predictedLong =
                shortPeriodFundingFeeSpreadSum * (longDuration / shortDuration)

            val value = if (shortPeriodFundingFeeSpreadSum < 0f && fundingFeeSpreadSum < 0f) {
                if (shortPeriodFundingFeeSpreadSum <= fundingFeeSpreadSum) {
                    0f
                } else {
                    predictedLong / fundingFeeSpreadSum
                }
            } else if (shortPeriodFundingFeeSpreadSum >= 0f && fundingFeeSpreadSum >= 0f) {
                if (shortPeriodFundingFeeSpreadSum >= fundingFeeSpreadSum) {
                    0f
                } else {
                    predictedLong / fundingFeeSpreadSum
                }
            } else {
                predictedLong / fundingFeeSpreadSum
            }

            value.coerceIn(0f, 1f)
        }
    }

    val status = if (
        shortItemStatus == LoadStatus.LOADING ||
        longItemStatus == LoadStatus.LOADING ||
        shortPeriodShortItemStatus == LoadStatus.LOADING ||
        shortPeriodLongItemStatus == LoadStatus.LOADING
    ) {
        LoadStatus.LOADING
    } else {
        LoadStatus.SUCCESS
    }

    assign(
        FundingHistorySpread(
            fundingFeeSpreadSum = fundingFeeSpreadSum,
            stabilityRate = stabilityRate
        ),
        status
    )
}
