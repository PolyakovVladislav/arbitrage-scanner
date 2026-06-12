package dev.poliakov.arbitrage.app.domain.models.alarms

import kotlinx.serialization.Serializable

@Serializable
sealed class TokenAlarmCondition {

    @Serializable
    data class Any(
        val excluded: List<String>
    ) : TokenAlarmCondition()

    @Serializable
    data class Tokens(
        val list: List<String>,
    ) : TokenAlarmCondition()
}