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
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.runtime.mutableStateOf
import com.ultratv.tv.nativeapp.data.sport.GameOfDay
import com.ultratv.tv.nativeapp.data.sport.LeagueMatch
import com.ultratv.tv.nativeapp.data.sport.MatchState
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

/** Banner do Início: ordem, troca pelo controle e imagens em `build/outputs/ui-v2/`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class HomeBannerTest {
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
    private val last = ChannelCardUi(canal(1, "Cine Um"), "Maré Alta")
    private fun jogo(live: Boolean) = GameOfDay(LeagueMatch("1", 0L, null, "Azul", "Verde", null, null, 2, 1, if (live) MatchState.LIVE else MatchState.PRE, "62", null), "Brasileirão Série A", canal(2, "Canal Arena"), live)
    private fun filme(id: Long, nome: String, arte: String? = null) = NowMovieUi(canal(id, "Cine $id"), com.ultratv.tv.nativeapp.ui.catalog.PosterItem(id, nome, null, 2024, 8.2), "22:15", arte)
    private val serie = HeroItem(HeroItem.Kind.SERIES, 9, "Serra do Silêncio", 2025, "Drama", 8.6, null, null, plot = "Um guia de montanha descobre que a trilha que ele abriu esconde a história da própria família.")
    private val destaque = serie.copy(id = 10, title = "Destaque da lista")
    private val semana = WeekUi(true, serie)

    @Test fun ordem_e_limite() {
        assertEquals(listOf("last", "game", "now", "title"), homeBanners(last, jogo(true), listOf(filme(3, "Órbita")), semana, destaque).map { it.key })
        assertEquals("sem último canal, o destaque abre", listOf("title", "game"), homeBanners(null, jogo(true), emptyList(), semana, destaque).map { it.key })
        assertEquals("ainda procurando o da semana: não mostra outro para trocar depois", listOf("last"), homeBanners(last, null, emptyList(), WeekUi(), destaque).map { it.key })
        assertEquals("Destaque da lista", (homeBanners(last, null, emptyList(), WeekUi(true), destaque).last() as HomeBanner.Title).h.title)
    }

    @Test fun filme_no_ar_nao_repete_o_ultimo_canal_e_prefere_o_que_tem_arte() {
        val b = homeBanners(last, null, listOf(filme(1, "Maré Alta", "a"), filme(3, "Sem arte"), filme(4, "Órbita", "b")), WeekUi(true), null)
        assertEquals("Órbita", (b[1] as HomeBanner.OnNow).m.poster.title)
    }

    @Test fun com_o_foco_no_cartao_quem_chega_depois_espera() {
        val antes = homeBanners(last, null, listOf(filme(3, "Órbita")), semana, null)
        val depois = homeBanners(last, jogo(true), listOf(filme(3, "Órbita")), semana, null)
        assertEquals(listOf("last", "now", "title"), holdOrder(antes.map { it.key }, depois).map { it.key })
        assertEquals("o que saiu do ar não fica", listOf("last", "title"), holdOrder(antes.map { it.key }, homeBanners(last, null, emptyList(), semana, null)).map { it.key })
    }

    @Test fun serie_num_dia_filme_no_outro_e_os_cinco_se_revezam() {
        assertEquals(listOf(true, false, true), listOf(100L, 101L, 102L).map(::weekIsSeries))
        val l = (1..8).toList()
        assertEquals(setOf(1, 2, 3, 4, 5), (0L..9L).map { weekPick(l, it).first() }.toSet())
        assertEquals(emptyList<Int>(), weekPick(emptyList<Int>(), 3))
    }

    /** Canais, capas e Top 10 com o mesmo espaço; a capa em foco diz o nome sobre ela. */
    @Test fun fileiras_com_o_mesmo_espaco() {
        fun capa(id: Long, nome: String) = PosterCardUi("m-$id", com.ultratv.tv.nativeapp.ui.catalog.PosterItem(id, nome, null, 2024, 8.1), false, com.ultratv.tv.nativeapp.data.tmdb.TmdbKind.MOVIE)
        val capas = listOf("Vale Escuro", "A Travessia do Mar de Areia", "Linha 9", "Órbita", "Cidade de Vidro", "O Farol").mapIndexed { i, n -> capa(i + 1L, n) }
        show {
            val clock = remember { mutableLongStateOf(0L) }
            val extras = remember { mutableStateOf(emptyMap<String, HeroExtras>()) }
            HomeTvContent(
                slot = HomeTopSlot.NONE, hero = null, heroExtras = extras,
                rows = HomeRows(channels = listOf(last, ChannelCardUi(canal(2, "Canal Arena"), "Azul x Verde", null, 0.5f, "Mesa redonda", "21:50")), tmdbMovies = capas, top10 = capas.map { it.copy(key = "t" + it.key) }),
                clock = clock, sportOn = false, sportLive = null, heroFocusDone = true, onHeroFocused = {},
                playHistory = {}, openPoster = {}, playChannel = {}, onShortcut = {}, onGoSport = {}, onWatchHero = {}, onInfoHero = {}, emptyTop = {}, sportRow = { _, _ -> },
            )
        }
        save("fileiras-tv-pt.png")
        press(Key.DirectionDown); press(Key.DirectionDown); press(Key.DirectionRight)
        rule.onAllNodes(androidx.compose.ui.test.hasText("2024 · ★ 8.1")).let { assertEquals("só a capa em foco", 1, it.fetchSemanticsNodes().size) }
        save("fileiras-foco-tv-pt.png")
        press(Key.DirectionDown); save("fileiras-top10-tv-pt.png")
    }

    private var jogoAberto = 0
    private var voltar: androidx.activity.OnBackPressedDispatcher? = null
    private var canalAberto: String? = null
    private fun banner(list: List<HomeBanner>) = show {
        voltar = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
        val foco = remember { mutableStateOf(false) }
        val clock = remember { mutableLongStateOf(0L) }
        val extras = remember { mutableStateOf(emptyMap<String, HeroExtras>()) }
        Box(Modifier.padding(80.design)) {
            HomeBanners(list, false, extras, false, clock, !foco.value, { foco.value = true }, {}, true, Modifier.fillMaxSize().then(Modifier.padding(bottom = 520.design)), onPlay = { canalAberto = it.title }, onGame = { jogoAberto++ }, onWatch = {}, onInfo = {})
        }
    }
    private fun press(k: Key) { rule.onRoot().performKeyInput { pressKey(k) }; rule.waitForIdle(); rule.mainClock.advanceTimeBy(500); rule.waitForIdle() }

    @Test fun o_cartao_traz_o_proximo_e_voltar_volta_ao_primeiro() {
        banner(homeBanners(last, null, listOf(filme(3, "Órbita")), semana, null))
        press(Key.ShiftLeft)
        rule.onNodeWithText("Continuar").assertIsFocused(); save("banner-continuar-tv-pt.png")
        press(Key.DirectionRight); press(Key.Enter)
        rule.onNodeWithText("Assistir no canal").assertIsFocused(); save("banner-filme-tv-pt.png")
        press(Key.DirectionRight); press(Key.Enter)
        rule.onNodeWithText("Assistir").assertIsFocused(); save("banner-serie-tv-pt.png")
        rule.runOnUiThread { voltar!!.onBackPressed() }
        rule.waitForIdle(); rule.mainClock.advanceTimeBy(500); rule.waitForIdle()
        rule.onNodeWithText("Continuar").assertIsFocused()
    }

    @Test fun jogo_ao_vivo_abre_direto_e_avancar_troca_o_banner() {
        banner(homeBanners(last, jogo(true), emptyList(), semana, null))
        press(Key.ShiftLeft)
        press(Key.DirectionRight); press(Key.Enter)
        assertEquals("OK no jogo ao vivo abre o canal", 1, jogoAberto)
        rule.onNodeWithText("Continuar").assertExists()
        press(Key.MediaFastForward)
        rule.onNodeWithText("Assistir ao jogo").assertIsFocused(); save("banner-jogo-tv-pt.png")
        press(Key.MediaRewind); rule.onNodeWithText("Continuar").assertIsFocused()
    }

    @Test fun jogo_que_ainda_vai_comecar_vem_para_o_banner() {
        banner(homeBanners(last, jogo(false), emptyList(), semana, null))
        press(Key.ShiftLeft); press(Key.DirectionRight); press(Key.Enter)
        assertEquals(0, jogoAberto)
        rule.onNodeWithText("Ver em Esportes").assertIsFocused()
    }
}
