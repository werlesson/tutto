package com.ultratv.tv.nativeapp.data.tmdb

import com.ultratv.tv.nativeapp.data.db.MovieDao
import com.ultratv.tv.nativeapp.data.db.MovieEntity
import com.ultratv.tv.nativeapp.data.db.ProviderEntity
import com.ultratv.tv.nativeapp.data.db.SeriesDao
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import com.ultratv.tv.nativeapp.data.xtream.XtreamClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/** Dos [total] primeiros títulos de uma lista do TMDB, quantos existem na lista da pessoa. */
data class ListCount(val list: TitleList, val kind: TmdbKind, val found: Int, val total: Int)

/** Um título cuja ficha mudou com a escolha pelo nome ; [now] nulo = ficou sem ficha. */
data class SheetChange(val name: String, val before: String, val now: String?)

/**
 * O que a conferência já mediu. [movieIds] / [seriesIds] : títulos que a lista manda com ID do TMDB (com ID, olhados) ; null = não deu
 * para medir. [checked] = títulos da amostra já buscados ; [same] = mesma ficha antes e agora ; [none] = sem ficha nas duas.
 */
data class ListCheckResult(
    val counts: List<ListCount> = emptyList(),
    val movieIds: Pair<Int, Int>? = null,
    val seriesIds: Pair<Int, Int>? = null,
    val checked: Int = 0,
    val same: Int = 0,
    val none: Int = 0,
    val changes: List<SheetChange> = emptyList(),
    val stopped: Boolean = false,
) {
    val fixed: Int get() = changes.count { it.now != null }
    val dropped: Int get() = changes.count { it.now == null }
}

object ListCheckLogic {
    /** A escolha de antes : o primeiro de ano próximo, senão o primeiro de todos, sem olhar o nome. Só para comparar. */
    fun before(hits: List<SearchHit>, year: Int?): SearchHit? =
        hits.firstOrNull { year != null && it.year != null && abs(it.year - year) <= 1 } ?: hits.firstOrNull()

    fun add(r: ListCheckResult, q: TmdbQuery, hits: List<SearchHit>): ListCheckResult {
        val old = before(hits, q.year)
        val new = TitleMatch.best(hits, q)
        val n = r.copy(checked = r.checked + 1)
        return when {
            old == null -> n.copy(none = r.none + 1)
            old.id == new?.id -> n.copy(same = r.same + 1)
            else -> n.copy(changes = r.changes + SheetChange(label(q.title, q.year), label(old.title, old.year), new?.let { label(it.title, it.year) }))
        }
    }

    fun label(title: String, year: Int?) = if (year == null) title else "$title ($year)"
}

/**
 * Confere, no aparelho, o quanto o TMDB reconhece a lista da pessoa : títulos achados em cada lista, IDs que já vêm prontos, e uma amostra
 * com a ficha de antes e a de agora. Nada é guardado nem registrado ; ao TMDB vão só as buscas de sempre (nome e ano).
 */
@Singleton
class ListCheck @Inject constructor(
    private val api: TmdbApi,
    private val tmdb: TmdbRepository,
    private val trending: TrendingRepository,
    private val movies: MovieDao,
    private val series: SeriesDao,
    private val xtream: XtreamClient,
) {
    val available: Boolean get() = api.isEnabled()

    suspend fun run(
        p: ProviderEntity, seesMovie: (MovieEntity) -> Boolean, seesSeries: (SeriesEntity) -> Boolean, pauseMs: Long = PAUSE_MS, onStep: (ListCheckResult) -> Unit,
    ): ListCheckResult = withContext(Dispatchers.IO) {
        val lang = tmdb.lang()
        val ms = movies.sample(p.id, POOL).filter { seesMovie(it) && TmdbTitleFilter.looksLikeTitle(it.name) }.distinctBy { it.groupKey.ifBlank { it.remoteId } }
        val ss = series.sample(p.id, POOL).filter { seesSeries(it) && TmdbTitleFilter.looksLikeTitle(it.name) }.distinctBy { it.groupKey.ifBlank { it.remoteId } }
        var r = ListCheckResult(
            movieIds = ids(p, true, ms.firstNotNullOfOrNull { it.categoryId }),
            seriesIds = ids(p, false, ss.firstNotNullOfOrNull { it.categoryId }),
        )
        onStep(r)
        val sample = ms.take(MOVIES).map { TmdbKind.MOVIE to tmdbQueryFor(it.name, it.year) } + ss.take(SERIES).map { TmdbKind.TV to tmdbQueryFor(it.name, it.year) }
        var failures = 0
        for ((kind, q) in sample) {
            val hits = try { api.search(kind, q, lang) } catch (e: TmdbRateLimitedException) { null.also { failures = MAX_FAILURES } } catch (e: IOException) { null.also { failures++ } }
            if (hits != null) { failures = 0; r = ListCheckLogic.add(r, q, hits); onStep(r) }
            if (failures >= MAX_FAILURES) { r = r.copy(stopped = true); break }
            delay(pauseMs)
        }
        for (list in listOf(TitleList.TODAY) + TitleList.entries.filter { it != TitleList.TODAY }) for (kind in TmdbKind.entries) {
            if (if (list == TitleList.TODAY) kind == TmdbKind.TV else list !in TitleList.forKind(kind)) continue
            val (found, total) = if (kind == TmdbKind.MOVIE) trending.countMovies(p.id, list, PER_LIST, seesMovie) else trending.countSeries(p.id, list, PER_LIST, seesSeries)
            r = r.copy(counts = r.counts + ListCount(list, kind, found, total))
            onStep(r)
        }
        r
    }

    private suspend fun ids(p: ProviderEntity, movies: Boolean, category: String?): Pair<Int, Int>? {
        if (p.kind != "XTREAM" || category.isNullOrBlank()) return null
        return try { xtream.tmdbIdsIn(p, movies, category).takeIf { it.second > 0 } } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
    }

    companion object {
        const val MOVIES = 30
        const val SERIES = 20
        const val PER_LIST = 100
        /** Sobra para os ocultos e as cópias repetidas. */
        private const val POOL = 200
        private const val MAX_FAILURES = 3
        /** A função aceita 120 consultas por minuto. */
        private const val PAUSE_MS = 600L
    }
}
