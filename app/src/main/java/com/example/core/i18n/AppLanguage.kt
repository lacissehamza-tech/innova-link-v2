package com.example.core.i18n

enum class AppLanguage(val code: String, val nativeLabel: String, val isRtl: Boolean) {
    AR("ar", "العربية", true),
    FR("fr", "Français", false),
    EN("en", "English", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.name.equals(code, ignoreCase = true) || it.code.equals(code, ignoreCase = true) } ?: AR
    }
}
