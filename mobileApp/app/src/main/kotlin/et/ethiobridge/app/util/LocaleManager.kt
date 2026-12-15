package et.ethiobridge.app.util

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class AppLanguage(
    val code: String,
    val nativeName: String,
    val shortLabel: String
)

object LocaleManager {
    private const val PREFS_NAME = "ethiobridge_prefs"
    private const val KEY_LANG = "app_lang"

    val supportedLanguages = listOf(
        AppLanguage("en", "English", "EN"),
        AppLanguage("am", "አማርኛ", "አማ"),
        AppLanguage("om", "Afaan Oromoo", "OM"),
        AppLanguage("ti", "ትግርኛ", "ትግ")
    )

    private val _currentLanguage = MutableStateFlow("en")
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    fun getLanguageInfo(code: String): AppLanguage {
        return supportedLanguages.find { it.code == code } ?: supportedLanguages.first()
    }

    fun getSavedLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lang = prefs.getString(KEY_LANG, "en") ?: "en"
        _currentLanguage.value = lang
        return lang
    }

    fun wrapContext(context: Context): Context {
        val lang = getSavedLanguage(context)
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }

    fun applySavedLocale(context: Context) {
        val lang = getSavedLanguage(context)
        updateResources(context, lang)
    }

    fun setLanguage(activity: Activity, lang: String) {
        if (_currentLanguage.value == lang) return
        activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, lang)
            .apply()
        _currentLanguage.value = lang
        updateResources(activity, lang)
        activity.recreate()
    }

    @Suppress("DEPRECATION")
    private fun updateResources(context: Context, lang: String) {
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        context.resources.updateConfiguration(config, context.resources.displayMetrics)
    }
}
