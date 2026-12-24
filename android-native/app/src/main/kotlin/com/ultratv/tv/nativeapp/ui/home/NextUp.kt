package com.ultratv.tv.nativeapp.ui.home

import com.ultratv.tv.nativeapp.data.db.EpisodeEntity
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity

/**
 * « Continuar assistindo » depois que um episódio termina: a série fica na fileira, no episódio seguinte. Funções puras.
 *
 * A linha criada aqui não vai para o banco: tem posição e duração zero, e a data do episódio que terminou (é ela que põe a série no
 * lugar certo da fileira e que respeita o « Tirar daqui »).
 */
object NextUp {
    private const val MIN_LEFT_MS = 60_000L

    /** Terminado: falta menos de um minuto, ou menos de 5% (os créditos). Sem duração conhecida, não dá para dizer. */
    fun finished(h: WatchHistoryEntity): Boolean =
        h.kind == "EPISODE" && h.durationMs > 0 && h.positionMs >= h.durationMs - maxOf(MIN_LEFT_MS, h.durationMs / 20)

    /** A linha é um « próximo episódio », e não algo parado no meio. */
    fun isNext(h: WatchHistoryEntity): Boolean = h.kind == "EPISODE" && h.positionMs == 0L && h.durationMs == 0L

    /** O episódio mais recente de cada série, do mais novo ao mais antigo; o que não é episódio de série passa como está. */
    fun latestPerSeries(rows: List<WatchHistoryEntity>): List<WatchHistoryEntity> =
        rows.sortedByDescending { it.watchedAt }.distinctBy { h ->
            val series = h.parentRemoteId?.takeIf { h.kind == "EPISODE" }
            Triple(h.providerId, if (series != null) "SERIES" else h.kind, series ?: h.remoteId)
        }

    /** O episódio que vem depois de [current] na série (temporada seguinte incluída); null = era o último, ou não está na lista. */
    fun after(all: List<EpisodeEntity>, currentRemoteId: String): EpisodeEntity? {
        val cur = all.firstOrNull { it.remoteId == currentRemoteId } ?: return null
        // Por número, e não pela posição: algumas listas repetem o mesmo episódio com outro identificador.
        return all.filter { it.season > cur.season || (it.season == cur.season && it.episode > cur.episode) }
            .minWithOrNull(compareBy<EpisodeEntity> { it.season }.thenBy { it.episode })
    }

    /**
     * Linha do próximo episódio, no mesmo formato de título que o player grava (« Série · S01E04 · Nome »). [saved] = o que já foi
     * visto dele: parado no meio, continua dali; já terminado antes, volta do começo.
     */
    fun entry(done: WatchHistoryEntity, next: EpisodeEntity, seriesPoster: String?, saved: WatchHistoryEntity? = null): WatchHistoryEntity {
        val series = done.title.substringBefore(" · ")
        val tag = com.ultratv.tv.nativeapp.i18n.LatinDigits.episodeTag(next.season, next.episode)
        val name = com.ultratv.tv.nativeapp.ui.series.cleanEpisodeTitle(next.title, series, series)
        val half = saved?.takeIf { it.positionMs > 0 && !finished(it) }
        return done.copy(
            remoteId = next.remoteId, title = listOf(series, tag, name).filter { it.isNotBlank() }.joinToString(" · "),
            poster = next.image?.takeIf { it.isNotBlank() } ?: seriesPoster ?: done.poster, streamUrl = next.streamUrl,
            positionMs = half?.positionMs ?: 0L, durationMs = half?.durationMs ?: 0L,
        )
    }
}
