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
    private var calls = 0
    private var fail = false
    private var ranking = listOf(credit("Costa Norte", 2024), credit("The Lighthouse Keepers", 2023, "O Farol"), credit("Fora da Lista", 2025))

    private fun credit(original: String, year: Int?, title: String = original) = PersonCredit(true, title, original.takeIf { it != title }, year)
    private fun series(rid: String, name: String, year: Int? = null, cat: String? = "c1") =
        SeriesEntity(providerId = 1, remoteId = rid, name = name, poster = "http://p/$rid", categoryId = cat, year = year, rating = null, plot = null)

    private val api = object : TmdbApi {
        override fun isEnabled() = true
        override suspend fun searchId(kind: TmdbKind, query: TmdbQuery, lang: String): Int? = 7
        override suspend fun details(kind: TmdbKind, id: Int, lang: String): TmdbDetails? = TmdbDetails(id, "R", "/p.jpg", "/b.jpg", 8.0, listOf("A"), null, "pt", imdbId = null, tvdbId = null)
        override suspend fun related(kind: TmdbKind, id: Int, lang: String) = ranking
        override suspend fun trending(kind: TmdbKind, lang: String): List<PersonCredit> { calls++; if (fail) throw java.io.IOException("x"); return ranking }
    }

    @Before fun setUp() {
        File(ctx.cacheDir, "tmdb_trending").deleteRecursively()
        db = Room.inMemoryDatabaseBuilder(ctx, UltraDb::class.java).allowMainThreadQueries().build()
        runBlocking { db.profileDao().insert(ProfileEntity(name = "Principal", color = 1, initial = "P")) }
        val profiles = ProfileRepository(db.profileDao(), InMemoryProfileStateStore(), CoroutineScope(Dispatchers.Default))
        val tmdb = TmdbRepository(api, db.tmdbDao(), UserPreferencesStore(ctx, profiles), TmdbExternalIdsStore(ctx))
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

    @Test fun o_que_o_perfil_nao_ve_fica_de_fora() = runBlocking {
        assertEquals(listOf("a"), repo.series(1, 20) { it.remoteId != "b" }.map { it.remoteId })
    }

    @Test fun uma_consulta_por_12_horas_e_o_guardado_serve_sem_internet() = runBlocking {
        val h = 3_600_000L; val t0 = 1_000 * h
        repo.titles(TmdbKind.TV, t0); repo.titles(TmdbKind.TV, t0 + 11 * h)
        assertEquals(1, calls)
        fail = true
        assertEquals(3, repo.titles(TmdbKind.TV, t0 + 13 * h).size)
        assertEquals(2, calls)
        assertTrue(repo.titles(TmdbKind.TV, t0 + 8 * 24 * h).isEmpty())
    }

    @Test fun series_parecidas_sem_a_propria() = runBlocking {
        val (title, found) = catalog.similarSeries(1, "a", 12)!!
        assertEquals("O Farol", title)
        assertEquals(listOf("b"), found.map { it.remoteId })
        assertNull(catalog.similarSeries(1, "nao-existe", 12))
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
