package com.ultratv.tv.nativeapp.data.extmeta

import com.ultratv.tv.nativeapp.data.tmdb.ExternalIds
import javax.inject.Inject
import javax.inject.Singleton

/** Calendrier TVmaze d'une série (via le Worker) par identifiant IMDb, sinon TheTVDB. Cache mémoire de 6 h ; échec : null. */
@Singleton
class TvMazeRepository @Inject constructor(private val api: ExtMetaApi) {
    private val cache = MemoCache<TvShowInfo>(max = 200, ttlMs = TTL_MS)
    val available: Boolean get() = api.isEnabled()

    suspend fun show(ids: ExternalIds, now: Long = System.currentTimeMillis()): TvShowInfo? {
        val q = ids.imdbId?.let { "imdb=$it" } ?: ids.tvdbId?.let { "tvdb=$it" } ?: return null
        if (!api.isEnabled()) return null
        return cache.getOrLoad(q, now) {
            val r = api.get("tvmaze/show?$q") ?: throw SkipCache()
            when (r.code) {
                200 -> ExtMetaParser.tvShow(r.body)?.takeIf { it.id != null }
                404 -> null
                else -> throw SkipCache()
            }
        }
    }

    companion object { const val TTL_MS = 6L * 3_600_000 }
}
