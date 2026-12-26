package com.ultratv.tv.nativeapp.ui.settings

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.ui.common.scaledDensity
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.PaneTitle
import com.ultratv.tv.nativeapp.ui.design.Ux
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Principais com as oito linhas e as oito seções (dados inventados): tudo cabe sem rolar no tamanho normal; com letra grande, o título e a última seção continuam alcançáveis. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi")
class SettingsMainRenderTest {
    @get:Rule val rule = createComposeRule()

    @Test fun tudoCabe() {
        I18n.init(ApplicationProvider.getApplicationContext())
        Ux.themeLight = false; Ux.playerActive = false
        val secoes = listOf("Principais", "Lista e canais", "Aparência", "Assistir", "Esportes", "Perfis e família", "Aparelho e backup", "Avançado").map { SettingsRubUi(Icons.Home, it) }
        val foco = List(secoes.size) { FocusRequester() }
        fun t(l: String, h: String, v: String) = MainTask(Icons.Home, l, h, v) {}
        val tarefas = listOf(
            t("Está travando?", "Descubra se é a sua internet ou a lista", "Testar"), t("Falta canal ou filme?", "Atualize a lista ou veja as categorias desligadas", "há 2 h"),
            t("Tamanho da letra", "Aumente se estiver difícil de ler do sofá", "Normal"), t("Arrumar o Início", "Escolha as fileiras e a ordem delas", "8 de 12 exibidas"),
            t("Meu time", "Próximo jogo no Início e aviso de gol", "Escolher"), t("Legendas", "Busca legendas para filmes e séries", "Prontas"),
            t("Proteger as crianças", "Perfil infantil, PIN e canais bloqueados", "Sem PIN"), t("Trocar de TV", "Salve ou restaure tudo pelo celular", ""),
        )
        var texto by mutableStateOf(1f)
        rule.setContent {
            CompositionLocalProvider(
                LocalDensity provides scaledDensity(tv = true, heightPx = 1080, base = LocalDensity.current, textScale = texto, ui = 1f),
                LocalDs provides designStringsFor(AppLang.PortugueseBr), LocalStrings provides stringsFor(AppLang.PortugueseBr),
            ) {
                val modo = androidx.compose.ui.platform.LocalInputModeManager.current
                androidx.compose.runtime.SideEffect { modo.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
                Box(Modifier.fillMaxSize().background(Ux.Bg)) {
                    SettingsTvLayout(title = "Configurações", rubs = secoes, selected = 0, onSelect = {}, rubFocus = foco, modalOpen = true) {
                        PaneTitle("Principais"); MainTaskCard(tarefas)
                    }
                }
            }
        }
        rule.waitForIdle()
        fun fim(s: String) = rule.onNodeWithText(s, useUnmergedTree = true).fetchSemanticsNode().let { it.positionInRoot.y + it.size.height }
        val dir = File("build/outputs/ui-v2").also { it.mkdirs() }
        File(dir, "config-principais-tv-pt.png").outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue("Avançado: ${fim("Avançado")}", fim("Avançado") < 1080f)
        assertTrue("Trocar de TV: ${fim("Trocar de TV")}", fim("Trocar de TV") < 1060f)
        rule.runOnIdle { texto = 1.3f }; rule.waitForIdle()
        rule.runOnIdle { foco.last().requestFocus() }; rule.waitForIdle()
        assertTrue("Avançado, letra grande: ${fim("Avançado")}", fim("Avançado") <= 1080f)
        assertTrue(rule.onNodeWithText("Configurações", useUnmergedTree = true).fetchSemanticsNode().positionInRoot.y >= 40f)
    }
}
