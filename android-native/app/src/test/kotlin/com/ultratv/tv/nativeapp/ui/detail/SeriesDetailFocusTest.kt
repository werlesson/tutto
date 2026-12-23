package com.ultratv.tv.nativeapp.ui.detail

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.db.EpisodeEntity
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Controle remoto na ficha da série : topo com os botões, temporadas, episódios, baixar e elenco, de cima para baixo. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class SeriesDetailFocusTest {
    @get:Rule val rule = createComposeRule()

    private fun data(withTarget: Boolean, seasonCount: Int = 1, active: Int = 1): SeriesDetailData {
        val series = SeriesEntity(
            providerId = 1, remoteId = "s1", name = "Les Gardiens du phare", poster = null, categoryId = null, year = 2023, rating = 8.1,
            plot = "Un phare.", genre = "Drame", cast = "Mara Aubin, Yann Kerel, Léa Tanguy",
        )
        val eps = (1..seasonCount).flatMap { sn -> (1..6).map { n -> EpisodeEntity(seriesId = 1, remoteId = "e$sn.$n", season = sn, episode = n, title = "Titre$n", streamUrl = "", container = null, plot = null) } }
        val prog = WatchHistoryEntity(providerId = 1, kind = "EPISODE", remoteId = "e$active.4", title = "Titre4", poster = null, streamUrl = "", positionMs = 1_000_000, durationMs = 2_900_000)
        return SeriesDetailData(
            series = series, episodes = eps, seasons = (1..seasonCount).toList(), activeSeason = active,
            target = if (withTarget) eps.first { it.season == active && it.episode == 4 } else null, resuming = withTarget,
            progress = mapOf("e$active.4" to prog), traktSeen = emptySet(), ratings = null, trailerUrl = "dQw4w9WgXcQ", downloads = emptyMap(), loading = false,
        )
    }

    private fun show(withTarget: Boolean, seasonCount: Int = 1, active: Int = 1) {
        I18n.init(ApplicationProvider.getApplicationContext())
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(AppLang.French), LocalStrings provides stringsFor(AppLang.French)) {
                val inputMode = LocalInputModeManager.current
                SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                SeriesDetailTvContent(
                    data = data(withTarget, seasonCount, active), onSeason = {}, onPlayTarget = {}, onPlayEpisode = {}, onOpenPerson = {}, onBack = {},
                    onLongPressEpisode = {}, downloadLabel = "Télécharger", onDownloadSeason = {},
                    favorite = { V2IconButton("M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.5-7 10-7 10z", "Favori", {}) }, trakt = {},
                )
            }
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1500)
        rule.waitForIdle()
    }

    private fun press(k: Key) {
        rule.onRoot().performKeyInput { pressKey(k) }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
    }

    /** L'élément focalisé contient le texte (ou la description) donné : comparaison des cadres, le focus portant sur la surface. */
    private fun focused(text: String, exact: Boolean = false) {
        val f = rule.onNode(isFocused()).fetchSemanticsNode().boundsInRoot
        val hits = rule.onAllNodes(hasText(text, substring = !exact, ignoreCase = true) or hasContentDescription(text, substring = true, ignoreCase = true))
            .fetchSemanticsNodes().map { it.boundsInRoot }
        val ok = hits.any { b -> b.left >= f.left - 1 && b.right <= f.right + 1 && b.top >= f.top - 1 && b.bottom <= f.bottom + 1 }
        check(ok) { "Focus attendu sur « $text » ; focus en $f, textes en $hits" }
    }

    /** Item em foco à vista, inteiro dentro da tela (960 x 540 dp a 2,0). */
    private fun visible() {
        val f = rule.onNode(isFocused()).fetchSemanticsNode().boundsInRoot
        check(f.top >= 0f && f.bottom <= 1080f && f.height > 0f) { "Item em foco fora da tela : $f" }
    }

    @Test fun descendoVaiAoEpisodioAContinuarESubindoVoltaAoBotao() {
        show(true)
        focused("Reprendre"); visible()
        press(Key.DirectionDown); focused("Titre4"); visible()
        press(Key.DirectionUp); focused("Reprendre"); visible()   // uma temporada só : nada a escolher no caminho
    }

    @Test fun aFileiraLembraOEpisodioEmQueEstava() {
        show(true)
        press(Key.DirectionDown); focused("Titre4")
        press(Key.DirectionRight); focused("Titre5"); visible()
        press(Key.DirectionUp); focused("Reprendre")
        press(Key.DirectionDown); focused("Titre5")
    }

    @Test fun botoesDoTopoFicamNaLinha() {
        show(true)
        press(Key.DirectionRight); focused("bande")
        press(Key.DirectionRight); focused("Favori")
        press(Key.DirectionLeft); focused("bande")
        press(Key.DirectionDown); focused("Titre4")
    }

    @Test fun semEpisodioAContinuarOFocoComecaNoPrimeiroBotao() {
        show(false)
        focused("bande")
        press(Key.DirectionDown); focused("Titre1")
        press(Key.DirectionUp); focused("bande")
    }

    @Test fun enquantoOsEpisodiosChegamOFocoJaEstaEmAssistir() {
        I18n.init(ApplicationProvider.getApplicationContext())
        val full = data(false); val state = androidx.compose.runtime.mutableStateOf(SeriesDetailData(full.series, emptyList(), emptyList(), null, null, false, emptyMap(), emptySet(), null, full.trailerUrl, emptyMap(), loading = true))
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(AppLang.French), LocalStrings provides stringsFor(AppLang.French)) {
                val inputMode = LocalInputModeManager.current
                SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                SeriesDetailTvContent(state.value, {}, {}, {}, {}, {}, {}, "Télécharger", {}, favorite = {}, trakt = {})
            }
        }
        rule.waitForIdle(); rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        focused("Regarder")
        rule.runOnIdle { state.value = SeriesDetailData(full.series, full.episodes, full.seasons, 1, full.episodes.first(), false, emptyMap(), emptySet(), null, full.trailerUrl, emptyMap(), loading = false) }
        rule.waitForIdle(); rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        focused("S1"); press(Key.DirectionDown); focused("Titre1")
        // Sem episódio nenhum : o foco passa para o primeiro botão que sobrou.
        rule.runOnIdle { state.value = SeriesDetailData(full.series, emptyList(), emptyList(), null, null, false, emptyMap(), emptySet(), null, full.trailerUrl, emptyMap(), loading = false) }
        rule.waitForIdle(); rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        focused("bande")
    }

    @Test fun ordemDeCimaParaBaixo() {
        show(false, seasonCount = 4, active = 2)
        press(Key.DirectionDown); focused("Titre1"); visible()
        press(Key.DirectionDown); focused("Télécharger"); visible()
        press(Key.DirectionDown); focused("Mara"); visible()
        press(Key.DirectionUp); focused("Télécharger")
        press(Key.DirectionUp); focused("Titre1")
        press(Key.DirectionUp); focused("Saison 2", exact = true); visible()
        press(Key.DirectionUp); focused("bande"); visible()
    }

    @Test fun dezTemporadasTodasAlcancaveis() {
        show(false, seasonCount = 10, active = 1)
        press(Key.DirectionDown); press(Key.DirectionUp)
        focused("Saison 1", exact = true)
        for (n in 2..10) { press(Key.DirectionRight); focused("Saison $n", exact = true) }
        for (n in 9 downTo 1) { press(Key.DirectionLeft); focused("Saison $n", exact = true) }
        press(Key.DirectionDown); focused("Titre1")
    }
}
