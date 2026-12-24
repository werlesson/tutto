package com.ultratv.tv.nativeapp.data.tmdb

import android.content.Context
import com.ultratv.tv.nativeapp.data.db.MovieEntity
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import com.ultratv.tv.nativeapp.data.repo.CatalogRepository
import com.ultratv.tv.nativeapp.data.repo.RelatedMovies
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Ranking guardado no aparelho. Regras puras, testadas à parte. */
object TrendingCodec {
    /** Duas consultas por dia, no máximo. */
    const val TTL_MS = 12L * 3_600_000
    /** Sem internet, o último ranking ainda serve por este tempo. */
    const val STALE_MS = 7L * 86_400_000

    class Saved(val at: Long, val titles: List<PersonCredit>) {
        fun fresh(now: Long) = now - at in 0 until TTL_MS
        fun usable(now: Long) = now - at in 0 until STALE_MS
    }

    fun encode(at: Long, titles: List<PersonCredit>): String = JSONObject().put("at", at).put("titles", JSONArray().apply {
        titles.forEach { c -> put(JSONObject().put("t", c.title).put("o", c.originalTitle).put("y", c.year)) }
    }).toString()

    fun decode(json: String, tv: Boolean): Saved? = runCatching {
        val o = JSONObject(json)
        val a = o.getJSONArray("titles")
        Saved(o.getLong("at"), (0 until a.length()).map { i ->
            val c = a.getJSONObject(i)
            PersonCredit(tv, c.getString("t"), if (c.isNull("o")) null else c.getString("o"), if (c.isNull("y")) null else c.getInt("y"))
        })
    }.getOrNull()
}

/**
 * « Séries do momento » e « Filmes do momento » : os mais vistos da semana no TMDB, só os que existem na lista da pessoa. O ranking fica
 * guardado por 12 h ; a procura no catálogo é local. Nada da lista sai do aparelho.
 */
@Singleton
class TrendingRepository @Inject constructor(
    private val api: TmdbApi,
    private val tmdb: TmdbRepository,
    private val catalog: CatalogRepository,
    @ApplicationContext ctx: Context,
) {
    private val dir = File(ctx.cacheDir, "tmdb_trending")
    private val lock = Mutex()

    suspend fun series(pid: Long, limit: Int, visible: (SeriesEntity) -> Boolean): List<SeriesEntity> =
        RelatedMovies.match(titles(TmdbKind.TV), NO_SEED, "", limit, { it.id }, { it.title }, { it.year }, { !it.poster.isNullOrBlank() }, MAX_TITLES) { q -> catalog.seriesNamed(pid, q, visible) }

    suspend fun movies(pid: Long, limit: Int, visible: (MovieEntity) -> Boolean): List<MovieEntity> =
        RelatedMovies.match(titles(TmdbKind.MOVIE), NO_SEED, "", limit, { it.id }, { it.title }, { it.year }, { !it.poster.isNullOrBlank() }, MAX_TITLES) { q -> catalog.moviesNamed(pid, q, visible) }

    /** Ranking do TMDB : o guardado, se recente ; senão o de agora ; sem internet, o último que ainda serve. */
    suspend fun titles(kind: TmdbKind, now: Long = System.currentTimeMillis()): List<PersonCredit> {
        if (!api.isEnabled()) return emptyList()
        val lang = tmdb.lang()
        return lock.withLock {
            withContext(Dispatchers.IO) {
                val f = File(dir, "${kind.path}-$lang.json")
                val saved = runCatching { if (f.isFile) TrendingCodec.decode(f.readText(), kind == TmdbKind.TV) else null }.getOrNull()
                if (saved != null && saved.fresh(now)) return@withContext saved.titles
                val got = try { api.trending(kind, lang) } catch (e: java.io.IOException) { emptyList() }
                if (got.isEmpty()) return@withContext saved?.takeIf { it.usable(now) }?.titles.orEmpty()
                runCatching { dir.mkdirs(); f.writeText(TrendingCodec.encode(now, got)) }
                got
            }
        }
    }

    private companion object {
        const val NO_SEED = -1L
        const val MAX_TITLES = 60
    }
}
