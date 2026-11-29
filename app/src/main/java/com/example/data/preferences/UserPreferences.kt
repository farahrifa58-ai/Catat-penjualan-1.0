package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.example.data.local.entity.ExpenseCategory
import com.example.model.AppLanguage
import com.example.model.BusinessColorOption
import com.example.model.BusinessIconOption
import com.example.model.BusinessProfile
import com.example.model.ExpenseTemplate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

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

    private val _expenseTemplates = MutableStateFlow(loadExpenseTemplates())
    val expenseTemplates: StateFlow<List<ExpenseTemplate>> = _expenseTemplates.asStateFlow()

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

    private fun loadExpenseTemplates(): List<ExpenseTemplate> {
        val raw = prefs.getString("expense_templates_json_v1", null)
            ?: return ExpenseTemplate.defaultTemplates()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<ExpenseTemplate>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val title = obj.optString("title", "").trim()
                if (title.isNotEmpty()) {
                    val cat = obj.optString("category", ExpenseCategory.OPERASIONAL)
                    list.add(
                        ExpenseTemplate(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            title = title,
                            category = if (cat == ExpenseCategory.MODAL) ExpenseCategory.MODAL else ExpenseCategory.OPERASIONAL,
                            defaultAmount = obj.optDouble("defaultAmount", 0.0).coerceAtLeast(0.0),
                            defaultNotes = obj.optString("defaultNotes", "").trim()
                        )
                    )
                }
            }
            list
        } catch (_: Exception) {
            ExpenseTemplate.defaultTemplates()
        }
    }

    private fun saveExpenseTemplates(templates: List<ExpenseTemplate>) {
        val arr = JSONArray()
        templates.forEach { tpl ->
            val obj = JSONObject()
            obj.put("id", tpl.id)
            obj.put("title", tpl.title.trim())
            obj.put("category", if (tpl.category == ExpenseCategory.MODAL) ExpenseCategory.MODAL else ExpenseCategory.OPERASIONAL)
            obj.put("defaultAmount", tpl.defaultAmount.coerceAtLeast(0.0))
            obj.put("defaultNotes", tpl.defaultNotes.trim())
            arr.put(obj)
        }
        prefs.edit().putString("expense_templates_json_v1", arr.toString()).apply()
        _expenseTemplates.value = templates
    }

    fun addExpenseTemplate(
        title: String,
        category: String,
        defaultAmount: Double,
        defaultNotes: String = ""
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val newTpl = ExpenseTemplate(
            id = "tpl_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            title = cleanTitle,
            category = if (category == ExpenseCategory.MODAL) ExpenseCategory.MODAL else ExpenseCategory.OPERASIONAL,
            defaultAmount = defaultAmount.coerceAtLeast(0.0),
            defaultNotes = defaultNotes.trim()
        )
        saveExpenseTemplates(_expenseTemplates.value + newTpl)
    }

    fun updateExpenseTemplate(updated: ExpenseTemplate) {
        val cleanTitle = updated.title.trim()
        if (cleanTitle.isEmpty()) return
        val normalized = updated.copy(
            title = cleanTitle,
            category = if (updated.category == ExpenseCategory.MODAL) ExpenseCategory.MODAL else ExpenseCategory.OPERASIONAL,
            defaultAmount = updated.defaultAmount.coerceAtLeast(0.0),
            defaultNotes = updated.defaultNotes.trim()
        )
        val next = _expenseTemplates.value.map { if (it.id == normalized.id) normalized else it }
        saveExpenseTemplates(next)
    }

    fun deleteExpenseTemplate(id: String) {
        val next = _expenseTemplates.value.filterNot { it.id == id }
        saveExpenseTemplates(next)
    }

    fun resetDefaultExpenseTemplates() {
        saveExpenseTemplates(ExpenseTemplate.defaultTemplates())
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
