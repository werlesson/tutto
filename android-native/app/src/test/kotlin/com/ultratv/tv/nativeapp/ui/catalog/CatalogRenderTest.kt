package com.ultratv.tv.nativeapp.ui.catalog

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.repo.PosterTag
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.ui.design.DIcon
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.Ux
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

/**
 * Rendu du catalogue Films / Séries (disposition TV v2) avec des données fictives, écrit en PNG sous `build/outputs/ui-v2/`.
 * Fenêtre 960 x 540 dp à 2,0 (= 1920 x 1080 px).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class CatalogRenderTest {
    @get:Rule val rule = createComposeRule()

    private val outDir = File("build/outputs/ui-v2").also { it.mkdirs() }

    private fun posters(prefix: String, n: Int) = (1..n).map { i ->
        PosterItem(
            id = (prefix.hashCode() + i).toLong(), title = "$prefix $i", poster = null, year = 2015 + i % 10, rating = 6.0 + (i % 4) * 0.7,
            lang = if (i % 3 == 0) "FR" else "", watched = i == 4, progress = if (i == 2) 0.25f else if (i == 3) 0.6f else 0f,
            tags = when (i) {
                1 -> listOf(PosterTag.NEW, PosterTag.DUBBED, PosterTag.UHD)
                2 -> listOf(PosterTag.SUBBED)
                4 -> listOf(PosterTag.DUAL)
                5 -> listOf(PosterTag.NEW)
                6 -> listOf(PosterTag.UHD)
                else -> emptyList()
            },
        )
    }

    /** Arte de teste 1280 × 720 : moldura vermelha na borda e um círculo em cada canto. Se algo for cortado, a foto mostra. */
    private fun testArt(): String {
        val b = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        c.drawColor(0xFF2A5D8F.toInt())
        p.color = 0xFFF2C14E.toInt(); for (x in listOf(90f, 640f, 1190f)) for (y in listOf(90f, 360f, 630f)) c.drawCircle(x, y, 60f, p)
        p.style = android.graphics.Paint.Style.STROKE; p.strokeWidth = 16f; p.color = 0xFFE0473E.toInt(); c.drawRect(8f, 8f, 1272f, 712f, p)
        val f = File.createTempFile("arte", ".png"); f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return f.absolutePath
    }

    private fun render(lang: AppLang, light: Boolean, series: Boolean, file: String, art: com.ultratv.tv.nativeapp.data.repo.CatalogRepository.FeaturedArt? = null, browse: String? = null, top10: Boolean = false) {
        I18n.init(ApplicationProvider.getApplicationContext())
        val pt = lang == AppLang.PortugueseBr
        val chips = if (pt) listOf(CategoryChip("action", "Lançamentos", 120), CategoryChip("comedie", "Comédia", 90), CategoryChip("familial", "Família", 60))
            else listOf(CategoryChip("action", "Action", 120), CategoryChip("comedie", "Comédie", 90), CategoryChip("familial", "Familial", 60))
        val data = chips.associate { it.remoteId to posters(if (series) "Série ${it.name}" else if (pt) "Filme ${it.name}" else "Film ${it.name}", 8) }
        val focus = FocusRequester()
        val previous = Ux.themeLight
        Ux.themeLight = light
        try {
            rule.setContent {
                CompositionLocalProvider(LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang), LocalTouch provides false) {
                    val inputMode = androidx.compose.ui.platform.LocalInputModeManager.current
                    androidx.compose.runtime.SideEffect { inputMode.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
                    val D = LocalDs.current
                    Box(Modifier.fillMaxSize().background(Ux.Bg)) {
                        val hero = remember { heroOf(data.getValue("action").first()).copy(synopsis = if (pt) "Uma engenheira presa em uma estação à deriva tem seis horas para trazer a equipe de volta à Terra." else "Une ingénieure coincée dans une station en perdition a six heures pour ramener son équipage sur Terre.", art = art) }
                        CatalogRowsTv(
                            tabs = listOf(CatalogTabUi(null, D.allChip)) + chips.map { CatalogTabUi(it.remoteId, it.name) },
                            selectedKey = null, onTab = {}, filters = {},
                            hero = hero, featuredLabel = D.featured, watchLabel = D.watch, onWatch = {},
                            heroExtra = { Box(Modifier.size(30.dp).clip(CircleShape).background(Ux.Surface), contentAlignment = Alignment.Center) { DIcon(Icons.Heart, 12.dp, Ux.Text) } },
                            chips = if (top10) withTop10(chips, data.getValue("action"), "Top 10 de hoje") else chips, rankedRow = com.ultratv.tv.nativeapp.data.tmdb.TitleList.TODAY.id, labelOf = { it.name }, rowItems = { id -> data[id] ?: data.getValue("comedie") }, seeAllLabel = D.seeAll,
                            onOpen = {}, onSeeAll = {}, firstPoster = focus, onFirstPosterFocus = {},
                            artOf = browse?.let { u -> { _ -> com.ultratv.tv.nativeapp.data.repo.CatalogRepository.FeaturedArt(u, "Duas irmãs herdam um hotel na serra e descobrem que os hóspedes nunca foram embora.") } },
                        )
                    }
                }
            }
            rule.waitForIdle()
            // Mode clavier (télécommande), puis focus sur la première affiche comme à l'ouverture de l'écran.
            rule.onRoot().performKeyInput { pressKey(Key.ShiftLeft) }
            rule.waitForIdle()
            rule.runOnIdle { focus.requestFocus() }
            rule.waitForIdle()
            if (browse != null) {
                rule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }; rule.waitForIdle()
                rule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }; rule.waitForIdle()
                if (top10) assertTrue(rule.onAllNodesWithText("Top 10 de hoje").fetchSemanticsNodes().isNotEmpty()) else rule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }; rule.waitForIdle()
                rule.mainClock.advanceTimeBy(1_500); rule.waitForIdle()
                assertTrue(rule.onAllNodes(androidx.compose.ui.test.hasTestTag("catalog-browse")).fetchSemanticsNodes().isNotEmpty())
                val f = rule.onNode(androidx.compose.ui.test.isFocused()).fetchSemanticsNode().boundsInRoot
                assertTrue("capa em foco abaixo do painel e inteira na tela : $f", f.top >= 520f && f.bottom <= 1080f)
            }
            // A arte é decodificada fora da linha principal : espera o amarelo dela aparecer na metade direita.
            if ((art?.landscape ?: browse) != null) rule.waitUntil(15_000) {
                val b = rule.onRoot().captureToImage().asAndroidBitmap()
                (1000 until 1900 step 10).any { x -> (40 until 600 step 10).any { y -> val c = b.getPixel(x, y); android.graphics.Color.red(c) > 200 && android.graphics.Color.green(c) in 150..215 && android.graphics.Color.blue(c) < 110 } }
            }
            if (browse != null) { rule.mainClock.advanceTimeBy(600); rule.waitForIdle() }
            val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
            File(outDir, file).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            println("Catalogue capture : ${File(outDir, file).absolutePath} (${bmp.width}x${bmp.height})")
        } finally {
            Ux.themeLight = previous
        }
    }

    @Test fun capture_movies_tv_fr_dark() { render(AppLang.French, light = false, series = false, file = "movies-tv-fr-dark.png") }
    @Test fun capture_movies_tv_fr_light() { render(AppLang.French, light = true, series = false, file = "movies-tv-fr-light.png") }
    @Test fun capture_series_tv_fr_dark() { render(AppLang.French, light = false, series = true, file = "series-tv-fr-dark.png") }

    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun capture_tv_pt_filmes() { render(AppLang.PortugueseBr, light = false, series = false, file = "filmes-tv-pt.png") }
    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun capture_tv_pt_series() { render(AppLang.PortugueseBr, light = false, series = true, file = "series-tv-pt.png") }

    /** A arte do destaque aparece inteira : borda e cantos à vista, sem recorte. */
    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun capture_tv_pt_arte_inteira() =
        render(AppLang.PortugueseBr, light = false, series = true, file = "destaque-arte-tv-pt.png", art = com.ultratv.tv.nativeapp.data.repo.CatalogRepository.FeaturedArt(testArt(), null))

    /** Sem arte deitada : a capa inteira, com o nome quando nem capa há. */
    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun capture_tv_pt_sem_arte() =
        render(AppLang.PortugueseBr, light = false, series = true, file = "destaque-capa-tv-pt.png", art = com.ultratv.tv.nativeapp.data.repo.CatalogRepository.FeaturedArt(null, null))

    /** Com o foco numa fileira, o alto da tela mostra o título em foco e a arte dele. */
    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun capture_tv_pt_acompanha_o_foco() =
        render(AppLang.PortugueseBr, light = false, series = true, file = "fundo-acompanha-tv-pt.png", browse = testArt())

    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun capture_tv_pt_top10() { render(AppLang.PortugueseBr, light = false, series = false, file = "filmes-top10-tv-pt.png", browse = testArt(), top10 = true) }

    @Test fun capture_dimensions() {
        render(AppLang.French, light = false, series = false, file = "movies-tv-fr-dark.png")
        val bmp = rule.onRoot().captureToImage()
        assertEquals(1920, bmp.width); assertEquals(1080, bmp.height)
        assertTrue(File(outDir, "movies-tv-fr-dark.png").length() > 10_000)
    }

    @Test fun capture_movies_tv_en_dark() { render(AppLang.English, light = false, series = false, file = "movies-tv-en-dark.png") }
    @Test fun capture_series_tv_en_dark() { render(AppLang.English, light = false, series = true, file = "series-tv-en-dark.png") }
}
