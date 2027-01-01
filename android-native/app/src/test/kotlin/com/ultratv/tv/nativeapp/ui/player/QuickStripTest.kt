package com.ultratv.tv.nativeapp.ui.player

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.db.EpgEntity
import com.ultratv.tv.nativeapp.data.sport.SportEntry
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.ui.common.ModalFocusScope
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Troca rápida: caminho do controle remoto, aba que troca a lista, e as regras de quais canais entram. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class QuickStripTest {
    @get:Rule val rule = createComposeRule()
    private var tab by mutableStateOf(QuickTab.RECENT)
    private val picked = mutableListOf<Int>()
    private var idle = 0

    private fun cards(prefix: String, n: Int) = (1..n).map { QuickCardUi(it.toLong(), null, "$prefix $it", "Programa $it", "até 21:30", it / 10f) }
    private val lists = mapOf(QuickTab.RECENT to cards("Canal", 9), QuickTab.FAVORITES to cards("Favorito", 3), QuickTab.GAMES to emptyList())

    private fun show() {
        I18n.init(ApplicationProvider.getApplicationContext())
        val lang = AppLang.PortugueseBr
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang), LocalTouch provides false) {
                val mode = androidx.compose.ui.platform.LocalInputModeManager.current
                androidx.compose.runtime.SideEffect { mode.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
                Box(Modifier.fillMaxSize().background(Color(0xFF2F7D3F))) {
                    ModalFocusScope { QuickStrip(tab, lists[tab], onTab = { tab = it }, onPick = { picked += it }, onIdle = { idle++ }) }
                }
            }
        }
        rule.mainClock.advanceTimeBy(1_500); rule.waitForIdle()
    }

    private fun press(k: Key) { rule.onRoot().performKeyInput { pressKey(k) }; rule.mainClock.advanceTimeBy(700); rule.waitForIdle() }

    private fun photo(name: String) {
        val dir = File("build/outputs/quick").also { it.mkdirs() }
        File(dir, name).outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun abreNoPrimeiroCanal_okEscolhe() {
        rule.mainClock.autoAdvance = false
        show()
        rule.onNodeWithText("Canal 1").assertIsFocused()
        photo("troca-rapida-tv-pt.png")
        press(Key.DirectionRight); press(Key.Enter)
        assertEquals(listOf(1), picked)
    }

    @Test fun cimaVaiAsAbas_abaEmFocoTrocaALista_baixoEntra() {
        rule.mainClock.autoAdvance = false
        show()
        press(Key.DirectionUp); rule.onNodeWithText("Recentes").assertIsFocused()
        press(Key.DirectionRight); assertEquals(QuickTab.FAVORITES, tab)
        press(Key.DirectionDown); rule.onNodeWithText("Favorito 1").assertIsFocused()
        photo("troca-rapida-favoritos-tv-pt.png")
    }

    @Test fun rolarEVoltarDaAba_mantemOCanal() {
        rule.mainClock.autoAdvance = false
        show()
        repeat(7) { press(Key.DirectionRight) }
        rule.onNodeWithText("Canal 8").assertIsFocused()
        press(Key.DirectionUp); press(Key.DirectionDown)
        rule.onNodeWithText("Canal 8").assertIsFocused()
    }

    @Test fun semJogos_mostraOAviso_baixoNaoPerdeOFoco() {
        rule.mainClock.autoAdvance = false
        show()
        press(Key.DirectionUp); press(Key.DirectionRight); press(Key.DirectionRight)
        rule.onNodeWithText("Nenhum jogo no ar agora, segundo o guia da sua lista.").assertExists()
        press(Key.DirectionDown); rule.onNodeWithText("Jogos agora").assertIsFocused()
        photo("troca-rapida-jogos-tv-pt.png")
    }

    @Test fun semTeclas_saiSozinha_eTeclaAdia() {
        rule.mainClock.autoAdvance = false
        show()
        rule.mainClock.advanceTimeBy(7_000); press(Key.DirectionRight)
        rule.mainClock.advanceTimeBy(5_000); assertEquals(0, idle)
        rule.mainClock.advanceTimeBy(6_000); assertEquals(1, idle)
    }

    private fun ch(id: Long, title: String) = ChannelEntity(id = id, providerId = 1, remoteId = "r$id", name = title, title = title, logo = null, categoryId = null, streamUrl = "http://x.invalid/$id")

    @Test fun lista_semOCanalDaTela_semCopias_naOrdem() {
        val all = listOf(ch(1, "Arena"), ch(2, "Cine"), ch(3, "cine "), ch(4, "ARENA"), ch(5, "Doc"))
        assertEquals(listOf(2L, 5L), QuickLogic.visible(all, 1, "r1", "Arena").map { it.id })
        assertTrue(QuickLogic.visible((1L..80L).map { ch(it, "C$it") }, 1, "x", "x").size == QuickLogic.MAX)
    }

    @Test fun jogos_soPartidasNoAr() {
        fun e(id: Long, t: String, from: Long, to: Long, strict: Boolean = false) = SportEntry(ch(id, "Canal $id"), EpgEntity(channelId = id, title = t, description = null, startMs = from, endMs = to), true, strict)
        val h = 3_600_000L
        val got = QuickLogic.games(listOf(e(1, "Azul x Amarelo", 0, 2 * h), e(2, "Mesa Redonda", 0, 2 * h), e(3, "Verde x Branco", 2 * h, 4 * h),
            e(4, "Jornal do Esporte - Reprise", 0, 2 * h), e(5, "Cinza - Vinho", 0, 2 * h, strict = true), e(6, "Brasileirão: Laranja x Roxo", 0, 2 * h)), h)
        assertEquals(setOf(1L, 5L, 6L), got.map { it.id }.toSet())
    }
}
