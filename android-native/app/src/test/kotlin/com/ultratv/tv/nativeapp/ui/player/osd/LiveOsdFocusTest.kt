package com.ultratv.tv.nativeapp.ui.player.osd

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import com.ultratv.tv.nativeapp.ui.player.engine.AspectMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Controle remoto na barra do player: botões com nome, painel « Mais » e escolha do tamanho da imagem. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class LiveOsdFocusTest {
    @get:Rule val rule = createComposeRule()

    private val lang = AppLang.English
    private val picked = mutableListOf<AspectMode>()

    private fun show(expanded: () -> Boolean = { true }, aspect: AspectMode = AspectMode.FIT) {
        I18n.init(ApplicationProvider.getApplicationContext())
        val full = LiveOsdRenderTest.state(lang).copy(aspect = aspect)
        val focus = LiveOsdFocus()
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang), LocalTouch provides false) {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    LiveOsd(full.copy(expanded = expanded()), focus, onAction = {}, onRecent = {}, moreLabel = "More", onAspect = { picked += it })
                }
            }
        }
        rule.waitForIdle()
    }

    private fun press(k: Key) { rule.onRoot().performKeyInput { pressKey(k) }; rule.waitForIdle() }

    /** #85: aberta a partir do aviso de troca de canal, a barra põe o foco no primeiro botão DEPOIS de ser composta. */
    @Test fun abrirAPartirDoAviso_focoEmPausar() {
        val expanded = androidx.compose.runtime.mutableStateOf(false)
        show(expanded = { expanded.value })
        rule.onNodeWithText("More").assertDoesNotExist()
        rule.onNodeWithText("Pause").assertDoesNotExist()
        rule.runOnIdle { expanded.value = true }
        rule.waitForIdle()
        rule.onNodeWithText("Pause").assertIsFocused()
    }

    @Test fun direita_passaPorTodosOsBotoes_naOrdem() {
        show()
        rule.onNodeWithText("Pause").assertIsFocused()
        for (label in listOf("From the start", "Channels", "Audio and subtitles", "Picture", "More")) {
            press(Key.DirectionRight)
            rule.onNodeWithText(label).assertIsFocused()
        }
    }

    @Test fun mais_abreOPainel_voltarFecha_eOFocoRetornaAoBotao() {
        show()
        repeat(5) { press(Key.DirectionRight) }
        press(Key.Enter)
        val first = TvBar.more(LiveOsdRenderTest.state(lang).actions).first().label
        rule.onNodeWithText(first).assertIsFocused()
        press(Key.Back)
        rule.onNodeWithText(first).assertDoesNotExist()
        rule.onNodeWithText("More").assertIsFocused()
    }

    @Test fun imagem_abreNaOpcaoEmUso_okAplicaSemFechar_voltarFecha() {
        show(aspect = AspectMode.FILL)
        repeat(4) { press(Key.DirectionRight) }
        press(Key.Enter)
        rule.onNodeWithText("Fill").assertIsFocused()
        press(Key.DirectionRight); press(Key.Enter)
        assertEquals(listOf(AspectMode.ZOOM), picked)
        rule.onNodeWithText("Picture size").assertExists()
        press(Key.Back)
        rule.onNodeWithText("Picture size").assertDoesNotExist()
        rule.onNodeWithText("Picture").assertIsFocused()
    }
}
