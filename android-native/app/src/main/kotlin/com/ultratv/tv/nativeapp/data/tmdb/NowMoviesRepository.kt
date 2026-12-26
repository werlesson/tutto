package com.ultratv.tv.nativeapp.data.tmdb

import android.content.Context
import com.ultratv.tv.nativeapp.data.db.CategoryDao
import com.ultratv.tv.nativeapp.data.db.ChannelDao
import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.db.EpgDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Um filme no ar : [channel] onde passa, até [endsAt]. */
data class NowMovie(val channel: ChannelEntity, val film: TmdbFilm, val startedAt: Long, val endsAt: Long)

/** O que da programação parece filme. Regras puras, testadas à parte. */
object NowMovies {
    const val MIN_MS = 70L * 60_000
    const val MAX_MS = 240L * 60_000

    private val FILM_CHANNEL = Regex("""\b(filmes?|movies?|cine\w*|telecine|hbo|megapix|tnt|paramount|universal|space|warner|amc|studio|sony|axn)\b""", RegexOption.IGNORE_CASE)
    private val PREFIX = Regex("""^\s*(filme|movie|cinema|sess[ãa]o de filmes?)\s*[:\-–]\s*""", RegexOption.IGNORE_CASE)

    fun filmChannel(vararg names: String?): Boolean = names.any { it != null && FILM_CHANNEL.containsMatchIn(it) }
    fun query(programme: String): TmdbQuery = tmdbQueryFor(programme.replace(PREFIX, ""), null)

    /** Um programa comprido pode ter o nome de um filme obscuro : fora dos canais de filme, só vale um filme bem conhecido. */
    fun accept(f: TmdbFilm, filmChannel: Boolean): Boolean = f.posterPath != null && f.votes >= if (filmChannel) 20 else 400
}

/**
 * « Filmes passando agora » : programas do guia com duração de filme, reconhecidos pelo nome no TMDB. Só o nome do programa sai do
 * aparelho ; a resposta fica guardada por 14 dias. Sem guia na lista, não há o que mostrar.
 */
@Singleton
class NowMoviesRepository @Inject constructor(
    private val api: TmdbApi,
    private val tmdb: TmdbRepository,
    private val epgDao: EpgDao,
    private val channelDao: ChannelDao,
    private val categoryDao: CategoryDao,
    @ApplicationContext ctx: Context,
) {
    private class Known(val at: Long, val film: TmdbFilm?)
    private val file = File(ctx.cacheDir, "tmdb_programacao.json")
    private val lock = Mutex()
    private var known: LinkedHashMap<String, Known>? = null

    suspend fun load(pid: Long, limit: Int, now: Long = System.currentTimeMillis(), visible: (ChannelEntity) -> Boolean): List<NowMovie> = lock.withLock {
        if (!api.isEnabled()) return emptyList()
        withContext(Dispatchers.IO) {
            val airing = epgDao.airingNow(pid, now, NowMovies.MIN_MS, NowMovies.MAX_MS, 1_500)
            if (airing.isEmpty()) return@withContext emptyList()
            val channels = airing.map { it.channelId }.distinct().chunked(400).flatMap { channelDao.byIds(it) }.filter(visible).associateBy { it.id }
            val cats = categoryDao.forProviderKind(pid, "LIVE").associate { it.remoteId to it.name }
            // Um filme em vários canais (SD, HD, FHD) aparece uma vez ; os canais de filme vêm antes.
            val candidates = airing.mapNotNull { e -> channels[e.channelId]?.let { c -> Triple(e, c, NowMovies.filmChannel(c.name, c.categoryId?.let(cats::get))) } }
                .sortedByDescending { it.third }.distinctBy { PersonLogic.key(NowMovies.query(it.first.title).title) }.take(MAX_TITLES)
            val lang = tmdb.lang()
            val memo = known ?: read().also { known = it }
            var asked = 0
            var offline = false
            val out = candidates.mapNotNull { (e, c, filmChannel) ->
                val q = NowMovies.query(e.title)
                val key = "$lang|${PersonLogic.key(q.title)}|${q.year ?: ""}"
                val k = memo[key]?.takeIf { now - it.at in 0 until TTL_MS } ?: run {
                    if (offline || asked >= MAX_ASKED || q.title.length < 2) return@mapNotNull null
                    asked++
                    try { Known(now, api.film(q, lang)).also { memo[key] = it } } catch (x: java.io.IOException) { offline = true; return@mapNotNull null }
                }
                k.film?.takeIf { NowMovies.accept(it, filmChannel) }?.let { NowMovie(c, it, e.startMs, e.endMs) }
            }
            if (asked > 0) write(memo)
            out.sortedByDescending { it.film.rating }.take(limit)
        }
    }

    private fun read(): LinkedHashMap<String, Known> = runCatching {
        val o = JSONObject(file.readText())
        LinkedHashMap<String, Known>().apply {
            o.keys().forEach { k ->
                val v = o.getJSONObject(k)
                if (v.has("t") && !v.has("b")) return@forEach   // guardado antes de existir a arte deitada: pergunta de novo
                put(k, Known(v.getLong("at"), if (!v.has("t")) null else TmdbFilm(v.getString("t"), v.optInt("y").takeIf { it > 0 }, v.optString("p").ifEmpty { null }, v.getDouble("r"), v.getInt("n"), v.optString("b").ifEmpty { null })))
            }
        }
    }.getOrElse { LinkedHashMap() }

    private fun write(m: LinkedHashMap<String, Known>) {
        while (m.size > MAX_KNOWN) m.remove(m.keys.first())
        runCatching {
            file.writeText(JSONObject().apply {
                m.forEach { (k, v) -> put(k, JSONObject().put("at", v.at).apply { v.film?.let { f -> put("t", f.title).put("y", f.year ?: 0).put("p", f.posterPath.orEmpty()).put("r", f.rating).put("n", f.votes).put("b", f.backdropPath.orEmpty()) } }) }
            }.toString())
        }
    }

    private companion object {
        const val TTL_MS = 14L * 86_400_000
        const val MAX_TITLES = 120
        /** Consultas por vez : o resto fica para a próxima passada, minutos depois. */
        const val MAX_ASKED = 30
        const val MAX_KNOWN = 1_500
    }
}
