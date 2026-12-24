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

/** Telas novas da 1.1.0, com dados inventados: imagens em `build/outputs/ui-v2/`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class Versao110RenderTest {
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

    private fun card(title: String, left: Int?, p: Float, next: Boolean) = ResumeCardUi(
        "r$title", WatchHistoryEntity(providerId = 1, kind = "EPISODE", remoteId = title, title = title, poster = null, streamUrl = "u"), title, p, left, next,
    )

    @Test fun cartao_do_proximo_episodio() {
        show {
            androidx.compose.foundation.layout.Row(Modifier.padding(80.design), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(28.design)) {
                ResumeCard(card("O Farol · S01E04 · Maré alta", null, 0f, true)) {}
                ResumeCard(card("Costa Norte · S02E01 · A volta", 18, 0.6f, false)) {}
            }
        }
        rule.onNodeWithText("Próximo episódio").assertExists()
        save("proximo-episodio-tv-pt.png")
    }

    @Test fun filmes_passando_agora() {
        fun m(id: Long, film: String, canal: String, nota: Double) = NowMovieUi(
            com.ultratv.tv.nativeapp.data.db.ChannelEntity(id = id, providerId = 1, remoteId = "c$id", name = canal, logo = null, categoryId = null, streamUrl = "u"),
            com.ultratv.tv.nativeapp.ui.catalog.PosterItem(id, film, null, 2019, nota), "22:15",
        )
        show { Box(Modifier.padding(top = 200.design)) { NowMoviesRow(listOf(m(1, "Maré Alta", "Cine Um", 8.2), m(2, "A Travessia", "Canal de Filmes Dois", 7.4), m(3, "Vale Escuro", "Cine Três", 7.0))) {} } }
        rule.onNodeWithText("Cine Um").assertIsDisplayed()
        save("filmes-agora-tv-pt.png")
    }

    private fun backup(ui: com.ultratv.tv.nativeapp.ui.settings.PhoneBackupUi, file: String, text: String) {
        show { com.ultratv.tv.nativeapp.ui.settings.PhoneBackupContent(ui, designStringsFor(lang)) {} }
        rule.onNodeWithText(text, substring = true).assertExists()
        save(file)
    }

    /** Primeira abertura: « Restaurar um backup » cabe na tela, com o controle já em « Começar ». */
    @Test fun boas_vindas_com_restaurar() {
        show { Box(Modifier.padding(horizontal = 96.design, vertical = 120.design)) { com.ultratv.tv.nativeapp.ui.onboarding.WelcomeStep(stringsFor(lang).wiz, {}, {}, {}) } }
        rule.onNodeWithText("Restaurar um backup").assertIsDisplayed()
        save("boas-vindas-tv-pt.png")
    }

    @Test fun backup_com_qr() = backup(com.ultratv.tv.nativeapp.ui.settings.PhoneBackupUi.Ready("http://192.168.0.20:8800/backup?k=a1b2c3d4e5f60718293a4b5c6d7e8f90"), "backup-qr-tv-pt.png", "192.168.0.20:8800/backup")
    @Test fun backup_restaurado() = backup(com.ultratv.tv.nativeapp.ui.settings.PhoneBackupUi.Restored(42, 118), "backup-restaurado-tv-pt.png", "42 favoritos")
    @Test fun backup_sem_rede() = backup(com.ultratv.tv.nativeapp.ui.settings.PhoneBackupUi.NoNetwork, "backup-sem-rede-tv-pt.png", "Sem rede local")
}
