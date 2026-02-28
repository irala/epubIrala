package com.irala.epubirala.viewmodel

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class FontSize { SMALL, MEDIUM, LARGE }

data class AppSettings(
    val nightMode: Boolean = false,
    val fontSize: FontSize = FontSize.MEDIUM
)

class SettingsViewModel(private val context: Context) : ViewModel() {

    companion object {
        private val KEY_NIGHT_MODE = booleanPreferencesKey("night_mode")
        private val KEY_FONT_SIZE  = stringPreferencesKey("font_size")
    }

    val settings: StateFlow<AppSettings> = context.dataStore.data
        .map { prefs ->
            AppSettings(
                nightMode = prefs[KEY_NIGHT_MODE] ?: false,
                fontSize  = FontSize.valueOf(prefs[KEY_FONT_SIZE] ?: FontSize.MEDIUM.name)
            )
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    fun setNightMode(enabled: Boolean) {
        viewModelScope.launch {
            context.dataStore.edit { it[KEY_NIGHT_MODE] = enabled }
        }
    }

    fun setFontSize(size: FontSize) {
        viewModelScope.launch {
            context.dataStore.edit { it[KEY_FONT_SIZE] = size.name }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(context.applicationContext) as T
    }
}
