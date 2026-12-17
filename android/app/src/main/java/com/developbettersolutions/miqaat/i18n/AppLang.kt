package com.developbettersolutions.miqaat.i18n

import java.util.Locale

/**
 * The four app languages, mirroring the iOS `AppLang` and the desktop `LANGS`.
 * Arabic and Urdu are right-to-left. [code] is the persisted value (the
 * `language` preference) and the BCP-47 language tag.
 */
enum class AppLang(val code: String, val native: String, val isRtl: Boolean) {
    EN("en", "English", false),
    FR("fr", "Français", false),
    AR("ar", "العربية", true),
    UR("ur", "اردو", true),
    ;

    val locale: Locale get() = Locale.forLanguageTag(code)

    companion object {
        fun fromCode(code: String?): AppLang? = entries.firstOrNull { it.code == code }

        /**
         * The language to use when none is saved yet: the device language if we
         * support it, else English. Matches iOS `AppLang.current`.
         */
        fun deviceDefault(): AppLang {
            val device = Locale.getDefault().language
            return fromCode(device) ?: EN
        }
    }
}
