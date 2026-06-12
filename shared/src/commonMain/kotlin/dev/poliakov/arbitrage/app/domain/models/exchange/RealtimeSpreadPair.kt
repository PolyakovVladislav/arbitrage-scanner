package dev.poliakov.arbitrage.app.domain.models.exchange

data class RealtimeSpreadPair(
    val openSpread: List<Spread>,
    val closeSpread: List<Spread>,

    val shortAsk: Double = Double.NaN,
    val shortAskStatus: Byte = LoadStatus.LOADING,
    val shortAskError: Throwable? = null,

    val shortBid: Double = Double.NaN,
    val shortBidStatus: Byte = LoadStatus.LOADING,
    val shortBidError: Throwable? = null,

    val longAsk: Double = Double.NaN,
    val longAskStatus: Byte = LoadStatus.LOADING,
    val longAskError: Throwable? = null,

    val longBid: Double = Double.NaN,
    val longBidStatus: Byte = LoadStatus.LOADING,
    val longBidError: Throwable? = null,
)

fun RealtimeSpreadPair.shortAskOrNull(): Double? = shortAsk.takeUnless { it.isNaN() }
fun RealtimeSpreadPair.shortBidOrNull(): Double? = shortBid.takeUnless { it.isNaN() }
fun RealtimeSpreadPair.longAskOrNull(): Double? = longAsk.takeUnless { it.isNaN() }
fun RealtimeSpreadPair.longBidOrNull(): Double? = longBid.takeUnless { it.isNaN() }
