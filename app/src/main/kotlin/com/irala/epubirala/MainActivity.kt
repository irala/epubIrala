package com.irala.epubirala

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.irala.epubirala.ui.navigation.NavGraph
import com.irala.epubirala.ui.theme.EpubIralaTheme
import com.irala.epubirala.viewmodel.SettingsViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(applicationContext)
            )
            EpubIralaTheme(settingsViewModel = settingsViewModel) {
                NavGraph(settingsViewModel = settingsViewModel)
            }
        }
    }
}
