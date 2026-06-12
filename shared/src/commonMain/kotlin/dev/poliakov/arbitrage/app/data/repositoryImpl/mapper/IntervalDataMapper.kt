package dev.poliakov.arbitrage.app.data.repositoryImpl.mapper

import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.domain.models.exchange.Interval

fun Interval.convert(): IntervalData {
    return when (this) {
        Interval.ONE_MINUTE -> IntervalData.ONE_MINUTE
        Interval.FIVE_MINUTES -> IntervalData.FIVE_MINUTES
        Interval.FIFTEEN_MINUTES -> IntervalData.FIFTEEN_MINUTES
        Interval.ONE_HOUR -> IntervalData.ONE_HOUR
        Interval.FOUR_HOURS -> IntervalData.FOUR_HOURS
        Interval.ONE_DAY -> IntervalData.ONE_DAY
    }
}