package dev.poliakov.arbitrage.app.data.api.models.binance

import okhttp3.Headers

data class ApiResponse<out T>(
    val code: Int,
    val body: T?,
    val message: String?,
    val headers: RateLimitHeaders?
)

data class RateLimitHeaders(
    val usedWeightHeaderName: String,
    val usedWeight: Int,
    val date: String?
)

fun Headers.rateLimitHeadersOrNull(): RateLimitHeaders? {
    for (index in 0 until size) {
        val name = name(index)
        if (name.startsWith("x-mbx-used-weight-", ignoreCase = true)) {
            val weight = value(index).toIntOrNull() ?: return null
            return RateLimitHeaders(
                usedWeightHeaderName = name,
                usedWeight = weight,
                date = this["Date"]
            )
        }
    }
    return null
}
