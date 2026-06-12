package dev.poliakov.arbitrage.app.data.security

actual class UserPreferencesCryptoService {
    actual fun encrypt(value: String): String = value
    actual fun decrypt(value: String): String = value
}
