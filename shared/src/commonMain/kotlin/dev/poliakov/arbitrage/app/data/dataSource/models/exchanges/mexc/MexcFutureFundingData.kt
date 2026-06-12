package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration

data class MexcFutureFundingData(
    val token: String,
    val fundingFee: Double,
    val fundingClock: Long, //time left till funding fee applier
    val fundingTimeRate: Long //time rate for funding fee (e.g. 4 hors or 8 hours)
)
