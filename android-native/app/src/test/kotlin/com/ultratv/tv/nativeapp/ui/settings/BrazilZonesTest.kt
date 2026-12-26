package com.ultratv.tv.nativeapp.ui.settings

import androidx.compose.ui.test.junit4.createComposeRule
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class BrazilZonesTest {
    @get:Rule val rule = createComposeRule()

    /** O nome certo e a diferença certa: um identificador errado viraria GMT sem avisar. */
    @Test fun fusos_do_brasil() {
        I18n.init(RuntimeEnvironment.getApplication())
        lateinit var D: DesignStrings
        rule.setContent { D = designStringsFor(AppLang.English) }
        rule.waitForIdle()
        assertEquals("Brasília (GMT−3)", timeZoneLabel(D, "America/Sao_Paulo"))
        assertEquals("Fortaleza (GMT−3)", timeZoneLabel(D, "America/Fortaleza"))
        assertEquals("Manaus (GMT−4)", timeZoneLabel(D, "America/Manaus"))
        assertEquals("Cuiabá (GMT−4)", timeZoneLabel(D, "America/Cuiaba"))
        assertEquals("Rio Branco (GMT−5)", timeZoneLabel(D, "America/Rio_Branco"))
        assertEquals("Fernando de Noronha (GMT−2)", timeZoneLabel(D, "America/Noronha"))
    }
}
