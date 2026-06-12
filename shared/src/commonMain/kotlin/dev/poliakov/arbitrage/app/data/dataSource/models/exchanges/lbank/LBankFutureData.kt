package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank

data class LBankFutureData(
    val token: String,
    val lastPrice: Double,
    val amountTrade24: Double, //USDT
    val fundingFee: Float,
    val fundingClock: Long, //time left till funding fee applier
    val fundingTimeRate: Long //time rate for funding fee (e.g. 4 hors or 8 hours)
)
