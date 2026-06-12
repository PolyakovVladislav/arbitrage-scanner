package dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences

import kotlinx.serialization.Serializable

@Serializable
enum class LogicalConditionData {
    AND,
    OR
}