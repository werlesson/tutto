package com.ultratv.tv.nativeapp.ui.space

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import com.ultratv.tv.nativeapp.data.xtream.XtreamAccount
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.nav.Routes
import com.ultratv.tv.nativeapp.ui.account.AccountState
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.components.RAIL_COLLAPSED_PX
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.home.ResumeCardUi
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Calendar

/** « Meu espaço » e « Histórico » com dados inventados: imagem em `build/outputs/ui-v2/` e percurso do controle. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class MySpaceRenderTest {
    @get:Rule val rule = createComposeRule()
    private val outDir = File("build/outputs/ui-v2").also { it.mkdirs() }
    private val lang = AppLang.PortugueseBr
    private val opened = mutableListOf<String>()

    private fun show(content: @Composable (State<Long>) -> Unit) {
        I18n.init(ApplicationProvider.getApplicationContext())
        val evening = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 36) }.timeInMillis
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang), LocalTouch provides false) {
                val inputMode = LocalInputModeManager.current
                SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                val clock = remember { mutableLongStateOf(evening) }
                Box(Modifier.fillMaxSize().background(Ux.Bg)) {
                    Box(Modifier.fillMaxHeight().width(RAIL_COLLAPSED_PX.design).background(Ux.Rail))
                    Box(Modifier.padding(start = RAIL_COLLAPSED_PX.design)) { content(clock) }
                }
            }
        }
        rule.waitForIdle()
        press(Key.ShiftLeft)
        // O foco inicial tenta de novo a cada instante: deixa o relógio andar depois da primeira tecla.
        rule.mainClock.advanceTimeBy(1_000); rule.waitForIdle()
    }

    private fun press(k: Key) { rule.onRoot().performKeyInput { pressKey(k) }; rule.waitForIdle() }

    private fun save(file: String) =
        File(outDir, file).outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }

    private fun favorites() = listOf(
        SpaceFavorite("c1", "Canal Arena", null, SpaceFavorite.Kind.CHANNEL) { opened += "c1" }, SpaceFavorite("s1", "Maré Alta", null, SpaceFavorite.Kind.SERIES) {},
        SpaceFavorite("m1", "O Farol", null, SpaceFavorite.Kind.MOVIE) {}, SpaceFavorite("c2", "Notícias 24h", null, SpaceFavorite.Kind.CHANNEL) {},
        SpaceFavorite("s2", "Serra Azul", null, SpaceFavorite.Kind.SERIES) {}, SpaceFavorite("m2", "Último Trem", null, SpaceFavorite.Kind.MOVIE) {},
    )

    private val account = AccountState("Minha lista", xtream = true, account = XtreamAccount("Active", 1_804_852_800_000L, 1, 2, null, false, null), loading = false)

    @Test fun meuEspaco_cartoesAbremCadaTela() {
        show { MySpaceContent(SpaceCounts(12, 3, false, 2), favorites(), account, it) { r -> opened += r } }
        save("meu-espaco-tv-pt.png")
        rule.onNodeWithText("Favoritos").assertIsFocused()
        for (t in listOf("Gravações", "Downloads", "Histórico")) {
            press(Key.Enter); press(Key.DirectionRight)
            rule.onNodeWithText(t).assertIsFocused()
        }
        press(Key.Enter)
        assertEquals(listOf(Routes.FAVORITES, Routes.RECORDINGS, Routes.DOWNLOADS, Routes.HISTORY), opened)
        rule.onNodeWithText("1 de 2 telas em uso", substring = true).assertExists()
    }

    @Test fun meuEspaco_vazio_explicaComoMarcarFavorito() {
        show { MySpaceContent(SpaceCounts(), emptyList(), AccountState(loading = false), it) {} }
        save("meu-espaco-vazio-tv-pt.png")
        rule.onNodeWithText("Marque canais", substring = true).assertExists()
    }

    @Test fun historico_maisRecentePrimeiro_okAbre() {
        fun item(i: Int, kind: String, title: String, left: Int?) =
            ResumeCardUi("h$i", WatchHistoryEntity(providerId = 1, kind = kind, remoteId = "$i", title = title, poster = null, streamUrl = "u"), title, 0.4f, left)
        val items = listOf(item(1, "LIVE", "Canal Arena", null), item(2, "MOVIE", "O Farol", 35), item(3, "EPISODE", "Maré Alta · T2 E4", 18), item(4, "MOVIE", "Último Trem", 60), item(5, "LIVE", "Notícias 24h", null))
        show { HistoryContent(items, it) { c -> opened += c.key } }
        save("historico-tv-pt.png")
        rule.onNodeWithText("Canal Arena").assertIsFocused()
        press(Key.DirectionRight); press(Key.Enter)
        assertEquals(listOf("h2"), opened)
    }
}
