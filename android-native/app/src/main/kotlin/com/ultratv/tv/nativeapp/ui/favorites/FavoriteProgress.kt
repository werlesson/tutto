package com.ultratv.tv.nativeapp.ui.favorites

import androidx.compose.runtime.Immutable
import com.ultratv.tv.nativeapp.data.db.EpisodeEntity
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.tuttoNextTag
import com.ultratv.tv.nativeapp.ui.home.NextUp
import com.ultratv.tv.nativeapp.ui.home.minutesLeft
import com.ultratv.tv.nativeapp.ui.home.minutesLeftLabel
import com.ultratv.tv.nativeapp.ui.home.resumeProgress

/** Andamento de um favorito: a barra ([fraction]; null = sem barra), o que falta do filme e, na série, o episódio. */
@Immutable
data class FavProgress(val fraction: Float? = null, val minutesLeft: Int? = null, val season: Int? = null, val episode: Int? = null, val next: Boolean = false)

/** Funções puras, testadas à parte. A regra de « terminado » é a do Continuar assistindo. */
object FavoriteProgress {
    fun key(providerId: Long, remoteId: String) = "$providerId:$remoteId"

    /** Filme parado no meio; já visto, no começo ou sem duração conhecida: nada a mostrar. */
    fun movie(h: WatchHistoryEntity): FavProgress? {
        if (h.durationMs <= 0 || h.positionMs <= 0 || h.positionMs >= h.durationMs - maxOf(60_000L, h.durationMs / 20)) return null
        return FavProgress(resumeProgress(h.positionMs, h.durationMs), minutesLeft(h.positionMs, h.durationMs))
    }

    /** Série: o episódio parado no meio ou, se o último visto terminou, o seguinte em [all]; no fim da série, nada. */
    fun series(last: WatchHistoryEntity, all: List<EpisodeEntity>): FavProgress? {
        if (NextUp.finished(last)) return NextUp.after(all, last.remoteId)?.let { FavProgress(season = it.season, episode = it.episode, next = true) }
        val e = all.firstOrNull { it.remoteId == last.remoteId } ?: return null
        return FavProgress(resumeProgress(last.positionMs, last.durationMs).takeIf { it > 0f }, season = e.season, episode = e.episode)
    }

    /** « Faltam 32 min », « T2 E4 » ou « Próximo: T2 E5 ». */
    fun label(p: FavProgress, D: DesignStrings): String? {
        val tag = if (p.season != null && p.episode != null) D.episodeTag(p.season, p.episode) else null
        return if (tag != null) (if (p.next) D.tuttoNextTag(tag) else tag) else p.minutesLeft?.let { minutesLeftLabel(D, it) }
    }
}
