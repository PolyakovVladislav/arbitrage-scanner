package dev.poliakov.arbitrage.app.domain.models.exchange

import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistorySpread

data class ExchangePair(
    val tokenName: String,
    val exchangeOne: Exchange,
    val exchangeOnePositionType: PositionType,
    val exchangeTwo: Exchange,
    val exchangeTwoPositionType: PositionType,

    val status: Byte = LoadStatus.LOADING,
    val statusError: Throwable? = null,

    val fundingFeeSpread: Float = Float.NaN,
    val fundingFeeSpreadStatus: Byte = LoadStatus.LOADING,
    val fundingFeeSpreadError: Throwable? = null,

    val predictedFundingFee8h: Float = Float.NaN,
    val predictedFundingFee8hStatus: Byte = LoadStatus.LOADING,
    val predictedFundingFee8hError: Throwable? = null,

    val spread: Float = Float.NaN,
    val spreadStatus: Byte = LoadStatus.LOADING,
    val spreadError: Throwable? = null,

    val fundingFee24hSpread: FundingHistorySpread? = null,
    val fundingFee24hSpreadStatus: Byte = LoadStatus.LOADING,
    val fundingFee24hSpreadError: Throwable? = null,

    val fundingFee2dSpread: FundingHistorySpread? = null,
    val fundingFee2dSpreadStatus: Byte = LoadStatus.LOADING,
    val fundingFee2dSpreadError: Throwable? = null,

    val fundingFee3dSpread: FundingHistorySpread? = null,
    val fundingFee3dSpreadStatus: Byte = LoadStatus.LOADING,
    val fundingFee3dSpreadError: Throwable? = null,

    val fundingFee7dSpread: FundingHistorySpread? = null,
    val fundingFee7dSpreadStatus: Byte = LoadStatus.LOADING,
    val fundingFee7dSpreadError: Throwable? = null,

    val fundingFee14dSpread: FundingHistorySpread? = null,
    val fundingFee14dSpreadStatus: Byte = LoadStatus.LOADING,
    val fundingFee14dSpreadError: Throwable? = null,
)

fun ExchangePair.fundingFeeSpreadOrNull(): Float? = fundingFeeSpread.takeUnless { it.isNaN() }
fun ExchangePair.predictedFundingFee8hOrNull(): Float? =
    predictedFundingFee8h.takeUnless { it.isNaN() }

fun ExchangePair.spreadOrNull(): Float? = spread.takeUnless { it.isNaN() }
