package com.ultratv.tv.nativeapp.ui.live

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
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
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.i18n.tuttoLiveAll
import com.ultratv.tv.nativeapp.i18n.tuttoLiveGroupOpen
import com.ultratv.tv.nativeapp.i18n.tuttoLiveGroupOther
import com.ultratv.tv.nativeapp.i18n.tuttoLiveGroupTheme
import com.ultratv.tv.nativeapp.i18n.tuttoLiveRegion
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.components.LiveHeader
import com.ultratv.tv.nativeapp.ui.components.RAIL_COLLAPSED_PX
import com.ultratv.tv.nativeapp.ui.components.endGoesTo
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Ao vivo na TV com dados inventados: as mesmas peças da tela (título com a troca « Canais | Guia », categorias, canais e prévia), nas mesmas
 * larguras. A tela inteira precisa do banco e do player; aqui se confere o desenho e o caminho até o Guia.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class LiveLookTest {
    @get:Rule val rule = createComposeRule()

    private val now = System.currentTimeMillis()
    private fun channel(i: Int, name: String, q: Int) =
        ChannelEntity(id = i.toLong(), providerId = 1, remoteId = "$i", name = name, logo = null, categoryId = "c", streamUrl = "u", num = i, quality = q)
    private fun prog(i: Int, title: String, fromMin: Int, toMin: Int, desc: String? = null) =
        EpgEntity(id = i.toLong(), channelId = i.toLong(), title = title, description = desc, startMs = now + fromMin * 60_000L, endMs = now + toMin * 60_000L)

    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun aoVivo_direitaChegaNoGuia() {
        I18n.init(ApplicationProvider.getApplicationContext())
        val lang = AppLang.PortugueseBr
        var guide = false
        val first = FocusRequester()
        val channels = listOf(
            channel(8, "SBT Ceará", 2) to prog(8, "Domingo Especial", -30, 45),
            channel(1, "SBT Amapá", 3) to prog(1, "Azul x Verde", -68, 28, "Rodada decisiva do campeonato, com transmissão desde o aquecimento."),
            channel(2, "SBT Bagé", 2) to null, channel(3, "SBT Bahia", 2) to prog(3, "Jornal da noite, edição especial de fim de ano com retrospectiva", -10, 40),
            channel(4, "SBT Belém", 4) to prog(4, "O Farol", -50, 60), channel(5, "Infantil", 1) to prog(5, "Desenhos", -5, 25),
            channel(6, "Documenta", 2) to prog(6, "Oceanos profundos", -30, 30),
        )
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang), LocalTouch provides false) {
                val inputMode = LocalInputModeManager.current
                SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                val clock = remember { mutableLongStateOf(now) }
                Box(Modifier.fillMaxSize().background(Ux.Bg)) {
                    Box(Modifier.fillMaxHeight().width(RAIL_COLLAPSED_PX.design).background(Ux.Rail))
                    Column(Modifier.fillMaxSize().padding(start = RAIL_COLLAPSED_PX.design)) {
                    val switchFocus = remember { FocusRequester() }
                    LiveHeader(guide = false, onSwitch = { guide = true }, modifier = Modifier.padding(start = 48.design, end = 72.design, top = 40.design, bottom = 20.design), switchFocus = switchFocus)
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        val D = LocalDs.current
                        Column(Modifier.width(340.design).padding(start = 48.design, end = 24.design), verticalArrangement = Arrangement.spacedBy(4.design)) {
                            val names = listOf("Canais | 4K", "Canais | Globos Regionais", "Canais | Sbt", "Canais | Recordtv", "Canais | Band", "Canais | Filmes e Séries", "Canais | Documentários", "Area do Cliente")
                            val cats = listOf(DirectCategory(CATEGORY_FAVORITES, null, 12), DirectCategory(CATEGORY_ALL, null, 928)) + names.mapIndexed { i, n -> DirectCategory(n, n, 20 + i * 7) }
                            arrangeLiveCategories(cats).forEach { item ->
                                item.header?.let { GroupLabel(when (it) { LiveGroup.OPEN_TV -> D.tuttoLiveGroupOpen; LiveGroup.OTHER -> D.tuttoLiveGroupOther; else -> D.tuttoLiveGroupTheme }, Modifier.padding(top = 10.design)) }
                                val label = when (item.category.id) { CATEGORY_FAVORITES -> "Favoritos"; CATEGORY_ALL -> "Todos"; else -> item.label }
                                CategoryRow(label, item.category.count, selected = label == "Sbt", locked = false, onFocus = {}, onClick = {})
                            }
                        }
                        Column(Modifier.width(700.design).padding(horizontal = 32.design).endGoesTo(switchFocus), verticalArrangement = Arrangement.spacedBy(10.design)) {
                            GroupLabel(D.tuttoLiveRegion)
                            channels.forEachIndexed { i, (c, p) ->
                                if (i == 1) GroupLabel(D.tuttoLiveAll)
                                ChannelRow(c, i + 1, false, i == 4, p, null, clock, if (i == 1) Modifier.focusRequester(first) else Modifier, {}, {}, {}, compact = true, pinned = i == 0, qualities = { listOf(3, 2) })
                            }
                        }
                        Preview(
                            channels[1].first, channels[1].second, listOf(prog(1, "Mesa-redonda", 28, 85), prog(1, "Jornal esportivo", 85, 120), prog(1, "Filme da noite", 120, 240)), clock, LocalDs.current,
                            Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().performKeyInput { pressKey(Key.ShiftLeft) }; rule.waitForIdle()
        rule.runOnIdle { first.requestFocus() }; rule.waitForIdle()
        rule.mainClock.advanceTimeBy(600); rule.waitForIdle()   // as qualidades aparecem com o foco parado
        File("build/outputs/ui-v2").mkdirs()
        File("build/outputs/ui-v2/ao-vivo-tv-pt.png").outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        rule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }; rule.waitForIdle()
        rule.onNodeWithText("Guia").assertIsFocused()
        rule.onRoot().performKeyInput { pressKey(Key.Enter) }; rule.waitForIdle()
        assertTrue(guide)
    }
}
