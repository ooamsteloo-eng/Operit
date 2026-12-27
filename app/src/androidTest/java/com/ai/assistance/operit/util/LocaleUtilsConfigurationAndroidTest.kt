package com.ai.assistance.operit.util

import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ai.assistance.operit.R
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocaleUtilsConfigurationAndroidTest {

    @Test fun automaticLanguage_doesNotPinResolvedRussianLocale() {
        val ru = Locale.forLanguageTag("ru-RU")
        assertEquals("", LocaleUtils.applicationLocaleOverride(LocaleUtils.LanguageCodes.AUTO, ru).toLanguageTags())
        assertEquals("ru-RU,en", LocaleUtils.applicationLocaleOverride("ru", ru).toLanguageTags())
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val overridden = context.createConfigurationContext(LocaleUtils.createLocaleOverrideConfiguration(ru))
        assertEquals(LocaleUtils.getCurrentSystemLocale(context), LocaleUtils.getCurrentSystemLocale(overridden))
    }

    @Test fun russianLocale_selectableWithRegionalVariantsAndEnglishFallback() {
        val ru = Locale.forLanguageTag("ru")
        assertEquals(ru, LocaleUtils.getLocaleForLanguageCode("ru-RU"))
        assertEquals(ru, LocaleUtils.getLocaleForLanguageCode("ru_KZ"))
        assertEquals("Русский", LocaleUtils.getSupportedLanguages().single { it.code == "ru" }.nativeName)
        val config = LocaleUtils.createLocaleOverrideConfiguration(ru)
        assertEquals(ru, config.locales[0])
        assertEquals(Locale.ENGLISH, config.locales[1])
        assertEquals("ru,en", LocaleUtils.createCompatLocaleList(ru).toLanguageTags())
        val context = InstrumentationRegistry.getInstrumentation().targetContext
            .createConfigurationContext(config)
        assertEquals("Настройки", context.getString(R.string.nav_settings))
        val key = R.plurals.chat_delete_selected_messages_confirm
        for ((n, form) in listOf(1 to "выбранное сообщение", 2 to "выбранных сообщения",
            5 to "выбранных сообщений", 11 to "выбранных сообщений", 21 to "выбранное сообщение")) {
            assertEquals("Удалить $n $form? Это действие нельзя отменить.",
                context.resources.getQuantityString(key, n, n))
        }
    }

    @Test fun localeOverride_onlyDefinesLocaleFields() {
        val override = LocaleUtils.createLocaleOverrideConfiguration(Locale.US)

        assertEquals(Locale.US, override.locales[0])
        assertEquals(Configuration.ORIENTATION_UNDEFINED, override.orientation)
        assertEquals(Configuration.SCREEN_WIDTH_DP_UNDEFINED, override.screenWidthDp)
        assertEquals(Configuration.SCREEN_HEIGHT_DP_UNDEFINED, override.screenHeightDp)
        assertEquals(
            Configuration.SMALLEST_SCREEN_WIDTH_DP_UNDEFINED,
            override.smallestScreenWidthDp
        )
    }

    @Test fun localizedContext_inheritsBaseWindowDimensions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val baseConfiguration = context.resources.configuration
        val localizedContext =
            context.createConfigurationContext(
                LocaleUtils.createLocaleOverrideConfiguration(Locale.US)
            )
        val localizedConfiguration = localizedContext.resources.configuration

        assertEquals(baseConfiguration.orientation, localizedConfiguration.orientation)
        assertEquals(baseConfiguration.screenWidthDp, localizedConfiguration.screenWidthDp)
        assertEquals(baseConfiguration.screenHeightDp, localizedConfiguration.screenHeightDp)
        assertEquals(
            baseConfiguration.smallestScreenWidthDp,
            localizedConfiguration.smallestScreenWidthDp
        )
    }

    @Test fun japaneseOverride_usesEnglishAfterJapanese() {
        val override = LocaleUtils.createLocaleOverrideConfiguration(Locale.JAPANESE)

        assertEquals(Locale.JAPANESE, override.locales[0])
        assertEquals(Locale.ENGLISH, override.locales[1])
    }

    @Test fun japaneseContext_usesJapaneseThenEnglishResources() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val localizedContext =
            context.createConfigurationContext(
                LocaleUtils.createLocaleOverrideConfiguration(Locale.JAPANESE)
            )

        assertEquals("設定", localizedContext.getString(R.string.nav_settings))
        assertEquals(
            "生データのスナップショット",
            localizedContext.getString(R.string.data_recovery_raw_snapshot_section)
        )
        assertEquals(
            "Show Model Selector",
            localizedContext.getString(R.string.model_selector_toggle)
        )
    }
}
