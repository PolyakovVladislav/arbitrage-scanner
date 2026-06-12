package dev.poliakov.arbitrage.app.ui.screens.settingsScreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.poliakov.arbitrage.app.domain.useCases.BingxApiCredentialsFlowUseCase
import dev.poliakov.arbitrage.app.domain.useCases.UpdateBingxApiCredentialsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val bingxApiCredentialsFlowUseCase: BingxApiCredentialsFlowUseCase,
    private val updateBingxApiCredentialsUseCase: UpdateBingxApiCredentialsUseCase
) : ViewModel() {

    private val _publicKey = MutableStateFlow("")
    val publicKey = _publicKey.asStateFlow()

    private val _secretKey = MutableStateFlow("")
    val secretKey = _secretKey.asStateFlow()

    init {
        viewModelScope.launch {
            bingxApiCredentialsFlowUseCase().collect { credentials ->
                _publicKey.value = credentials.first
                _secretKey.value = credentials.second
            }
        }
    }

    fun onPublicKeyChanged(value: String) {
        _publicKey.value = value
    }

    fun onSecretKeyChanged(value: String) {
        _secretKey.value = value
    }

    fun save() {
        viewModelScope.launch {
            updateBingxApiCredentialsUseCase(
                publicKey = _publicKey.value,
                secretKey = _secretKey.value
            )
        }
    }
}
