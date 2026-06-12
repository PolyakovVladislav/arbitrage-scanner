package dev.poliakov.arbitrage.app.data.security

expect class UserPreferencesCryptoService() {
    fun encrypt(value: String): String
    fun decrypt(value: String): String
}
