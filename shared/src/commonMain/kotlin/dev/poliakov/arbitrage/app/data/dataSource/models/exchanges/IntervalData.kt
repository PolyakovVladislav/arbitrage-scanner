package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges

enum class IntervalData(val timeMillis: Long) {
    ONE_MINUTE(60 * 1000L),
    FIVE_MINUTES(5 * 60 * 1000L),
    FIFTEEN_MINUTES(15 * 60 * 1000L),
    ONE_HOUR(60 * 60 * 1000L),
    FOUR_HOURS(4 * 60 * 60 * 1000L),
    ONE_DAY(24 * 60 * 60 * 1000L)
}