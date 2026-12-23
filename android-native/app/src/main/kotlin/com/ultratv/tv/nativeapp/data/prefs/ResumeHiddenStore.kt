package com.ultratv.tv.nativeapp.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.resumeHiddenDs by preferencesDataStore(name = "resume_hidden")

/**
 * Títulos tirados de « Continuar assistindo » (e dos canais vistos) pela pessoa. O histórico e o ponto em que parou ficam
 * guardados: o título só some da fileira, e volta sozinho quando for assistido de novo.
 */
@Singleton
class ResumeHiddenStore @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val key = stringSetPreferencesKey("hidden")

    /** Título → quando saiu da fileira. */
    val hidden: Flow<Map<String, Long>> = ctx.resumeHiddenDs.data.map { decode(it[key].orEmpty()) }

    suspend fun hide(e: WatchHistoryEntity, nowMs: Long = System.currentTimeMillis()) {
        ctx.resumeHiddenDs.edit { p -> p[key] = encode(decode(p[key].orEmpty()) + (keyOf(e) to nowMs)) }
    }

    companion object {
        const val MAX = 200

        /** Uma série é um título só: tirar o episódio tira a série, sem que o episódio anterior apareça no lugar. */
        fun keyOf(e: WatchHistoryEntity): String {
            val series = e.parentRemoteId?.takeIf { e.kind == "EPISODE" }
            return "${e.profileId}|${e.providerId}|${if (series != null) "SERIES" else e.kind}|${series ?: e.remoteId}"
        }

        fun shows(e: WatchHistoryEntity, hidden: Map<String, Long>): Boolean = (hidden[keyOf(e)] ?: return true) < e.watchedAt

        fun encode(m: Map<String, Long>): Set<String> = m.entries.sortedByDescending { it.value }.take(MAX).mapTo(LinkedHashSet()) { "${it.value}|${it.key}" }

        fun decode(raw: Set<String>): Map<String, Long> = raw.mapNotNull { s ->
            val i = s.indexOf('|')
            val at = (if (i > 0) s.substring(0, i) else "").toLongOrNull() ?: return@mapNotNull null
            s.substring(i + 1) to at
        }.toMap()
    }
}
