package dev.poliakov.arbitrage.app.ui.screens.settingsScreen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.poliakov.arbitrage.app.ui.Strings
import dev.poliakov.arbitrage.di.koinInject

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel = koinInject()
) {
    val publicKey = viewModel.publicKey.collectAsState()
    val secretKey = viewModel.secretKey.collectAsState()

    DisposableEffect(Unit) {
        onDispose { viewModel.save() }
    }

    SettingsScreen(
        publicKey = publicKey.value,
        secretKey = secretKey.value,
        onPublicKeyChanged = viewModel::onPublicKeyChanged,
        onSecretKeyChanged = viewModel::onSecretKeyChanged
    )
}

@Composable
fun SettingsScreen(
    publicKey: String,
    secretKey: String,
    onPublicKeyChanged: (String) -> Unit,
    onSecretKeyChanged: (String) -> Unit
) {
    Column(
        modifier = Modifier.padding(16.dp)
    ) {
        Text(text = Strings.bingx_api_section_title)

        OutlinedTextField(
            modifier = Modifier.padding(top = 12.dp),
            value = publicKey,
            onValueChange = onPublicKeyChanged,
            label = { Text(Strings.public_key_label) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None
            )
        )

        OutlinedTextField(
            modifier = Modifier.padding(top = 12.dp),
            value = secretKey,
            onValueChange = onSecretKeyChanged,
            label = { Text(Strings.secret_key_label) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None
            )
        )
    }
}
