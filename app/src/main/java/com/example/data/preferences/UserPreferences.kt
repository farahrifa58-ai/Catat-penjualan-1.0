package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AppLanguage
import com.example.model.BusinessColorOption
import com.example.model.BusinessIconOption
import com.example.model.BusinessProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode {
    LIGHT,
    DARK
}

class UserPreferences private constructor(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("catat_jualan_prefs", Context.MODE_PRIVATE)

    private val _language = MutableStateFlow(loadLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _lastBackupTime = MutableStateFlow(prefs.getLong("last_backup_timestamp", 0L))
    val lastBackupTime: StateFlow<Long> = _lastBackupTime.asStateFlow()

    private val _lastSyncTime = MutableStateFlow(prefs.getLong("last_sync_timestamp", 0L))
    val lastSyncTime: StateFlow<Long> = _lastSyncTime.asStateFlow()

    private val _hasPendingSync = MutableStateFlow(prefs.getBoolean("has_pending_sync", false))
    val hasPendingSync: StateFlow<Boolean> = _hasPendingSync.asStateFlow()

    private val _businessProfile = MutableStateFlow(loadBusinessProfile())
    val businessProfile: StateFlow<BusinessProfile> = _businessProfile.asStateFlow()

    private fun loadLanguage(): AppLanguage {
        val code = prefs.getString("selected_language", AppLanguage.INDONESIAN.code)
        return AppLanguage.entries.find { it.code == code } ?: AppLanguage.INDONESIAN
    }

    private fun loadThemeMode(): AppThemeMode {
        val mode = prefs.getString("selected_theme", AppThemeMode.LIGHT.name)
        return try {
            AppThemeMode.valueOf(mode ?: AppThemeMode.LIGHT.name)
        } catch (_: Exception) {
            AppThemeMode.LIGHT
        }
    }

    private fun loadBusinessProfile(): BusinessProfile {
        val name = prefs.getString("business_name", BusinessProfile.DEFAULT_NAME)
            ?.takeIf { it.isNotBlank() } ?: BusinessProfile.DEFAULT_NAME
        val tagline = prefs.getString("business_tagline", "") ?: ""
        val iconKey = prefs.getString("business_icon_key", BusinessIconOption.UTENSILS.key)
            ?: BusinessIconOption.UTENSILS.key
        val colorKey = prefs.getString("business_color_key", BusinessColorOption.EMERALD.key)
            ?: BusinessColorOption.EMERALD.key
        return BusinessProfile(
            name = name,
            tagline = tagline,
            iconKey = iconKey,
            colorKey = colorKey
        )
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString("selected_language", language.code).apply()
        _language.value = language
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("selected_theme", mode.name).apply()
        _themeMode.value = mode
    }

    fun toggleThemeMode() {
        val next = if (_themeMode.value == AppThemeMode.DARK) AppThemeMode.LIGHT else AppThemeMode.DARK
        setThemeMode(next)
    }

    fun setLastBackupTime(timestamp: Long) {
        prefs.edit().putLong("last_backup_timestamp", timestamp).apply()
        _lastBackupTime.value = timestamp
    }

    fun setLastSyncTime(timestamp: Long) {
        prefs.edit().putLong("last_sync_timestamp", timestamp).apply()
        _lastSyncTime.value = timestamp
    }

    fun setHasPendingSync(pending: Boolean) {
        prefs.edit().putBoolean("has_pending_sync", pending).apply()
        _hasPendingSync.value = pending
    }

    fun saveBusinessProfile(profile: BusinessProfile) {
        val normalized = profile.copy(
            name = profile.name.trim().ifEmpty { BusinessProfile.DEFAULT_NAME },
            tagline = profile.tagline.trim()
        )
        prefs.edit()
            .putString("business_name", normalized.name)
            .putString("business_tagline", normalized.tagline)
            .putString("business_icon_key", normalized.iconKey)
            .putString("business_color_key", normalized.colorKey)
            .apply()
        _businessProfile.value = normalized
    }

    fun hasSeededDefaultExamples(): Boolean {
        return prefs.getBoolean("has_seeded_default_examples_v1", false)
    }

    fun markDefaultExamplesSeeded() {
        prefs.edit().putBoolean("has_seeded_default_examples_v1", true).apply()
    }

    fun hasAppliedCustomStallTemplateV2(userId: String): Boolean {
        return prefs.getBoolean("has_applied_custom_stall_template_v2_$userId", false)
    }

    fun markCustomStallTemplateV2Applied(userId: String) {
        prefs.edit().putBoolean("has_applied_custom_stall_template_v2_$userId", true).apply()
    }

    companion object {
        @Volatile
        private var INSTANCE: UserPreferences? = null

        fun getInstance(context: Context): UserPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: UserPreferences(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
