package dev.poliakov.arbitrage.app.di

data class RealtimeSpreadFlowOptimizationConfig(
    val minRealtimeSpreadPointIntervalMs: Long,
    val maxRealtimeSpreadPoints: Int
)
