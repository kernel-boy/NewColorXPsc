package com.oneplus.newcolorxpsc.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class AppStringsTest {
    @Test
    fun explicitLanguageSelectionIsStable() {
        assertEquals(ResolvedLang.RU, resolveLanguage(AppLanguage.RUSSIAN))
        assertEquals(ResolvedLang.EN, resolveLanguage(AppLanguage.ENGLISH))
        assertEquals(ResolvedLang.BA, resolveLanguage(AppLanguage.BASHKIR))
        assertEquals(ResolvedLang.ZH, resolveLanguage(AppLanguage.CHINESE))
    }

    @Test
    fun translationUsesRequestedLocaleAndEnglishFallbacks() {
        assertEquals("русский", tr(ResolvedLang.RU, "русский", "english"))
        assertEquals("english", tr(ResolvedLang.EN, "русский", "english"))
        assertEquals("english", tr(ResolvedLang.BA, "русский", "english"))
        assertEquals("中文", tr(ResolvedLang.ZH, "русский", "english", zh = "中文"))
    }

    @Test
    fun everySupportedLanguageProvidesSafeModeCopy() {
        AppLanguage.entries.forEach { language ->
            val strings = stringsFor(language)
            assertEquals(false, strings.settingSafeMode.isBlank())
            assertEquals(false, strings.settingSafeModeSub.isBlank())
        }
    }
}
