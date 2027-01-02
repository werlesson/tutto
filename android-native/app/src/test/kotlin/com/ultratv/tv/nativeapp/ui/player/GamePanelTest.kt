package com.ultratv.tv.nativeapp.ui.player

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.db.EpgEntity
import com.ultratv.tv.nativeapp.data.sport.LeagueMatch
import com.ultratv.tv.nativeapp.data.sport.MatchSheet
import com.ultratv.tv.nativeapp.data.sport.MatchState
import com.ultratv.tv.nativeapp.data.sport.MyTeam
import com.ultratv.tv.nativeapp.data.sport.ScoreHiding
import com.ultratv.tv.nativeapp.data.sport.SportEntry
import com.ultratv.tv.nativeapp.data.sport.StatItem
import com.ultratv.tv.nativeapp.data.sport.TimelineItem
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Painel do jogo: o que aparece, o que fica escondido, e de qual jogo ele é. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi")
class GamePanelTest {
    @get:Rule val rule = createComposeRule()
    private val min = 60_000L

    private fun game(id: String, home: String, away: String, state: MatchState = MatchState.LIVE, start: Long = 0) =
        LeagueMatch(id, start, null, home, away, null, null, 2, 1, state, "58", null)

    private val sheet = MatchSheet(
        game("1", "Flamengo", "Palmeiras"), "Arena",
        listOf(TimelineItem("goal", null, true, 12, "Atacante Um", null), TimelineItem("sub", null, true, 50, "Reserva", null), TimelineItem("card", "Red Card", false, 41, "Zagueiro Dois", null), TimelineItem("goal", null, true, 54, null, null)),
        listOf(StatItem("Posse de bola", 58, 42), StatItem("Finalizações", 9, 5), StatItem("No gol", 4, 2), StatItem("Escanteios", 6, 3)),
    )

    private fun show(hidden: Boolean, file: String) {
        I18n.init(ApplicationProvider.getApplicationContext())
        val lang = AppLang.PortugueseBr
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang), LocalTouch provides false) {
                Box(Modifier.fillMaxSize().background(Color(0xFF2F7D3F))) { GamePanel(GamePanelData(sheet.match, sheet), hidden, rememberScrollState(), Modifier.align(Alignment.CenterEnd)) }
            }
        }
        rule.waitForIdle()
        val dir = File("build/outputs/quick").also { it.mkdirs() }
        File(dir, file).outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun mostraPlacar_estatisticas_eLances() {
        show(false, "painel-jogo-tv-pt.png")
        for (t in listOf("2 – 1", "Flamengo", "Posse de bola", "Atacante Um", "Gol", "54'")) rule.onNodeWithText(t).assertExists(t)
        rule.onNodeWithText("Reserva").assertDoesNotExist()
    }

    @Test fun escondido_nemPlacar_nemMinuto_nemLances() {
        show(true, "painel-jogo-escondido-tv-pt.png")
        for (t in listOf("2 – 1", "58'", "Atacante Um", "54'")) rule.onNodeWithText(t).assertDoesNotExist()
        rule.onNodeWithText("Posse de bola").assertExists()
    }

    @Test fun lances_doMaisNovoParaOMaisAntigo() = assertEquals(listOf(54, 41, 12), GamePanelLogic.moments(sheet).map { it.minute })

    private val ch = ChannelEntity(id = 7, providerId = 1, remoteId = "r", name = "Arena", title = "Arena", logo = null, categoryId = null, streamUrl = "http://x.invalid/1")
    private fun prog(title: String, start: Long = 0, end: Long = 120 * min) = EpgEntity(channelId = 7, title = title, description = null, startMs = start, endMs = end)

    @Test fun achaOJogoDoCanal_aoVivoAntesDoEncerrado() {
        val all = listOf(game("velho", "Flamengo", "Palmeiras", MatchState.POST), game("outro", "Ceará", "Fortaleza"), game("certo", "Flamengo", "Palmeiras"), game("futuro", "Santos", "Bahia", MatchState.PRE))
        fun pick(t: String) = GamePanelLogic.pick(all, SportEntry(ch, prog(t), true, true))?.id
        assertEquals("certo", pick("Brasileirão: Flamengo x Palmeiras"))
        assertNull(pick("Santos x Bahia")); assertNull(pick("Mesa Redonda"))
    }

    @Test fun verDoInicio_soComOJogoJaAndado() {
        fun offer(t: String, now: Long) = GamePanelLogic.offerStart(t, 0, 120 * min, now)
        assertTrue(offer("Flamengo x Palmeiras", 35 * min))
        assertFalse(offer("Flamengo x Palmeiras", 3 * min)); assertFalse(offer("Flamengo x Palmeiras", 115 * min))
        assertFalse(offer("Jornal do Esporte - Reprise", 35 * min))
    }

    @Test fun placarSoDoTime_osOutrosSeguemVisiveis() {
        val h = ScoreHiding(team = MyTeam("Flamengo", "brasileirao"))
        assertTrue(h.hides(game("1", "CR Flamengo", "Palmeiras"))); assertFalse(h.hides(game("2", "Ceará", "Fortaleza")))
        assertTrue(h.hidesTable("brasileirao")); assertFalse(h.hidesTable("premier"))
        assertTrue(ScoreHiding(all = true).hides(game("2", "Ceará", "Fortaleza"))); assertFalse(ScoreHiding().hides(game("1", "Flamengo", "Palmeiras")))
    }
}
