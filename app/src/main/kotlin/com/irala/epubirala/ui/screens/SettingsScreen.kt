package com.irala.epubirala.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.irala.epubirala.R
import com.irala.epubirala.viewmodel.FontSize
import com.irala.epubirala.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsViewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val settings by settingsViewModel.settings.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Night mode toggle
            Row(
                modifier              = Modifier.fillMaxWidth(),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text  = stringResource(R.string.night_mode),
                    style = MaterialTheme.typography.bodyLarge
                )
                Switch(
                    checked         = settings.nightMode,
                    onCheckedChange = { settingsViewModel.setNightMode(it) }
                )
            }

            HorizontalDivider()

            // Font size selector
            Text(
                text  = stringResource(R.string.font_size),
                style = MaterialTheme.typography.bodyLarge
            )

            val fontOptions = listOf(
                FontSize.SMALL  to stringResource(R.string.font_small),
                FontSize.MEDIUM to stringResource(R.string.font_medium),
                FontSize.LARGE  to stringResource(R.string.font_large)
            )

            Column(modifier = Modifier.selectableGroup()) {
                fontOptions.forEach { (size, label) ->
                    Row(
                        modifier          = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = settings.fontSize == size,
                                onClick  = { settingsViewModel.setFontSize(size) },
                                role     = Role.RadioButton
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        RadioButton(
                            selected = settings.fontSize == size,
                            onClick  = null  // handled by Row
                        )
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
