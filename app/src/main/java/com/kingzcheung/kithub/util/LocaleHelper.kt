package com.kingzcheung.kithub.util

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import com.kingzcheung.kithub.data.store.AppLanguage
import java.util.Locale

object LocaleHelper {
    
    fun wrapContext(context: Context, language: AppLanguage): Context {
        val locale = getLocale(language)
        return updateResources(context, locale)
    }
    
    fun getLocale(language: AppLanguage): Locale {
        return when (language) {
            AppLanguage.ENGLISH -> Locale.ENGLISH
            AppLanguage.CHINESE -> Locale.CHINESE
            AppLanguage.CHINESE_TRADITIONAL_HK -> Locale("zh", "HK")
            AppLanguage.CHINESE_TRADITIONAL_TW -> Locale("zh", "TW")
            AppLanguage.JAPANESE -> Locale.JAPANESE
            AppLanguage.KOREAN -> Locale.KOREAN
            AppLanguage.SYSTEM -> getSystemLocale()
        }
    }
    
    private fun getSystemLocale(): Locale {
        val system = Locale.getDefault()
        // Android 17 实机测试：带地区/文字的 zh 变体（zh_HK、zh_TW、zh_Hant）
        // 无法匹配 values-zh 资源，只有裸 zh 能匹配，这里统一归一。
        // 繁体按地区分流：HK → zh_HK，其余 Hant/MO 等 → zh_TW。
        return when {
            system.language != "zh" -> system
            system.country == "HK" -> Locale("zh", "HK")
            system.script == "Hant" || system.country in setOf("TW", "MO", "Hant") -> Locale("zh", "TW")
            else -> Locale.CHINESE
        }
    }
    
    private fun updateResources(context: Context, locale: Locale): Context {
        Locale.setDefault(locale)
        
        val config = Configuration(context.resources.configuration)
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocale(locale)
        } else {
            @Suppress("DEPRECATION")
            config.locale = locale
        }
        
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            context.createConfigurationContext(config)
        } else {
            @Suppress("DEPRECATION")
            context.resources.updateConfiguration(config, context.resources.displayMetrics)
            context
        }
    }
}