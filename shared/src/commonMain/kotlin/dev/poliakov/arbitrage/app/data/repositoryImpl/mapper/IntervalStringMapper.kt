package dev.poliakov.arbitrage.app.data.repositoryImpl.mapper

import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData

/**
 * Converts IntervalData to MEXC API interval string format
 */
fun IntervalData.toMexcString(): String {
    return when (this) {
        IntervalData.ONE_MINUTE -> "Min1"
        IntervalData.FIVE_MINUTES -> "Min5"
        IntervalData.FIFTEEN_MINUTES -> "Min15"
        IntervalData.ONE_HOUR -> "Min60"
        IntervalData.FOUR_HOURS -> "Hour4"
        IntervalData.ONE_DAY -> "Day1"
    }
}

/**
 * Converts IntervalData to Binance API interval string format
 */
fun IntervalData.toBinanceString(): String {
    return when (this) {
        IntervalData.ONE_MINUTE -> "1m"
        IntervalData.FIVE_MINUTES -> "5m"
        IntervalData.FIFTEEN_MINUTES -> "15m"
        IntervalData.ONE_HOUR -> "1h"
        IntervalData.FOUR_HOURS -> "4h"
        IntervalData.ONE_DAY -> "1d"
    }
}

/**
 * Converts IntervalData to BingX API interval string format
 */
fun IntervalData.toBingxString(): String {
    return when (this) {
        IntervalData.ONE_MINUTE -> "1m"
        IntervalData.FIVE_MINUTES -> "5m"
        IntervalData.FIFTEEN_MINUTES -> "15m"
        IntervalData.ONE_HOUR -> "1h"
        IntervalData.FOUR_HOURS -> "4h"
        IntervalData.ONE_DAY -> "1d"
    }
}

/**
 * Converts IntervalData to Aster API interval string format
 */
fun IntervalData.toAsterString(): String {
    return when (this) {
        IntervalData.ONE_MINUTE -> "1m"
        IntervalData.FIVE_MINUTES -> "5m"
        IntervalData.FIFTEEN_MINUTES -> "15m"
        IntervalData.ONE_HOUR -> "1h"
        IntervalData.FOUR_HOURS -> "4h"
        IntervalData.ONE_DAY -> "1d"
    }
}

/**
 * Converts IntervalData to Gate.io API interval string format
 */
fun IntervalData.toGateString(): String {
    return when (this) {
        IntervalData.ONE_MINUTE -> "1m"
        IntervalData.FIVE_MINUTES -> "5m"
        IntervalData.FIFTEEN_MINUTES -> "15m"
        IntervalData.ONE_HOUR -> "1h"
        IntervalData.FOUR_HOURS -> "4h"
        IntervalData.ONE_DAY -> "1d"
    }
}

/**
 * Converts IntervalData to LBank API interval string format
 */
fun IntervalData.toLBankString(): String {
    return when (this) {
        IntervalData.ONE_MINUTE -> "1m"
        IntervalData.FIVE_MINUTES -> "5m"
        IntervalData.FIFTEEN_MINUTES -> "15m"
        IntervalData.ONE_HOUR -> "1h"
        IntervalData.FOUR_HOURS -> "4h"
        IntervalData.ONE_DAY -> "1d"
    }
}

fun IntervalData.toOkxString(): String {
    return when (this) {
        IntervalData.ONE_MINUTE -> "1m"
        IntervalData.FIVE_MINUTES -> "5m"
        IntervalData.FIFTEEN_MINUTES -> "15m"
        IntervalData.ONE_HOUR -> "1H"
        IntervalData.FOUR_HOURS -> "4H"
        IntervalData.ONE_DAY -> "1D"
    }
}

