package com.ultratv.tv.nativeapp.data.prefs

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.pow

/** Conta dos canais mais vistos : minutos assistidos, valendo metade a cada 30 dias. Regras puras, testadas à parte. */
object ChannelUsage {
    data class Score(val minutes: Double, val at: Long)

    private const val HALF_LIFE_MS = 30.0 * 86_400_000
    const val MAX = 300
    /** Menos que isto é só passagem. */
    const val MIN_MINUTES = 10.0

    fun now(s: Score, nowMs: Long): Double = s.minutes * 0.5.pow((nowMs - s.at).coerceAtLeast(0) / HALF_LIFE_MS)

    fun add(m: Map<String, Score>, key: String, minutes: Double, nowMs: Long): Map<String, Score> {
        val next = m + (key to Score((m[key]?.let { now(it, nowMs) } ?: 0.0) + minutes, nowMs))
        return if (next.size <= MAX) next else next.entries.sortedByDescending { now(it.value, nowMs) }.take(MAX).associate { it.key to it.value }
    }

    /** Canais desta fonte e deste perfil, do mais visto ao menos visto. */
    fun top(m: Map<String, Score>, profile: Long, pid: Long, nowMs: Long, limit: Int): List<String> {
        val prefix = key(profile, pid, "")
        return m.entries.filter { it.key.startsWith(prefix) }.map { it.key.removePrefix(prefix) to now(it.value, nowMs) }
            .filter { it.second >= MIN_MINUTES }.sortedByDescending { it.second }.take(limit).map { it.first }
    }

    fun key(profile: Long, pid: Long, remoteId: String) = "$profile|$pid|$remoteId"
    fun encode(s: Score) = "${s.minutes}|${s.at}"
    fun decode(raw: String): Score? = raw.split('|').takeIf { it.size == 2 }?.let { (a, b) -> Score(a.toDoubleOrNull() ?: return null, b.toLongOrNull() ?: return null) }
}

/** Fica só no aparelho. */
@Singleton
class ChannelUsageStore @Inject constructor(@ApplicationContext ctx: Context) {
    private val sp = ctx.getSharedPreferences("canais_vistos", Context.MODE_PRIVATE)
    private val _scores by lazy { MutableStateFlow(sp.all.mapNotNull { (k, v) -> (v as? String)?.let(ChannelUsage::decode)?.let { k to it } }.toMap()) }
    val scores: StateFlow<Map<String, ChannelUsage.Score>> get() = _scores

    @Synchronized fun addMinute(profile: Long, pid: Long, remoteId: String, nowMs: Long = System.currentTimeMillis()) {
        val next = ChannelUsage.add(_scores.value, ChannelUsage.key(profile, pid, remoteId), 1.0, nowMs)
        val e = sp.edit()
        (_scores.value.keys - next.keys).forEach { e.remove(it) }
        ChannelUsage.key(profile, pid, remoteId).let { k -> next[k]?.let { e.putString(k, ChannelUsage.encode(it)) } }
        e.apply()
        _scores.value = next
    }
}
