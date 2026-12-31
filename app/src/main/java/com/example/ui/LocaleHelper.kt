package com.example.ui

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import java.util.Locale

object LocaleHelper {
    private const val PREFS_NAME = "sonnenplatz_locale_cache"
    private const val KEY_LANG = "app_language"

    fun getCachedLanguage(context: Context): String {
        val value = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANG, "system")
            ?: "system"
        return if (value in setOf("system", "de", "en")) value else "system"
    }

    fun applyLanguage(context: Context, languageTag: String) {
        val safeTag = if (languageTag in setOf("system", "de", "en")) languageTag else "system"
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_LANG, safeTag)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = context.getSystemService(LocaleManager::class.java)
            manager?.applicationLocales = if (safeTag == "system") {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(safeTag)
            }
        } else {
            val targetLocale = if (safeTag == "system") {
                systemDefaultLocale()
            } else {
                Locale.forLanguageTag(safeTag)
            }
            Locale.setDefault(targetLocale)
        }
    }

    fun wrapBaseContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return base
        }
        val tag = getCachedLanguage(base)
        if (tag == "system") {
            val sysLocale = systemDefaultLocale()
            Locale.setDefault(sysLocale)
            val config = Configuration(base.resources.configuration)
            config.setLocale(sysLocale)
            return base.createConfigurationContext(config)
        }
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    fun wrapContextForWidget(base: Context): Context {
        val targetLocale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val appLocales = base.getSystemService(LocaleManager::class.java)?.applicationLocales
            if (appLocales != null && !appLocales.isEmpty) {
                appLocales.get(0)
            } else {
                val cached = getCachedLanguage(base)
                if (cached == "system") systemDefaultLocale() else Locale.forLanguageTag(cached)
            }
        } else {
            val cached = getCachedLanguage(base)
            if (cached == "system") systemDefaultLocale() else Locale.forLanguageTag(cached)
        }
        val config = Configuration(base.resources.configuration)
        config.setLocale(targetLocale)
        return base.createConfigurationContext(config)
    }

    private fun systemDefaultLocale(): Locale {
        val sysConfig = Resources.getSystem().configuration
        return if (!sysConfig.locales.isEmpty) {
            sysConfig.locales.get(0)
        } else {
            Locale.getDefault()
        }
    }
}
