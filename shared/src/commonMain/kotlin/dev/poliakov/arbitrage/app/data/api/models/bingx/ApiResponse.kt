package dev.poliakov.arbitrage.app.data.api.models.bingx

data class ApiResponse<out T>(
    val code: Int,
    val body: T?,
    val message: String
)