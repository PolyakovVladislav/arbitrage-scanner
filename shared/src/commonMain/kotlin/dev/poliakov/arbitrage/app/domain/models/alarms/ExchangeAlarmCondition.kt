package dev.poliakov.arbitrage.app.domain.models.alarms

import dev.poliakov.arbitrage.app.domain.models.exchange.Exchange

data class ExchangeAlarmCondition(
    val list: List<Exchange>
)