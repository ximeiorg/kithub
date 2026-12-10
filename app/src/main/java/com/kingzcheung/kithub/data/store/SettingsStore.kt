package com.kingzcheung.kithub.data.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

enum class ThemeColor(val seedColor: androidx.compose.ui.graphics.Color) {
    DYNAMIC(androidx.compose.ui.graphics.Color.Unspecified),
    // 低饱和度柔和种子色：作为 primary 时不刺眼，白字对比度仍达标
    GREEN(androidx.compose.ui.graphics.Color(0xFF2EA043)),
    BLUE(androidx.compose.ui.graphics.Color(0xFF4A76A8)),
    PURPLE(androidx.compose.ui.graphics.Color(0xFF7A6AA5)),
    RED(androidx.compose.ui.graphics.Color(0xFFB84A44)),
    TEAL(androidx.compose.ui.graphics.Color(0xFF3F8E8A)),
    ORANGE(androidx.compose.ui.graphics.Color(0xFFC07A3E)),
    PINK(androidx.compose.ui.graphics.Color(0xFFB56587))
}

enum class AppLanguage {
    ENGLISH,
    CHINESE,
    SYSTEM,
    // 追加在尾部：ordinal 会被持久化，不能插入中间
    CHINESE_TRADITIONAL_HK,
    CHINESE_TRADITIONAL_TW,
    JAPANESE,
    KOREAN
}

class SettingsStore(private val context: Context) {
    
    private object Keys {
        val THEME_MODE = intPreferencesKey("theme_mode")
        val THEME_COLOR = intPreferencesKey("theme_color")
        val APP_LANGUAGE = intPreferencesKey("app_language")
        val CODE_WRAP = booleanPreferencesKey("code_wrap")
        val CODE_LINE_NUMBERS = booleanPreferencesKey("code_line_numbers")
        val CODE_THEME = stringPreferencesKey("code_theme")
    }
    
    val themeMode: Flow<ThemeMode> = context.settingsDataStore.data
        .map { preferences ->
            val mode = preferences[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.ordinal
            ThemeMode.values().getOrElse(mode) { ThemeMode.SYSTEM }
        }
    
    val themeColor: Flow<ThemeColor> = context.settingsDataStore.data
        .map { preferences ->
            val color = preferences[Keys.THEME_COLOR] ?: ThemeColor.GREEN.ordinal
            ThemeColor.values().getOrElse(color) { ThemeColor.GREEN }
        }
    
    val appLanguage: Flow<AppLanguage> = context.settingsDataStore.data
        .map { preferences ->
            val lang = preferences[Keys.APP_LANGUAGE] ?: AppLanguage.SYSTEM.ordinal
            AppLanguage.values().getOrElse(lang) { AppLanguage.SYSTEM }
        }
    
    val codeWrap: Flow<Boolean> = context.settingsDataStore.data
        .map { preferences -> preferences[Keys.CODE_WRAP] ?: true }
    
    val codeLineNumbers: Flow<Boolean> = context.settingsDataStore.data
        .map { preferences -> preferences[Keys.CODE_LINE_NUMBERS] ?: true }
    
    val codeTheme: Flow<String> = context.settingsDataStore.data
        .map { preferences -> preferences[Keys.CODE_THEME] ?: "github" }
    
    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.THEME_MODE] = mode.ordinal
        }
    }
    
    suspend fun setThemeColor(color: ThemeColor) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.THEME_COLOR] = color.ordinal
        }
    }
    
    suspend fun setAppLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.APP_LANGUAGE] = language.ordinal
        }
    }
    
    suspend fun setCodeWrap(wrap: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.CODE_WRAP] = wrap
        }
    }
    
    suspend fun setCodeLineNumbers(show: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.CODE_LINE_NUMBERS] = show
        }
    }
    
    suspend fun setCodeTheme(theme: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.CODE_THEME] = theme
        }
    }
}