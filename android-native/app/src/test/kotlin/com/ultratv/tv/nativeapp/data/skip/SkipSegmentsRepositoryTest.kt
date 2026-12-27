package com.ultratv.tv.nativeapp.data.skip

import com.ultratv.tv.nativeapp.data.db.EpisodeEntity
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import com.ultratv.tv.nativeapp.data.db.UltraDb
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.profile.InMemoryProfileStateStore
import com.ultratv.tv.nativeapp.data.profile.ProfileEntity
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import com.ultratv.tv.nativeapp.data.repo.PlaybackContext
import com.ultratv.tv.nativeapp.data.tmdb.TmdbApi
import com.ultratv.tv.nativeapp.data.tmdb.TmdbDetails
import com.ultratv.tv.nativeapp.data.tmdb.TmdbExternalIdsStore
import com.ultratv.tv.nativeapp.data.tmdb.TmdbKind
import com.ultratv.tv.nativeapp.data.tmdb.TmdbQuery
import com.ultratv.tv.nativeapp.data.tmdb.TmdbRepository
import com.ultratv.tv.nativeapp.data.trakt.DbTraktIdentityResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** O caminho inteiro até a base de tempos : episódio da lista → ficha do TMDB → pedido → trechos. */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class SkipSegmentsRepositoryTest {
    private class Api(var id: Int? = 1399) : TmdbApi {
        var searches = 0
        override fun isEnabled() = true
        override suspend fun searchId(kind: TmdbKind, query: TmdbQuery, lang: String): Int? { searches++; return id }
        override suspend fun details(kind: TmdbKind, id: Int, lang: String) = TmdbDetails(id, null, null, null, null, emptyList(), null, null)
    }

    private lateinit var db: UltraDb
    private lateinit var api: Api
    private lateinit var skips: SkipSegmentsRepository
    private val urls = mutableListOf<String>()
    private val item = PlaybackContext.Item(1, "EPISODE", "e2", "Faroleiros · S01E02", null, "http://lista.invalid/e2")

    @Before fun setUp() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        db = androidx.room.Room.inMemoryDatabaseBuilder(app, UltraDb::class.java).allowMainThreadQueries().build()
        db.profileDao().insert(ProfileEntity(name = "Principal", color = 1, initial = "P"))
        db.seriesDao().upsertAll(listOf(SeriesEntity(providerId = 1, remoteId = "s", name = "Faroleiros", poster = null, categoryId = null, year = null, rating = null, plot = null)))
        val sid = db.seriesDao().byRemoteId(1, "s")!!.id
        db.episodeDao().upsertAll(listOf(EpisodeEntity(seriesId = sid, remoteId = "e2", season = 1, episode = 2, title = "Dois", streamUrl = "http://lista.invalid/e2", container = "mp4", plot = null)))
        val profiles = ProfileRepository(db.profileDao(), InMemoryProfileStateStore(), CoroutineScope(Dispatchers.Default))
        api = Api()
        val tmdb = TmdbRepository(api, db.tmdbDao(), UserPreferencesStore(app, profiles), TmdbExternalIdsStore(app))
        val http = OkHttpClient.Builder().addInterceptor { c ->
            urls += c.request().url.toString()
            Response.Builder().request(c.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body("""{"intro":[{"start_ms":null,"end_ms":105072}],"credits":[{"start_ms":3251053,"end_ms":null}]}""".toResponseBody()).build()
        }.build()
        skips = SkipSegmentsRepository(http, db.movieDao(), db.seriesDao(), db.episodeDao(), tmdb, db.vodInfoDao())
    }

    @After fun tearDown() = db.close()

    @Test fun episodioAbertoDiretoDoInicio_semFichaGuardada_encontraOsTrechos() = runBlocking {
        val s = skips.forItem(item, 3_480_000)
        assertEquals(listOf(SkipKind.INTRO, SkipKind.CREDITS), s.map { it.kind })
        assertEquals("https://api.theintrodb.org/v4/media?tmdb_id=1399&season=1&episode=2&duration_ms=3480000", urls.single())
    }

    @Test fun mesmaDuracao_naoPedeDeNovo_outraDuracaoSim() = runBlocking {
        skips.forItem(item, 3_480_000); skips.forItem(item, 3_480_400)
        assertEquals(1, urls.size)
        skips.forItem(item, 3_200_000)
        assertEquals(2, urls.size); assertEquals(1, api.searches)
    }

    @Test fun serieDesconhecidaNoTmdb_naoPedeNada() = runBlocking {
        api.id = null
        assertTrue(skips.forItem(item, 3_480_000).isEmpty()); assertTrue(urls.isEmpty())
    }

    /** A ficha é guardada com « tv » ; procurar com « TV » nunca achava nada. */
    @Test fun fichaGuardada_eLidaComAMesmaChave() = runBlocking {
        skips.forItem(item, 3_480_000)
        val id = DbTraktIdentityResolver(db.movieDao(), db.seriesDao(), db.episodeDao(), db.tmdbDao()).resolve(item.copy(parentRemoteId = "s"))
        assertEquals(1399, id!!.tmdb)
    }
}
