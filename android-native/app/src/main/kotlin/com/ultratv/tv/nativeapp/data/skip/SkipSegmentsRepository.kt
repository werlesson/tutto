package com.ultratv.tv.nativeapp.data.skip

import com.ultratv.tv.nativeapp.data.db.EpisodeDao
import com.ultratv.tv.nativeapp.data.db.MovieDao
import com.ultratv.tv.nativeapp.data.db.SeriesDao
import com.ultratv.tv.nativeapp.data.db.VodInfoDao
import com.ultratv.tv.nativeapp.data.repo.PlaybackContext
import com.ultratv.tv.nativeapp.data.tmdb.TmdbRepository
import com.ultratv.tv.nativeapp.data.tmdb.parseSourceTmdbId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Passages à sauter d'un film ou d'un épisode, demandés directement à TheIntroDB (aucune clé, aucun identifiant
 * IPTV transmis : seulement l'identifiant TMDB, la saison, l'épisode et la durée). O id do TMDB vem da ficha
 * guardada ; sem ficha (reprodução aberta direto do Início, por exemplo), ela é buscada na hora, como na página do título.
 * Échec réseau, titre inconnu ou TMDB indisponible : liste vide, le lecteur n'affiche simplement rien.
 */
@Singleton
class SkipSegmentsRepository @Inject constructor(
    okHttp: OkHttpClient,
    private val movies: MovieDao,
    private val series: SeriesDao,
    private val episodes: EpisodeDao,
    private val tmdb: TmdbRepository,
    private val vodInfo: VodInfoDao,
) {
    // Délais courts : un bouton qui arrive après l'intro ne sert à rien.
    private val http = okHttp.newBuilder().callTimeout(8, TimeUnit.SECONDS).build()

    private val cache = object : LinkedHashMap<String, List<SkipSegment>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<SkipSegment>>?) = size > 40
    }

    suspend fun forItem(item: PlaybackContext.Item, durationMs: Long): List<SkipSegment> {
        if (item.kind != "MOVIE" && item.kind != "EPISODE") return emptyList()
        // A base guarda tempos por versão do vídeo : a duração faz parte da chave.
        val key = "${item.providerId}|${item.kind}|${item.remoteId}|${durationMs / 1_000}"
        synchronized(cache) { cache[key] }?.let { return it }
        val ref = runCatching { refOf(item) }.getOrNull() ?: return emptyList()
        val segments = fetch(SkipSegmentsLogic.url(ref.tmdb, ref.season, ref.episode, durationMs)) ?: return emptyList()
        synchronized(cache) { cache[key] = segments }
        return segments
    }

    private class Ref(val tmdb: Int, val season: Int? = null, val episode: Int? = null)

    private suspend fun refOf(item: PlaybackContext.Item): Ref? {
        if (item.kind == "MOVIE") {
            val source = vodInfo.get(item.providerId, item.remoteId)?.tmdbId
            val id = movies.byRemoteId(item.providerId, item.remoteId)?.let { tmdb.forMovie(it, source) }?.tmdbId ?: parseSourceTmdbId(source)
            return id?.let { Ref(it) }
        }
        val ep = episodes.byRemoteId(item.providerId, item.remoteId) ?: return null
        val id = series.byId(ep.seriesId)?.let { tmdb.forSeries(it) }?.tmdbId ?: return null
        return Ref(id, ep.season, ep.episode)
    }

    /** null = échec réseau (non mis en cache, on retentera à la prochaine lecture) ; 404 = aucun passage connu. */
    private suspend fun fetch(url: String): List<SkipSegment>? = withContext(Dispatchers.IO) {
        runCatching {
            http.newCall(Request.Builder().url(url).header("Accept", "application/json").get().build()).execute().use { r ->
                when {
                    r.code == 404 -> emptyList()
                    r.isSuccessful -> SkipSegmentsLogic.parse(r.body?.string().orEmpty())
                    else -> null
                }
            }
        }.getOrNull()
    }
}
