package dev.poliakov.arbitrage.app.data.api.models.lbank

import kotlinx.serialization.Serializable

@Serializable
data class LBankOrderBookResponse(
    val z: Int? = null,                      // Код состояния (например, 4 = snapshot)
    val w: Long,                     // Timestamp (в миллисекундах)
    val b: List<List<String>>? = null, // Список заявок на покупку: [[price, volume], ...]
    val s: List<List<String>>? = null  // Список заявок на продажу: [[price, volume], ...]
)