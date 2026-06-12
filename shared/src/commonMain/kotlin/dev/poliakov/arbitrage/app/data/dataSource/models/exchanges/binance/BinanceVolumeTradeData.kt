package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance

data class BinanceVolumeTradeData(
    val token: String,
    val amount24h: Double
)
