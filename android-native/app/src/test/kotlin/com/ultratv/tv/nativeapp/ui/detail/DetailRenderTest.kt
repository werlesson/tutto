package com.ultratv.tv.nativeapp.ui.detail

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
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
import com.ultratv.tv.nativeapp.ui.design.Ux
import org.junit.After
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
 * Rendu des fiches film et série (interface v2) avec des données fictives neutres, écrit en PNG sous `build/outputs/ui-v2/`.
 * Fenêtre TV : 960 × 540 dp à 2,0 (= 1920 × 1080 px, la densité normalisée de l'appli).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class DetailRenderTest {
    /** Langue de l'interface du rendu (variantes anglaises pour le README et le site en anglais). */
    private var lang: AppLang = AppLang.French
    private fun tr(fr: String, en: String, pt: String = en) = when (lang) { AppLang.English -> en; AppLang.PortugueseBr -> pt; else -> fr }
    @get:Rule val rule = createComposeRule()

    private val outDir = File("build/outputs/ui-v2").also { it.mkdirs() }

    @After fun resetTheme() { Ux.themeLight = false }

    private fun capture(file: String, light: Boolean, content: @androidx.compose.runtime.Composable () -> Unit): Int {
        I18n.init(ApplicationProvider.getApplicationContext())
        Ux.themeLight = light
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang)) {
                // Mode clavier (télécommande) : sans lui, les éléments cliquables ne prennent pas le focus.
                val inputMode = LocalInputModeManager.current
                SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                content()
            }
        }
        rule.waitForIdle()
        rule.onRoot().performKeyInput { pressKey(Key.ShiftLeft) }
        rule.waitForIdle()
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, file).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("Fiche capture : ${File(outDir, file).absolutePath} (${bmp.width}x${bmp.height})")
        return bmp.width
    }

    private fun movieModel(logo: String? = null) = MovieDetailTvModel(
        title = "Orbite basse", backdrop = null, poster = null,
        chips = listOf("2024", "Science-fiction", "Thriller", "4K", "VF"),
        ratings = listOf(RatingCell("7,6", "IMDb"), RatingCell("88 %", "Rotten Tomatoes"), RatingCell("2 h 06", tr("Durée", "Runtime", "Duração"))),
        synopsis = tr("Une ingénieure coincée dans une station orbitale en perdition a six heures pour ramener son équipage sur Terre, alors que les communications avec le sol se coupent une à une.", "Une ingénieure coincée dans une station orbitale en perdition a six heures pour ramener son équipage sur Terre, alors que les communications avec le sol se coupent une à une.", "Uma engenheira presa em uma estação orbital à deriva tem seis horas para trazer a equipe de volta à Terra, enquanto as comunicações com o solo caem uma a uma."),
        skeleton = false, primaryLabel = tr("Reprendre à 31:12", "Resume at 31:12", "Continuar de 31:12"), fromStartLabel = tr("Depuis le début", "From the start", "Do início"), trailerLabel = tr("Bande-annonce", "Trailer", "Trailer"),
        progress = 0.25f, progressLine = tr("Reprendre à 31:12 · 94 min restantes", "Resume at 31:12 · 94 min left", "Parou em 31:12 · faltam 94 min"),
        cast = listOf(
            CastUi("Nora Valin", "Elsa", null), CastUi("Tom Reyes", "Malik", null), CastUi("Ana Kiel", null, null),
            CastUi("Jo Bram", null, null), CastUi("Lou Marez", null, null), CastUi("Sam Doré", tr("Réalisation", "Director", "Direção"), null),
        ),
        castTitle = tr("Distribution", "Cast", "Elenco"), backDescription = tr("Retour", "Back", "Voltar"), logo = logo,
    )

    private fun renderMovie(file: String, light: Boolean, logo: String? = null): Int = capture(file, light) {
        val req = remember { FocusRequester() }
        MovieDetailTv(
            m = movieModel(logo), onPrimary = {}, onFromStart = {}, onTrailer = {}, onBack = {}, onOpenPerson = {},
            playRequester = req, onPlayFocusChanged = {}, favorite = { V2IconButton("M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.5-7 10-7 10z", "Favori", {}) },
        )
    }

    /** Paisagem de teste, clara e escura, para ver se o texto fica legível por cima. */
    private fun landscapeArt(): String {
        val b = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.shader = android.graphics.LinearGradient(0f, 0f, 0f, 720f, intArrayOf(0xFF4F86A8.toInt(), 0xFFF0C27A.toInt(), 0xFFC2703A.toInt()), null, android.graphics.Shader.TileMode.CLAMP); c.drawRect(0f, 0f, 1280f, 720f, p); p.shader = null
        p.color = 0xFFFFF2CF.toInt(); c.drawCircle(880f, 210f, 90f, p)
        p.color = 0xFF7A3F2A.toInt(); c.drawPath(android.graphics.Path().apply { moveTo(0f, 520f); lineTo(420f, 380f); lineTo(760f, 540f); lineTo(1080f, 360f); lineTo(1280f, 470f); lineTo(1280f, 720f); lineTo(0f, 720f); close() }, p)
        return File.createTempFile("paisagem", ".png").also { f -> f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }.absolutePath
    }

    private fun seriesData(art: String? = null): SeriesDetailData {
        val series = SeriesEntity(
            backdrop = art,
            providerId = 1, remoteId = "s1", name = "Les Gardiens du phare", poster = null, categoryId = null, year = 2023, rating = 8.1,
            plot = tr("Sur une île coupée du monde, trois gardiens découvrent que le phare guide autre chose que des bateaux.", "Sur une île coupée du monde, trois gardiens découvrent que le phare guide autre chose que des bateaux.", "Em uma ilha isolada, três faroleiros descobrem que o farol guia mais do que barcos."),
            genre = "Drame", cast = "Mara Aubin, Yann Kerel, Léa Tanguy, Paul Guen, Sofia Ruiz, Noé Bastin",
        )
        val titles = if (lang == AppLang.PortugueseBr) listOf("O sinal", "Neblina", "A lanterna", "Maré baixa", "O registro") else listOf("Le signal", "Brouillard", "La lanterne", "Marée basse", "Le registre")
        val eps = titles.mapIndexed { i, t ->
            EpisodeEntity(
                seriesId = 1, remoteId = "e${i + 2}", season = 2, episode = i + 2, title = t, streamUrl = "", container = null,
                plot = tr("Une lumière répond à celle du phare, et personne ne sait d'où elle vient.", "Une lumière répond à celle du phare, et personne ne sait d'où elle vient.", "Uma luz responde à do farol, e ninguém sabe de onde ela vem."), duration = "49",
            )
        } + (1..3).map { n -> EpisodeEntity(seriesId = 1, remoteId = "a$n", season = 1, episode = n, title = "Pilote $n", streamUrl = "", container = null, plot = null) } +
            (1..3).map { n -> EpisodeEntity(seriesId = 1, remoteId = "c$n", season = 3, episode = n, title = "Final $n", streamUrl = "", container = null, plot = null) }
        val progress = mapOf(
            "e2" to WatchHistoryEntity(providerId = 1, kind = "EPISODE", remoteId = "e2", title = "Le signal", poster = null, streamUrl = "", positionMs = 2_940_000, durationMs = 2_940_000),
            "e3" to WatchHistoryEntity(providerId = 1, kind = "EPISODE", remoteId = "e3", title = "Brouillard", poster = null, streamUrl = "", positionMs = 3_060_000, durationMs = 3_060_000),
            "e4" to WatchHistoryEntity(providerId = 1, kind = "EPISODE", remoteId = "e4", title = "La lanterne", poster = null, streamUrl = "", positionMs = 1_300_000, durationMs = 2_900_000),
        )
        return SeriesDetailData(
            series = series, episodes = eps, seasons = listOf(1, 2, 3), activeSeason = 2, target = eps.first { it.remoteId == "e4" }, resuming = true,
            progress = progress, traktSeen = emptySet(), ratings = null, trailerUrl = "dQw4w9WgXcQ", downloads = emptyMap(), loading = false,
            // Ligne TVmaze (fictive) ; logo absent : le titre texte reste affiché.
            episodeLine = tr("Prochain épisode : S2 É7 · La relève · Demain", "Next episode: S2 E7 · The relief · Tomorrow", "Próximo episódio: T2 E7 · A troca · Amanhã"),
        )
    }

    private fun renderSeries(file: String, light: Boolean, art: String? = null): Int = capture(file, light) {
        SeriesDetailTvContent(
            data = remember { seriesData(art) }, onSeason = {}, onPlayTarget = {}, onPlayEpisode = {}, onOpenPerson = {}, onBack = {},
            onLongPressEpisode = {}, downloadLabel = tr("Télécharger la saison", "Download season", "Baixar temporada"), onDownloadSeason = {},
            favorite = { V2IconButton("M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.5-7 10-7 10z", "Favori", {}) }, trakt = {},
        )
    }

    @Test fun capture_film_tv_sombre() {
        assertEquals(1920, renderMovie("movie-detail-tv-dark.png", light = false))
        assertTrue(File(outDir, "movie-detail-tv-dark.png").length() > 10_000)
    }

    @Test fun capture_film_tv_clair() {
        assertEquals(1920, renderMovie("movie-detail-tv-light.png", light = true))
    }

    @Test fun capture_serie_tv_sombre() {
        assertEquals(1920, renderSeries("series-detail-tv-dark.png", light = false))
        assertTrue(File(outDir, "series-detail-tv-dark.png").length() > 10_000)
    }

    @Test fun logoIntrouvable_titreTexteConserve() {
        // Logo illisible (fichier absent) : le titre texte reste affiché, sans plantage.
        capture("movie-detail-tv-logo-fallback.png", light = false) {
            val req = remember { FocusRequester() }
            MovieDetailTv(
                m = MovieDetailTvModel(
                    title = "Orbite basse", backdrop = null, poster = null, chips = emptyList(), ratings = emptyList(), synopsis = null,
                    skeleton = false, primaryLabel = "Lecture", fromStartLabel = null, trailerLabel = "Bande-annonce", progress = 0f, progressLine = null,
                    cast = emptyList(), castTitle = "Distribution", backDescription = "Retour", logo = "file:///introuvable/logo.png",
                ),
                onPrimary = {}, onFromStart = {}, onTrailer = null, onBack = {}, onOpenPerson = {},
                playRequester = req, onPlayFocusChanged = {}, favorite = {},
            )
        }
        assertTrue(rule.onAllNodesWithText("Orbite basse").fetchSemanticsNodes().isNotEmpty())
    }

    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun capture_tv_pt_filme() { lang = AppLang.PortugueseBr; renderMovie("filme-detalhe-tv-pt.png", light = false) }
    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun capture_tv_pt_serie() { lang = AppLang.PortugueseBr; renderSeries("serie-detalhe-tv-pt.png", light = false) }

    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun capture_tv_pt_serie_com_arte() {
        lang = AppLang.PortugueseBr; renderSeries("serie-arte-tv-pt.png", light = false, art = landscapeArt())
        rule.waitUntil(15_000) { val b = rule.onRoot().captureToImage().asAndroidBitmap(); android.graphics.Color.red(b.getPixel(1320, 315)) > 220 }
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, "serie-arte-tv-pt.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Logo de teste : o nome desenhado em [color], fundo transparente. */
    private fun titleLogo(color: Int): String {
        val b = Bitmap.createBitmap(500, 180, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.color = color; p.textSize = 110f; p.isFakeBoldText = true; p.textSkewX = -0.2f
        c.drawText("ORBITA", 20f, 110f, p); c.drawRect(20f, 135f, 470f, 150f, p)
        return File.createTempFile("logo", ".png").also { f -> f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }.absolutePath
    }

    private fun waitLogo(file: String) {
        rule.waitUntil(15_000) { rule.onAllNodesWithContentDescription(movieModel().title).fetchSemanticsNodes().isNotEmpty() }
        rule.mainClock.advanceTimeBy(600); rule.waitForIdle()
        assertTrue("o texto deu lugar ao logo", rule.onAllNodesWithText(movieModel().title).fetchSemanticsNodes().isEmpty())
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, file).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun capture_tv_pt_filme_com_logo() {
        lang = AppLang.PortugueseBr; renderMovie("filme-logo-tv-pt.png", light = false, logo = titleLogo(android.graphics.Color.rgb(240, 190, 60))); waitLogo("filme-logo-tv-pt.png")
    }

    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun capture_tv_pt_filme_com_logo_preto() {
        lang = AppLang.PortugueseBr; renderMovie("filme-logo-preto-tv-pt.png", light = false, logo = titleLogo(android.graphics.Color.BLACK)); waitLogo("filme-logo-preto-tv-pt.png")
    }

    /** Depois de descer : temporadas e episódios em cima, arte escurecida. */
    @Test @Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi") fun capture_tv_pt_serie_episodios() {
        lang = AppLang.PortugueseBr; renderSeries("serie-episodios-tv-pt.png", light = false)
        rule.mainClock.advanceTimeBy(1_500); rule.waitForIdle()
        rule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        rule.waitForIdle(); rule.mainClock.advanceTimeBy(1_000); rule.waitForIdle()
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, "serie-episodios-tv-pt.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun capture_film_tv_en() { lang = AppLang.English; renderMovie("movie-detail-tv-en.png", light = false) }
    @Test fun capture_serie_tv_en() { lang = AppLang.English; renderSeries("series-detail-tv-en.png", light = false) }
}
