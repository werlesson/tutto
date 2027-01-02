package com.ultratv.tv.nativeapp.data.tmdb

import android.content.Context
import com.ultratv.tv.nativeapp.data.db.MovieEntity
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import com.ultratv.tv.nativeapp.data.repo.CatalogRepository
import com.ultratv.tv.nativeapp.data.repo.RelatedMovies
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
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
        fun fresh(now: Long, ttl: Long = TTL_MS) = now - at in 0 until ttl
        fun usable(now: Long, stale: Long = STALE_MS) = now - at in 0 until stale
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
 * Listas de Filmes e Séries feitas pela função do Tutto+ (pasta servidor/) com dados do TMDB. [key] é o nome delas lá ; [id], o que a tela usa
 * no lugar de uma categoria.
 * [TODAY] é o ranking do dia : só os [TOP10] primeiros, e vence antes das outras.
 */
enum class TitleList(val key: String, private val only: TmdbKind? = null, val ttlMs: Long = TrendingCodec.TTL_MS, val staleMs: Long = TrendingCodec.STALE_MS) {
    TODAY("hoje", ttlMs = 3L * 3_600_000, staleMs = 24L * 3_600_000),
    WEEK("momento"), NEW_EPISODE("semana", TmdbKind.TV), CINEMA("cinema", TmdbKind.MOVIE),
    NETFLIX("netflix"), PRIME("prime"), GLOBOPLAY("globoplay"), MAX("max"),
    TOP("avaliados"), BRAZIL("brasil");

    val id: String get() = PREFIX + key

    /** Quantos títulos a lista mostra ; null = todos. */
    val limit: Int? get() = if (this == TODAY) TOP10 else null

    companion object {
        const val TOP10 = 10
        private const val PREFIX = "@lista:"
        fun of(id: String?): TitleList? = id?.takeIf { it.startsWith(PREFIX) }?.let { x -> entries.firstOrNull { it.id == x } }
        fun forKind(kind: TmdbKind): List<TitleList> = entries.filter { it.only == null || it.only == kind }
    }
}

/** Títulos de uma lista já achados no catálogo ; [done] = a procura terminou. */
class FoundTitles<T>(val items: List<T>, val done: Boolean)

/**
 * As listas de [TitleList], só com o que existe na lista da pessoa. Cada uma fica guardada por 12 h (a de hoje, 3 h) ; a procura no catálogo é local, e
 * os achados vão saindo aos poucos. Nada da lista da pessoa sai do aparelho.
 */
