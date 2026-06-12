package dev.poliakov.arbitrage.app.domain.models.exchange.funding

data class FundingHistorySpread(
    val fundingFeeSpreadSum: Float,
    val stabilityRate: Float?
)
