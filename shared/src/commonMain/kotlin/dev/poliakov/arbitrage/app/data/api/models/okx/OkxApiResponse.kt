package dev.poliakov.arbitrage.app.data.api.models.okx

data class OkxApiResponse<out T>(
    val httpCode: Int,
    val okxCode: String?,
    val body: T?,
    val message: String?
) {
    val isOkxSuccess: Boolean get() = okxCode == "0"
    val isRateLimited: Boolean get() = okxCode == "50011"
}
