@file:Suppress("UnusedImport")

package com.ultratv.tv.nativeapp.data.tmdb

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.db.MovieEntity
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import com.ultratv.tv.nativeapp.data.db.UltraDb
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.profile.InMemoryProfileStateStore
import com.ultratv.tv.nativeapp.data.profile.ProfileEntity
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import com.ultratv.tv.nativeapp.ui.home.becauseSeeds
import com.ultratv.tv.nativeapp.data.db.ProviderDao
import com.ultratv.tv.nativeapp.data.repo.CatalogRepository
import com.ultratv.tv.nativeapp.data.stalker.StalkerClient
import com.ultratv.tv.nativeapp.data.stalker.StalkerEndpointStore
import com.ultratv.tv.nativeapp.data.xtream.XtreamClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Ranking do TMDB cruzado com o catálogo local, com o banco de verdade em memória ; só a rede é inventada. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TrendingRepositoryTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var db: UltraDb
    private lateinit var catalog: CatalogRepository
    private lateinit var repo: TrendingRepository
    private lateinit var tmdb: TmdbRepository
    private var calls = 0
    private var fail = false
    private val lists = ArrayList<TitleList>()
    private val asked = ArrayList<String>()
    private val films = mapOf(
        "Maré Alta" to TmdbFilm("Maré Alta", 2019, "/m.jpg", 7.1, 90), "A Travessia" to TmdbFilm("A Travessia", 2015, "/t.jpg", 8.2, 5_000),
        "Grande Noite" to TmdbFilm("Grande Noite", 2001, "/g.jpg", 9.0, 60),
    )
    private var ranking = listOf(credit("Costa Norte", 2024), credit("The Lighthouse Keepers", 2023, "O Farol"), credit("Fora da Lista", 2025))

    private fun credit(original: String, year: Int?, title: String = original) = PersonCredit(true, title, original.takeIf { it != title }, year)
    private fun series(rid: String, name: String, year: Int? = null, cat: String? = "c1") =
        SeriesEntity(providerId = 1, remoteId = rid, name = name, poster = "http://p/$rid", categoryId = cat, year = year, rating = null, plot = null)

    private val api = object : TmdbApi {
        override fun isEnabled() = true
        override suspend fun searchId(kind: TmdbKind, query: TmdbQuery, lang: String): Int? = 7
        override suspend fun details(kind: TmdbKind, id: Int, lang: String): TmdbDetails? = TmdbDetails(id, "R", "/p.jpg", "/b.jpg", 8.0, listOf("A"), null, "pt", imdbId = null, tvdbId = null)
        override suspend fun related(kind: TmdbKind, id: Int, lang: String) = ranking
        override suspend fun list(kind: TmdbKind, list: TitleList, lang: String): List<PersonCredit> { calls++; lists += list; if (fail) throw java.io.IOException("x"); return ranking }
        override suspend fun film(query: TmdbQuery, lang: String): TmdbFilm? { asked += query.title; if (fail) throw java.io.IOException("x"); return films[query.title] }
    }

    @Before fun setUp() {
        File(ctx.cacheDir, "tmdb_listas").deleteRecursively(); File(ctx.cacheDir, "tmdb_programacao.json").delete()
        db = Room.inMemoryDatabaseBuilder(ctx, UltraDb::class.java).allowMainThreadQueries().build()
        runBlocking { db.profileDao().insert(ProfileEntity(name = "Principal", color = 1, initial = "P")) }
        val profiles = ProfileRepository(db.profileDao(), InMemoryProfileStateStore(), CoroutineScope(Dispatchers.Default))
        tmdb = TmdbRepository(api, db.tmdbDao(), UserPreferencesStore(ctx, profiles), TmdbExternalIdsStore(ctx))
        val ok = OkHttpClient()
        catalog = CatalogRepository(
            providerDao = ProviderDao(db.providerDao()), channelDao = db.channelDao(), movieDao = db.movieDao(), seriesDao = db.seriesDao(),
            episodeDao = db.episodeDao(), categoryDao = db.categoryDao(), favoriteDao = db.favoriteDao(), epgDao = db.epgDao(),
            vodInfoDao = db.vodInfoDao(), genreDao = db.genreDao(), tmdb = tmdb, xtream = XtreamClient(ok),
            stalker = StalkerClient(ok, StalkerEndpointStore.inMemory()), profiles = profiles,
        )
        repo = TrendingRepository(api, tmdb, catalog, ctx)
        runBlocking {
            db.seriesDao().upsertAll(listOf(
                series("a", "O Farol (2023) [L]"), series("b", "Costa Norte 4K", 2024), series("c", "Costa Norte", 1987),
                series("d", "Costa Norte do Brasil", 2024), series("e", "Vale Escuro", 2020),
            ))
        }
    }

    @After fun tearDown() = db.close()

    @Test fun so_o_que_existe_na_lista_na_ordem_do_ranking() = runBlocking {
        assertEquals(listOf("b", "a"), repo.series(1, 20) { true }.map { it.remoteId })
    }

    @Test fun mais_bem_avaliados_seguem_o_ranking_de_notas_do_tmdb() = runBlocking {
        assertEquals(listOf("b", "a"), repo.seriesTop(1, 15) { true }.map { it.remoteId })
        assertEquals(listOf(TitleList.TOP), lists)
        assertEquals(listOf("b"), repo.seriesTop(1, 1) { true }.map { it.remoteId })
        assertEquals("a segunda leitura usa o ranking guardado", 1, calls)
    }

    @Test fun o_que_o_perfil_nao_ve_fica_de_fora() = runBlocking {
        assertEquals(listOf("a"), repo.series(1, 20) { it.remoteId != "b" }.map { it.remoteId })
    }

    @Test fun uma_consulta_por_12_horas_e_o_guardado_serve_sem_internet() = runBlocking {
        val h = 3_600_000L; val t0 = 1_000 * h
        repo.titles(TmdbKind.TV, now = t0); repo.titles(TmdbKind.TV, now = t0 + 11 * h)
        assertEquals(1, calls)
        fail = true
        assertEquals(3, repo.titles(TmdbKind.TV, now = t0 + 13 * h).size)
        assertEquals(2, calls)
        assertTrue(repo.titles(TmdbKind.TV, now = t0 + 8 * 24 * h).isEmpty())
    }

    @Test fun ranking_do_dia_vence_em_3_horas_e_nao_passa_de_um_dia() = runBlocking {
        val h = 3_600_000L; val t0 = 1_000 * h
        repo.titles(TmdbKind.MOVIE, TitleList.TODAY, t0); repo.titles(TmdbKind.MOVIE, TitleList.TODAY, t0 + 2 * h)
        assertEquals(1, calls)
        fail = true
        assertEquals(3, repo.titles(TmdbKind.MOVIE, TitleList.TODAY, t0 + 4 * h).size)
        assertEquals(2, calls)
        assertTrue(repo.titles(TmdbKind.MOVIE, TitleList.TODAY, t0 + 25 * h).isEmpty())
    }

    @Test fun conferencia_conta_so_o_que_o_perfil_ve() = runBlocking {
        val p = com.ultratv.tv.nativeapp.data.db.ProviderEntity(id = 1, name = "L", kind = "M3U", baseUrl = "", username = "", password = "")
        val check = ListCheck(api, tmdb, repo, db.movieDao(), db.seriesDao(), XtreamClient(OkHttpClient()))
        val r = check.run(p, { true }, { it.remoteId != "b" }, pauseMs = 0) {}
        val week = r.counts.first { it.list == TitleList.WEEK && it.kind == TmdbKind.TV }
        assertEquals(1 to 3, week.found to week.total)
        assertEquals(4, r.checked); assertEquals(4, r.none); assertNull(r.seriesIds)
        assertEquals(TmdbKind.entries.toSet(), r.counts.filter { it.list == TitleList.TODAY }.map { it.kind }.toSet())
    }

    @Test fun series_parecidas_sem_a_propria() = runBlocking {
        val (title, found) = catalog.similarSeries(1, "a", 12)!!
        assertEquals("O Farol", title)
        assertEquals(listOf("b"), found.map { it.remoteId })
        assertNull(catalog.similarSeries(1, "nao-existe", 12))
    }

    @Test fun lista_inteira_vai_saindo_aos_poucos() = runBlocking {
        ranking = listOf(credit("O Farol", 2023)) + (1..60).map { credit("Nada $it", 2020) } + credit("Costa Norte", 2024)
        val steps = repo.allSeries(1, TitleList.NETFLIX) { true }.toList()
        assertEquals(listOf(false, true), steps.map { it.done })
        assertEquals(listOf("a"), steps.first().items.map { it.remoteId })
        assertEquals(listOf("a", "b"), steps.last().items.map { it.remoteId })
    }

    @Test fun cada_tipo_tem_as_suas_listas() {
        assertTrue(TitleList.CINEMA !in TitleList.forKind(TmdbKind.TV)); assertTrue(TitleList.NEW_EPISODE !in TitleList.forKind(TmdbKind.MOVIE))
        TmdbKind.entries.forEach { assertEquals(TitleList.TODAY, TitleList.forKind(it).first()) }
        TitleList.entries.forEach { assertEquals(it, TitleList.of(it.id)) }
        assertNull(TitleList.of("12")); assertNull(TitleList.of(null))
    }

    @Test fun filmes_no_ar_reconhecidos_pelo_guia() = runBlocking {
        val now = 1_800_000_000_000L; val min = 60_000L
        db.categoryDao().upsertAll(listOf(com.ultratv.tv.nativeapp.data.db.CategoryEntity(providerId = 1, remoteId = "f", kind = "LIVE", name = "FILMES E SÉRIES")))
        fun ch(id: Long, name: String, cat: String) = com.ultratv.tv.nativeapp.data.db.ChannelEntity(id = id, providerId = 1, remoteId = "c$id", name = name, logo = null, categoryId = cat, streamUrl = "u")
        db.channelDao().upsertAll(listOf(ch(1, "Canal Um HD", "f"), ch(2, "Canal Aberto", "g"), ch(3, "Canal Dois", "f"), ch(4, "Outro Aberto", "g")))
        fun e(c: Long, t: String, from: Long, to: Long) = com.ultratv.tv.nativeapp.data.db.EpgEntity(channelId = c, title = t, description = null, startMs = now + from * min, endMs = now + to * min)
        db.epgDao().upsertAll(listOf(
            e(1, "Filme: Maré Alta", -30, 80), e(2, "A Travessia (2015)", -10, 120), e(3, "Maré Alta", -30, 80),
            e(4, "Grande Noite", -10, 140), e(2, "Jornal", 120, 150), e(1, "Telejornal", 80, 110),
        ))
        val r = NowMoviesRepository(api, tmdb, db.epgDao(), db.channelDao(), db.categoryDao(), ctx)
        val got = r.load(1, 20, now) { true }
        // « Grande Noite » é um programa de canal aberto : o filme de mesmo nome é pouco conhecido, então não vale.
        assertEquals(listOf("A Travessia", "Maré Alta"), got.map { it.film.title })
        assertEquals(listOf("A Travessia", "Grande Noite", "Maré Alta"), asked.sorted())
        fail = true
        assertEquals("respostas guardadas", 2, NowMoviesRepository(api, tmdb, db.epgDao(), db.channelDao(), db.categoryDao(), ctx).load(1, 20, now) { true }.size)
        assertEquals(1, r.load(1, 20, now) { it.id != 2L }.size)
    }

    @Test fun filme_pelo_nome_exato_e_mais_votado() {
        val j = """{"results":[{"title":"A Travessia 2","release_date":"2020-01-01","vote_count":9000,"vote_average":7},{"title":"A Travessia","release_date":"1980-01-01","vote_count":5,"vote_average":5},{"title":"A travessia","release_date":"2015-09-30","poster_path":"/x.jpg","vote_count":5000,"vote_average":7.4}]}"""
        assertEquals(2015, TmdbParser.film(j, TmdbQuery("A Travessia", null))!!.year)
        assertEquals(1980, TmdbParser.film(j, TmdbQuery("A Travessia", 1981))!!.year)
        assertNull(TmdbParser.film(j, TmdbQuery("Outra", null)))
    }

    @Test fun ranking_guardado_ida_e_volta() {
        val s = TrendingCodec.decode(TrendingCodec.encode(5, listOf(credit("A", null), credit("B", 2020, "C"))), true)!!
        assertEquals(5L, s.at); assertEquals(listOf(credit("A", null), credit("B", 2020, "C")), s.titles)
        assertNull(TrendingCodec.decode("{quebrado", true))
    }

    @Test fun sugestoes_partem_do_que_foi_visto_por_ultimo() {
        fun h(kind: String, at: Long, parent: String? = null) = WatchHistoryEntity(providerId = 1, kind = kind, remoteId = "$kind$at", title = "t", poster = null, streamUrl = "u", watchedAt = at, parentRemoteId = parent)
        assertEquals(listOf("EPISODE", "MOVIE"), becauseSeeds(h("MOVIE", 1), h("EPISODE", 2, "s")).map { it.kind })
        assertEquals(listOf("MOVIE", "EPISODE"), becauseSeeds(h("MOVIE", 3), h("EPISODE", 2, "s")).map { it.kind })
        assertEquals(listOf("MOVIE"), becauseSeeds(h("MOVIE", 1), h("EPISODE", 2)).map { it.kind })
        assertTrue(becauseSeeds(null, null).isEmpty())
    }
}
