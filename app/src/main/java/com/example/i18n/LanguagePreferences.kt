package com.example.i18n

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.languageDataStore by preferencesDataStore(name = "razib_place_prefs")

class LanguagePreferences(private val context: Context) {
    private val keyLang = stringPreferencesKey("selected_language_code")

    val selectedLanguage: Flow<AppLanguage> = context.languageDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLang] ?: AppLanguage.ENGLISH.code)
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.languageDataStore.edit { prefs ->
            prefs[keyLang] = language.code
        }
    }
}
