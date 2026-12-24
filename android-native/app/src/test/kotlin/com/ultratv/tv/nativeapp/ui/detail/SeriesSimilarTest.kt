package com.ultratv.tv.nativeapp.ui.detail

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import com.ultratv.tv.nativeapp.i18n.AppLang
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Séries parecidas no fim da ficha : aparecem inteiras com o controle, abrem, e subir volta aos episódios. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class SeriesSimilarTest {
    @get:Rule val rule = createComposeRule()
    @After fun tearDown() = resetDetailHost()

    private fun press(k: Key) { rule.onRoot().performKeyInput { pressKey(k) }; rule.mainClock.advanceTimeBy(900); rule.waitForIdle() }
    private fun save(f: String) = File("build/outputs/ui-v2").also { it.mkdirs() }.let { d -> File(d, f).outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) } }

    @Test fun descer_ate_as_parecidas_abrir_e_voltar() {
        val b = DetailFixtures.series(2, 6, resume = 1 to 2)
        val similar = listOf("Costa Norte", "Vale Escuro", "Maré Alta", "A Travessia", "Sete Ilhas").mapIndexed { i, n ->
            SeriesEntity(id = 100L + i, providerId = 1, remoteId = "x$i", name = n, poster = null, categoryId = null, year = 2020 + i, rating = null, plot = null)
        }
        val d = SeriesDetailData(
            series = b.series, episodes = b.episodes, seasons = b.seasons, activeSeason = b.activeSeason, target = b.target, resuming = b.resuming, progress = b.progress,
            traktSeen = b.traktSeen, ratings = null, trailerUrl = null, downloads = b.downloads, loading = false, similar = similar,
        )
        var opened = 0L
        rule.setDetail(tv = true, width = 960, height = 540, lang = AppLang.PortugueseBr) {
            SeriesDetailTvContent(
                data = d, onSeason = {}, onPlayTarget = {}, onPlayEpisode = {}, onOpenPerson = {}, onBack = {}, onLongPressEpisode = {},
                downloadLabel = "Baixar temporada", onDownloadSeason = {}, favorite = {}, trakt = {}, onOpenSeries = { opened = it },
            )
        }
        rule.mainClock.advanceTimeBy(1500); rule.waitForIdle()
        repeat(4) { press(Key.DirectionDown) }   // episódio, baixar, elenco, parecidas
        rule.onNodeWithTag("dt-similar-100").assertIsFocused().assertIsDisplayed()
        rule.onNodeWithText("Títulos semelhantes").assertIsDisplayed()
        save("serie-parecidas-tv-pt.png")
        press(Key.DirectionCenter)
        assertEquals(100L, opened)
        repeat(3) { press(Key.DirectionUp) }
        rule.onNodeWithTag("dt-episode-1-2").assertIsFocused().assertIsDisplayed()
        save("serie-parecidas-volta-tv-pt.png")
    }
}
