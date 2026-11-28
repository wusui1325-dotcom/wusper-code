package com.wusper.code

import com.wusper.code.data.i18n.Localization
import com.wusper.code.data.model.AppLanguage
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationTest {

    @Test
    fun loadsAllThreeLanguagesWithoutVerifyError() {
        for (lang in AppLanguage.entries) {
            val s = Localization.of(lang)
            assertTrue(s.appName.isNotBlank())
            assertTrue(s.settings.isNotBlank())
            assertTrue(s.toolsManager.isNotBlank())
        }
    }
}
