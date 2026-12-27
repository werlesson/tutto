package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.WatchHistoryDao
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HistoryRepository @Inject constructor(
    private val dao: WatchHistoryDao,
    private val profiles: com.ultratv.tv.nativeapp.data.profile.ProfileRepository,
    private val seriesDao: com.ultratv.tv.nativeapp.data.db.SeriesDao,
) {
    fun recent(pid: Long, limit: Int = 30): Flow<List<WatchHistoryEntity>> =
        profiles.currentId.flatMapLatest { dao.observeRecent(it, pid, limit) }

    fun recentByKind(pid: Long, kind: String, limit: Int = 30): Flow<List<WatchHistoryEntity>> =
        profiles.currentId.flatMapLatest { dao.observeRecentByKind(it, pid, kind, limit) }

    fun continueWatching(pid: Long, limit: Int = 20): Flow<List<WatchHistoryEntity>> =
        profiles.currentId.flatMapLatest { dao.observeContinueWatching(it, pid, limit) }

    fun recentEpisodes(pid: Long, limit: Int): Flow<List<WatchHistoryEntity>> =
        profiles.currentId.flatMapLatest { dao.observeRecentEpisodes(it, pid, limit) }

    /** O que está gravado deste título no perfil atual, ou null. */
    suspend fun entryOf(pid: Long, kind: String, rid: String): WatchHistoryEntity? = dao.get(profiles.currentIdNow, pid, kind, rid)

    fun episodesOf(pid: Long, seriesRemoteId: String): Flow<List<WatchHistoryEntity>> =
        profiles.currentId.flatMapLatest { dao.observeEpisodesOf(it, pid, seriesRemoteId) }

    suspend fun record(
        providerId: Long,
        kind: String,
        remoteId: String,
        title: String,
        poster: String?,
        streamUrl: String,
        positionMs: Long,
        durationMs: Long,
        parentRemoteId: String? = null,
    ) {
        dao.upsert(
            WatchHistoryEntity(
                providerId = providerId,
                kind = kind,
                remoteId = remoteId,
                title = title,
                // Épisode sans image : affiche de la série (carte vide à l'accueil, refus de Google TV sans image).
                poster = poster ?: parentRemoteId?.let { seriesDao.byRemoteId(providerId, it) }?.let { it.poster ?: it.backdrop },
                streamUrl = streamUrl,
                positionMs = positionMs,
                durationMs = durationMs,
                watchedAt = System.currentTimeMillis(),
                parentRemoteId = parentRemoteId,
                profileId = profiles.currentIdNow,
            ),
        )
    }

    suspend fun remove(providerId: Long, kind: String, remoteId: String) =
        dao.remove(profiles.currentIdNow, providerId, kind, remoteId)

    /** Ponto de retomada em ms; 0 = do começo (nunca visto, ou já terminado: [WatchRules.resumeMs]). */
    suspend fun resumePositionMs(providerId: Long, kind: String, remoteId: String): Long =
        dao.get(profiles.currentIdNow, providerId, kind, remoteId)?.let { WatchRules.resumeMs(kind, it.positionMs, it.durationMs) } ?: 0L
}
