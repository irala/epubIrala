package com.irala.epubirala.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.irala.epubirala.viewmodel.SettingsViewModel

private val DarkColorScheme = darkColorScheme(
    primary   = Purple80,
    secondary = PurpleGrey80,
    tertiary  = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary   = Purple40,
    secondary = PurpleGrey40,
    tertiary  = Pink40
)

@Composable
fun EpubIralaTheme(
    settingsViewModel: SettingsViewModel,
    content: @Composable () -> Unit
) {
    val settings by settingsViewModel.settings.collectAsState()
    val useDark = settings.nightMode || isSystemInDarkTheme()

    MaterialTheme(
        colorScheme = if (useDark) DarkColorScheme else LightColorScheme,
        typography  = Typography,
        content     = content
    )
}
