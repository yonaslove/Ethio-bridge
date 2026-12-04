package et.ethiobridge.app.util

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

object LocaleManager {
    private const val PREFS_NAME = "ethiobridge_prefs"
    private const val KEY_LANG = "app_lang"

    private val _currentLanguage = MutableStateFlow("en")
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    fun applySavedLocale(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lang = prefs.getString(KEY_LANG, "en") ?: "en"
        _currentLanguage.value = lang
        updateResources(context, lang)
    }

    fun toggleLanguage(activity: Activity) {
        val nextLang = if (_currentLanguage.value == "am") "en" else "am"
        setLanguage(activity, nextLang)
    }

    fun setLanguage(activity: Activity, lang: String) {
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