@Singleton
class TrendingRepository @Inject constructor(
    private val api: TmdbApi,
    private val tmdb: TmdbRepository,
    private val catalog: CatalogRepository,
    @ApplicationContext ctx: Context,
) {
    private val dir = File(ctx.cacheDir, "tmdb_listas")
    private val lock = Mutex()

    /** Fileiras do Início : o começo do ranking da semana. */
    suspend fun series(pid: Long, limit: Int, visible: (SeriesEntity) -> Boolean): List<SeriesEntity> = matchSeries(pid, titles(TmdbKind.TV), limit, HOME_TITLES, visible)
    suspend fun movies(pid: Long, limit: Int, visible: (MovieEntity) -> Boolean): List<MovieEntity> = matchMovies(pid, titles(TmdbKind.MOVIE), limit, HOME_TITLES, visible)

    /** Top 10 de hoje : o começo do ranking do dia, na ordem dele. */
    suspend fun moviesToday(pid: Long, limit: Int, visible: (MovieEntity) -> Boolean): List<MovieEntity> =
        titles(TmdbKind.MOVIE, TitleList.TODAY).let { matchMovies(pid, it, limit, it.size, visible) }
    suspend fun seriesToday(pid: Long, limit: Int, visible: (SeriesEntity) -> Boolean): List<SeriesEntity> =
        titles(TmdbKind.TV, TitleList.TODAY).let { matchSeries(pid, it, limit, it.size, visible) }

    /** Os mais bem avaliados do Início : o começo do ranking de notas do TMDB, na ordem dele. */
    suspend fun seriesTop(pid: Long, limit: Int, visible: (SeriesEntity) -> Boolean): List<SeriesEntity> = matchSeries(pid, titles(TmdbKind.TV, TitleList.TOP), limit, HOME_TITLES, visible)
    suspend fun moviesTop(pid: Long, limit: Int, visible: (MovieEntity) -> Boolean): List<MovieEntity> = matchMovies(pid, titles(TmdbKind.MOVIE, TitleList.TOP), limit, HOME_TITLES, visible)

    /** A lista inteira, para a grade de Séries / Filmes. */
    fun allSeries(pid: Long, list: TitleList, visible: (SeriesEntity) -> Boolean): Flow<FoundTitles<SeriesEntity>> =
        gradually(TmdbKind.TV, list, { it.id }) { matchSeries(pid, it, it.size, it.size, visible) }
    fun allMovies(pid: Long, list: TitleList, visible: (MovieEntity) -> Boolean): Flow<FoundTitles<MovieEntity>> =
        gradually(TmdbKind.MOVIE, list, { it.id }) { matchMovies(pid, it, it.size, it.size, visible) }

    /** Quantos dos primeiros [max] títulos da lista existem no catálogo : (achados, procurados). Para a conferência da lista. */
    suspend fun countSeries(pid: Long, list: TitleList, max: Int, visible: (SeriesEntity) -> Boolean): Pair<Int, Int> =
        titles(TmdbKind.TV, list).take(max).let { matchSeries(pid, it, it.size, it.size, visible).size to it.size }
    suspend fun countMovies(pid: Long, list: TitleList, max: Int, visible: (MovieEntity) -> Boolean): Pair<Int, Int> =
        titles(TmdbKind.MOVIE, list).take(max).let { matchMovies(pid, it, it.size, it.size, visible).size to it.size }

    private suspend fun matchSeries(pid: Long, l: List<PersonCredit>, limit: Int, max: Int, visible: (SeriesEntity) -> Boolean) =
        RelatedMovies.match(l, NO_SEED, "", limit, { it.id }, { it.title }, { it.year }, { !it.poster.isNullOrBlank() }, max) { q -> catalog.seriesNamed(pid, q, visible) }
    private suspend fun matchMovies(pid: Long, l: List<PersonCredit>, limit: Int, max: Int, visible: (MovieEntity) -> Boolean) =
        RelatedMovies.match(l, NO_SEED, "", limit, { it.id }, { it.title }, { it.year }, { !it.poster.isNullOrBlank() }, max) { q -> catalog.moviesNamed(pid, q, visible) }

    private fun <T> gradually(kind: TmdbKind, list: TitleList, idOf: (T) -> Long, match: suspend (List<PersonCredit>) -> List<T>): Flow<FoundTitles<T>> = flow {
        val parts = titles(kind, list).chunked(STEP)
        if (parts.isEmpty()) emit(FoundTitles(emptyList(), true))
        val out = LinkedHashMap<Long, T>()
        val max = list.limit ?: Int.MAX_VALUE
        for ((i, part) in parts.withIndex()) {
            match(part).forEach { out.putIfAbsent(idOf(it), it) }
            val done = i == parts.lastIndex || out.size >= max
            emit(FoundTitles(out.values.take(max), done))
            if (done) break
        }
    }.flowOn(Dispatchers.IO)

    /** Títulos da lista : os guardados, se recentes ; senão os de agora ; sem internet, os últimos que ainda servem. */
    suspend fun titles(kind: TmdbKind, list: TitleList = TitleList.WEEK, now: Long = System.currentTimeMillis()): List<PersonCredit> {
        if (!api.isEnabled()) return emptyList()
        val lang = tmdb.lang()
        return lock.withLock {
            withContext(Dispatchers.IO) {
                val f = File(dir, "${list.key}-${kind.path}-$lang.json")
                val saved = runCatching { if (f.isFile) TrendingCodec.decode(f.readText(), kind == TmdbKind.TV) else null }.getOrNull()
                if (saved != null && saved.fresh(now, list.ttlMs)) return@withContext saved.titles
                val got = try { api.list(kind, list, lang) } catch (e: java.io.IOException) { emptyList() }
                if (got.isEmpty()) return@withContext saved?.takeIf { it.usable(now, list.staleMs) }?.titles.orEmpty()
                runCatching { dir.mkdirs(); f.writeText(TrendingCodec.encode(now, got)) }
                got
            }
        }
    }

    private companion object {
        const val NO_SEED = -1L
        const val HOME_TITLES = 100
        const val STEP = 40
    }
}
