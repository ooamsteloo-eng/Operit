package com.ai.assistance.operit.util

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class RussianLocaleTest {
    @Test fun regionalAndLegacyNamesResolveToSupportedLocales() {
        val expected = mapOf(
            "ru" to "ru", "ru-RU" to "ru", "ru_KZ" to "ru", "ru-rBY" to "ru",
            "RU" to "ru", "en-US" to "en", "ja-JP" to "ja", "zh-CN" to "zh",
            "pt" to "pt-BR", "in" to "id"
        )
        for ((input, code) in expected) {
            assertEquals(input, code, LocaleUtils.getLocaleForLanguageCode(input).toLanguageTag())
        }
    }

    @Test fun russianHasOneNativeLabel() {
        val item = LocaleUtils.getSupportedLanguages().single { it.code == "ru" }
        assertEquals("Русский", item.nativeName)
    }

    @Test fun automaticWithoutContextUsesDefaultLocale() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ru-RU"))
            assertEquals("ru", LocaleUtils.getLocaleForLanguageCode(LocaleUtils.LanguageCodes.AUTO).language)
        } finally {
            Locale.setDefault(original)
        }
    }
}
