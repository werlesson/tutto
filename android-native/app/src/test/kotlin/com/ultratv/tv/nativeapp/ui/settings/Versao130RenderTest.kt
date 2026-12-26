package com.ultratv.tv.nativeapp.ui.settings

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.net.ConnSample
import com.ultratv.tv.nativeapp.data.net.ListServer
import com.ultratv.tv.nativeapp.data.sport.LeagueMatch
import com.ultratv.tv.nativeapp.data.sport.MatchState
import com.ultratv.tv.nativeapp.data.sport.TeamAlert
import com.ultratv.tv.nativeapp.data.subtitles.SubtitleHit
import com.ultratv.tv.nativeapp.ui.player.PlayerExtraStrings
import com.ultratv.tv.nativeapp.ui.player.subtitles.OnlineSubs
import com.ultratv.tv.nativeapp.ui.player.subtitles.SubtitleHits
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.ui.common.TeamAlertCard
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Telas novas da 1.3.0, com dados inventados. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi")
class Versao130RenderTest {
    @get:Rule val rule = createComposeRule()

    private fun show(name: String, content: @Composable () -> Unit) {
        I18n.init(ApplicationProvider.getApplicationContext())
        val lang = AppLang.PortugueseBr
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang), LocalTouch provides false) {
                Box(Modifier.fillMaxSize().background(Ux.Bg)) { content() }
            }
        }
        rule.waitForIdle()
        File("build/outputs/ui-v2").mkdirs()
        File("build/outputs/ui-v2/$name-tv-pt.png").outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun testeDeConexao_listaLenta() {
        show("conexao") { ConnectionTestContent(LocalDs.current, ConnTestUi(3, ConnSample(92f, ListServer.OK, 640, 3.4f)), {}) }
        rule.onNodeWithText("O problema é a lista").assertIsDisplayed()
        rule.onNodeWithText("3,4 Mb/s").assertIsDisplayed()
        rule.onNodeWithText("Testar de novo").assertIsDisplayed()
    }

    @Test fun avisoDeGol() {
        val m = LeagueMatch("1", 0L, null, "Atlético da Serra", "Maré Alta", null, null, 2, 1, MatchState.LIVE, null, null)
        val c = ChannelEntity(id = 1, providerId = 1, remoteId = "1", name = "Canal do Jogo", logo = null, categoryId = null, streamUrl = "u")
        show("aviso-gol") { TeamAlertCard(LocalDs.current, TeamAlert(TeamAlert.Kind.GOAL, "Atlético da Serra", m, channel = c), canGo = true) }
        rule.onNodeWithText("Gol! Atlético da Serra marcou").assertIsDisplayed()
        rule.onNodeWithText("Aperte OK para ver em Canal do Jogo").assertIsDisplayed()
    }

    @Test fun legendasAchadas() {
        val hits = listOf(SubtitleHit("1", "pt-BR", "O.Filme.Inventado.2024.1080p.WEB-DL.DUAL.x264-GRUPO", 1250), SubtitleHit("2", "pt-BR", "O.Filme.Inventado.2024.BluRay", 1), SubtitleHit("3", "en", "O.Filme.Inventado.2024.720p", 90))
        show("legendas") {
            Column(Modifier.width(320.dp).padding(28.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { SubtitleHits(PlayerExtraStrings(AppLang.PortugueseBr), LocalDs.current, OnlineSubs(hits), null) {} }
        }
        rule.onNodeWithText("PT-BR · 1 download").assertIsDisplayed()
    }

    @Test fun codigoDaCasa_noPlayer() {
        show("codigo") { Column(Modifier.width(320.dp).padding(28.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { SubtitleHits(PlayerExtraStrings(AppLang.PortugueseBr), LocalDs.current, OnlineSubs(emptyList(), needsCode = true), null) {} } }
        rule.onNodeWithText("Digitar o código").assertIsDisplayed()
    }

    @Test fun senhaDoBackup_exigeDezCaracteres() {
        val got = mutableListOf<String>()
        show("senha-backup") { BackupPasswordDialog(LocalDs.current, creating = true, onDismiss = {}) { got += it } }
        rule.onNodeWithTag("field-backup-pass", useUnmergedTree = true).performTextInput("senha1234")
        rule.onNodeWithTag("field-backup-pass", useUnmergedTree = true).performImeAction()
        rule.waitForIdle(); org.junit.Assert.assertTrue(got.isEmpty())
        rule.onNodeWithTag("field-backup-pass", useUnmergedTree = true).performTextInput("5")
        rule.onNodeWithTag("field-backup-pass", useUnmergedTree = true).performImeAction()
        rule.waitForIdle(); org.junit.Assert.assertEquals(listOf("senha12345"), got)
    }
}
