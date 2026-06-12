package dev.poliakov.arbitrage.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import dev.poliakov.arbitrage.ui.theme.Pink40
import dev.poliakov.arbitrage.ui.theme.Pink80
import dev.poliakov.arbitrage.ui.theme.Purple40
import dev.poliakov.arbitrage.ui.theme.Purple80
import dev.poliakov.arbitrage.ui.theme.PurpleGrey40
import dev.poliakov.arbitrage.ui.theme.PurpleGrey80
import dev.poliakov.arbitrage.ui.theme.Typography

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

@Composable
fun AbitrageTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
