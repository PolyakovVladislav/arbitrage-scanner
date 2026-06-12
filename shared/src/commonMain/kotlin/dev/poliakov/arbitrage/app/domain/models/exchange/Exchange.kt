package dev.poliakov.arbitrage.app.domain.models.exchange

import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingPeriodHistory

object LoadStatus {
    const val LOADING: Byte = 0
    const val SUCCESS: Byte = 1
    const val ERROR: Byte = 2
}

data class Exchange(
    val exchangeName: ExchangeName,
    val token: String,

    val status: Byte = LoadStatus.LOADING,
    val statusError: Throwable? = null,

    val ask1: Double = Double.NaN,
    val ask1Status: Byte = LoadStatus.LOADING,
    val ask1Error: Throwable? = null,

    val bid1: Double = Double.NaN,
    val bid1Status: Byte = LoadStatus.LOADING,
    val bid1Error: Throwable? = null,

    val amountTrade24: Double = Double.NaN,
    val amountTrade24Status: Byte = LoadStatus.LOADING,
    val amountTrade24Error: Throwable? = null,

    val limitShort: Double = Double.NaN,
    val limitShortStatus: Byte = LoadStatus.LOADING,
    val limitShortError: Throwable? = null,

    val limitLong: Double = Double.NaN,
    val limitLongStatus: Byte = LoadStatus.LOADING,
    val limitLongError: Throwable? = null,

    val fundingFee: Float = Float.NaN,
    val fundingFeeStatus: Byte = LoadStatus.LOADING,
    val fundingFeeError: Throwable? = null,

    val fundingClock: Long = Long.MIN_VALUE,
    val fundingClockStatus: Byte = LoadStatus.LOADING,
    val fundingClockError: Throwable? = null,

    val fundingTimeRate: Long = Long.MIN_VALUE,
    val fundingTimeRateStatus: Byte = LoadStatus.LOADING,
    val fundingTimeRateTs: Long = 0L,
    val fundingTimeRateError: Throwable? = null,

    val fundingFee12h: FundingPeriodHistory? = null,
    val fundingFee12hStatus: Byte = LoadStatus.LOADING,
    val fundingFee12hError: Throwable? = null,

    val fundingFee24h: FundingPeriodHistory? = null,
    val fundingFee24hStatus: Byte = LoadStatus.LOADING,
    val fundingFee24hError: Throwable? = null,

    val fundingFee2d: FundingPeriodHistory? = null,
    val fundingFee2dStatus: Byte = LoadStatus.LOADING,
    val fundingFee2dError: Throwable? = null,

    val fundingFee3d: FundingPeriodHistory? = null,
    val fundingFee3dStatus: Byte = LoadStatus.LOADING,
    val fundingFee3dError: Throwable? = null,

    val fundingFee7d: FundingPeriodHistory? = null,
    val fundingFee7dStatus: Byte = LoadStatus.LOADING,
    val fundingFee7dError: Throwable? = null,

    val fundingFee14d: FundingPeriodHistory? = null,
    val fundingFee14dStatus: Byte = LoadStatus.LOADING,
    val fundingFee14dError: Throwable? = null,
)

fun Double?.orNaN(): Double = this ?: Double.NaN
fun Float?.orNaN(): Float = this ?: Float.NaN
fun Long?.orMinValue(): Long = this ?: Long.MIN_VALUE

fun Exchange.ask1OrNull(): Double? = ask1.takeUnless { it.isNaN() }
fun Exchange.bid1OrNull(): Double? = bid1.takeUnless { it.isNaN() }
fun Exchange.amountTrade24OrNull(): Double? = amountTrade24.takeUnless { it.isNaN() }
fun Exchange.limitShortOrNull(): Double? = limitShort.takeUnless { it.isNaN() }
fun Exchange.limitLongOrNull(): Double? = limitLong.takeUnless { it.isNaN() }
fun Exchange.fundingFeeOrNull(): Float? = fundingFee.takeUnless { it.isNaN() }
fun Exchange.fundingClockOrNull(): Long? = fundingClock.takeUnless { it == Long.MIN_VALUE }
fun Exchange.fundingTimeRateOrNull(): Long? = fundingTimeRate.takeUnless { it == Long.MIN_VALUE }

fun Exchange.hasAsk1(): Boolean = !ask1.isNaN()
fun Exchange.hasBid1(): Boolean = !bid1.isNaN()
fun Exchange.hasFundingFee(): Boolean = !fundingFee.isNaN()
fun Exchange.hasFundingClock(): Boolean = fundingClock != Long.MIN_VALUE
fun Exchange.hasFundingTimeRate(): Boolean = fundingTimeRate != Long.MIN_VALUE
