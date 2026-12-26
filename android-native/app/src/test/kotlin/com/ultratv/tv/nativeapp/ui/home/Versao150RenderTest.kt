package com.ultratv.tv.nativeapp.ui.home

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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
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

/** O que mudou na 1.5.0, com dados inventados: imagens em `build/outputs/ui-v2/`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class Versao150RenderTest {
    @get:Rule val rule = createComposeRule()
    private val outDir = File("build/outputs/ui-v2").also { it.mkdirs() }
    private val lang = AppLang.PortugueseBr

    private fun show(content: @Composable () -> Unit) {
        I18n.init(ApplicationProvider.getApplicationContext())
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang), LocalTouch provides false) {
                val inputMode = LocalInputModeManager.current
                SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                Box(Modifier.fillMaxSize().background(Ux.Bg)) { content() }
            }
        }
        rule.waitForIdle()
    }

    private fun save(file: String) = File(outDir, file).outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }

    private fun canal(id: Long, nome: String) = com.ultratv.tv.nativeapp.data.db.ChannelEntity(id = id, providerId = 1, remoteId = "c$id", name = nome, logo = null, categoryId = null, streamUrl = "u")

    @Test fun generos_do_inicio() {
        var aberto: String? = null
        show { Box(Modifier.padding(80.design)) { GenresRow(listOf(GenreTileUi("ACTION", 5347), GenreTileUi("COMEDY", 4120), GenreTileUi("SCIFI", 980), GenreTileUi("DOCUMENTARY", 412))) { aberto = it } } }
        rule.onNodeWithText("Ficção científica").assertIsDisplayed()
        rule.onNodeWithText("Comédia").performClick(); rule.waitForIdle()
        assertEquals("COMEDY", aberto)
        save("generos-tv-pt.png")
    }

    @Test fun favoritos_com_andamento() {
        val D = designStringsFor(lang)
        val itens = listOf(
            "Vale Escuro" to com.ultratv.tv.nativeapp.ui.favorites.FavProgress(0.75f, 32),
            "Costa Norte" to com.ultratv.tv.nativeapp.ui.favorites.FavProgress(0.4f, season = 2, episode = 4),
            "O Farol" to com.ultratv.tv.nativeapp.ui.favorites.FavProgress(season = 1, episode = 5, next = true),
            "Maré Alta" to null,
        )
        show {
            androidx.compose.foundation.layout.Row(Modifier.padding(80.design), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(20.design)) {
                for ((t, p) in itens) com.ultratv.tv.nativeapp.ui.design.VodCard(t, null, Modifier.width(258.design), progress = p?.fraction, note = p?.let { com.ultratv.tv.nativeapp.ui.favorites.FavoriteProgress.label(it, D) }) {}
            }
        }
        rule.onNodeWithText("Faltam 32 min").assertIsDisplayed()
        rule.onNodeWithText("T2 E4").assertIsDisplayed()
        rule.onNodeWithText("Próximo: T1 E5").assertIsDisplayed()
        save("favoritos-andamento-tv-pt.png")
    }

    @Test fun busca_com_o_programa_de_agora() {
        show {
            CompositionLocalProvider(com.ultratv.tv.nativeapp.ui.search.LocalSearchNow provides mapOf(1L to "Jornal da noite")) {
                androidx.compose.foundation.layout.Row(Modifier.padding(80.design), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.design)) {
                    com.ultratv.tv.nativeapp.ui.search.ChannelCard(canal(1, "Canal Um HD"), Modifier.width(400.design)) {}
                    com.ultratv.tv.nativeapp.ui.search.ChannelCard(canal(2, "Canal Dois"), Modifier.width(400.design)) {}
                }
            }
        }
        rule.onNodeWithText("Jornal da noite").assertIsDisplayed()
        save("busca-canal-tv-pt.png")
    }
}
