package com.example.data.local

import android.content.Context
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _language = MutableStateFlow(
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code))
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _offlineModeEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_OFFLINE_MODE, false)
    )
    val offlineModeEnabled: StateFlow<Boolean> = _offlineModeEnabled.asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, lang.code).apply()
        _language.value = lang
    }

    fun setOfflineModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_OFFLINE_MODE, enabled).apply()
        _offlineModeEnabled.value = enabled
    }

    private companion object {
        const val PREFS_NAME = "swarnadesk_app_prefs"
        const val KEY_LANGUAGE = "app_language"
        const val KEY_OFFLINE_MODE = "offline_guest_mode"
    }
}
