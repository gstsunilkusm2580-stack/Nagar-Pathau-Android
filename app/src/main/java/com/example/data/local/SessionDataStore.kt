package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "nagar_pathau_prefs")

class SessionDataStore(private val context: Context) {
  companion object {
    private val KEY_USER_ID = stringPreferencesKey("logged_in_user_id")
    private val KEY_LANGUAGE = stringPreferencesKey("app_language")
    private val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
  }

  val loggedInUserId: Flow<String?> = context.dataStore.data.map { it[KEY_USER_ID] }

  val language: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
    when (prefs[KEY_LANGUAGE]) {
      AppLanguage.NE.name -> AppLanguage.NE
      else -> AppLanguage.EN
    }
  }

  val darkMode: Flow<Boolean> = context.dataStore.data.map { it[KEY_DARK_MODE] ?: false }

  suspend fun setLoggedInUserId(userId: String?) {
    context.dataStore.edit { prefs ->
      if (userId == null) prefs.remove(KEY_USER_ID) else prefs[KEY_USER_ID] = userId
    }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[KEY_LANGUAGE] = language.name }
  }

  suspend fun setDarkMode(enabled: Boolean) {
    context.dataStore.edit { it[KEY_DARK_MODE] = enabled }
  }
}
