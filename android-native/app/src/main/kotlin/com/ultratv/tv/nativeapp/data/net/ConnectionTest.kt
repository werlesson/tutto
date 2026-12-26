package com.ultratv.tv.nativeapp.data.net

import com.ultratv.tv.nativeapp.data.db.MovieDao
import com.ultratv.tv.nativeapp.data.db.ProviderEntity
import com.ultratv.tv.nativeapp.data.xtream.XtreamAccount
import com.ultratv.tv.nativeapp.data.xtream.XtreamAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

/** Resposta do servidor da lista. [NOT_TESTED]: tipo de lista sem endereço para perguntar (arquivo local, servidor de casa). */
enum class ListServer { OK, DOWN, REFUSED, NOT_TESTED }

/** O que o teste mediu; null = não deu para medir. [busy]: todas as telas do plano já estão em uso, e baixar derrubaria uma delas. */
data class ConnSample(val internetMbps: Float? = null, val server: ListServer = ListServer.NOT_TESTED, val serverMs: Int? = null, val listMbps: Float? = null, val busy: Boolean = false)

enum class ConnVerdict { NO_INTERNET, SLOW_INTERNET, LIST_DOWN, LIST_REFUSED, LIST_SLOW, GOOD, GOOD_PARTIAL }

object ConnLogic {
    /** Um canal em Full HD pede perto de 8 Mb/s; abaixo de 10 na casa toda, qualquer outro aparelho já o faz travar. */
    const val HOME_MIN = 10f
    const val LIST_MIN = 8f
    const val SERVER_SLOW_MS = 4_000

    fun verdict(s: ConnSample): ConnVerdict = when {
        s.internetMbps == null && s.server != ListServer.OK -> ConnVerdict.NO_INTERNET
        s.server == ListServer.REFUSED -> ConnVerdict.LIST_REFUSED
        s.server == ListServer.DOWN -> ConnVerdict.LIST_DOWN
        s.internetMbps != null && s.internetMbps < HOME_MIN -> ConnVerdict.SLOW_INTERNET
        (s.listMbps != null && s.listMbps < LIST_MIN) || (s.serverMs ?: 0) >= SERVER_SLOW_MS -> ConnVerdict.LIST_SLOW
        s.internetMbps == null || s.listMbps == null -> ConnVerdict.GOOD_PARTIAL
        else -> ConnVerdict.GOOD
    }

    /** Mb/s de [bytes] em [ms]; null com amostra pequena demais para valer. */
    fun mbps(bytes: Long, ms: Long): Float? = if (bytes < MIN_BYTES || ms <= 0) null else bytes * 8f / 1000f / ms
    private const val MIN_BYTES = 100_000L
}

/**
 * Mede a internet (Cloudflare, sem identificar ninguém) e o servidor da lista, para dizer de quem é a culpa quando trava. A
 * velocidade da lista sai do começo de um filme dela; nada é guardado, e endereço, usuário e senha nunca vão para o registro.
 */
@Singleton
class ConnectionTest @Inject constructor(okBase: OkHttpClient, private val movies: MovieDao) {
    private val ok = okBase.newBuilder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(8, TimeUnit.SECONDS).callTimeout(20, TimeUnit.SECONDS).build()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun run(p: ProviderEntity?, onStep: (ConnSample) -> Unit): ConnSample = withContext(Dispatchers.IO) {
        var s = ConnSample(internetMbps = speed(INTERNET))
        onStep(s)
        if (p == null) return@withContext s
        s = server(p, s)
        onStep(s)
        if (s.server != ListServer.OK || s.busy) return@withContext s
        val movie = runCatching { movies.latestCopies(p.id, 1).firstOrNull() }.getOrNull()
        s.copy(listMbps = movie?.let { speed(it.streamUrl) })
    }

    private fun server(p: ProviderEntity, s: ConnSample): ConnSample {
        val base = when (p.kind) {
            "XTREAM" -> "${p.baseUrl.trimEnd('/')}/player_api.php".toHttpUrlOrNull()?.newBuilder()?.addQueryParameter("username", p.username)?.addQueryParameter("password", p.password)?.build()
            "M3U" -> p.baseUrl.toHttpUrlOrNull()
            else -> null
        } ?: return s
        val t0 = System.nanoTime()
        return try {
            val call = ok.newCall(Request.Builder().url(base).build())
            call.execute().use { r ->
                val ms = ((System.nanoTime() - t0) / 1_000_000).toInt()
                when {
                    r.code == 401 || r.code == 403 -> s.copy(server = ListServer.REFUSED, serverMs = ms)
                    !r.isSuccessful -> s.copy(server = ListServer.DOWN, serverMs = ms)
                    p.kind != "XTREAM" -> { call.cancel(); s.copy(server = ListServer.OK, serverMs = ms) }
                    else -> {
                        val root = runCatching { json.parseToJsonElement(r.body?.string().orEmpty()) as? JsonObject }.getOrNull()
                        val acc = root?.let { XtreamAccount.parse(it) }
                        when {
                            root == null -> s.copy(server = ListServer.DOWN, serverMs = ms)
                            runCatching { XtreamAuth.check(root) }.isFailure -> s.copy(server = ListServer.REFUSED, serverMs = ms)
                            else -> s.copy(server = ListServer.OK, serverMs = ms, busy = (acc?.maxConnections ?: 0) > 0 && (acc?.activeConnections ?: 0) >= (acc?.maxConnections ?: 0))
                        }
                    }
                }
            }
        } catch (e: IOException) { s.copy(server = ListServer.DOWN) }
    }

    /** Baixa por até [SAMPLE_MS] e joga fora; null se o endereço não responde. */
    private suspend fun speed(url: String): Float? {
        val ctx = coroutineContext
        val u = url.toHttpUrlOrNull() ?: return null
        val call = ok.newCall(Request.Builder().url(u).build())
        return try {
            call.execute().use { r ->
                val body = r.body
                if (!r.isSuccessful || body == null) return null
                val buf = ByteArray(64 * 1024)
                val input = body.byteStream()
                val t0 = System.nanoTime()
                var n = 0L
                fun ms() = (System.nanoTime() - t0) / 1_000_000
                while (ms() < SAMPLE_MS && n < MAX_BYTES) { ctx.ensureActive(); val k = input.read(buf); if (k < 0) break; n += k }
                ConnLogic.mbps(n, ms().coerceAtLeast(1))
            }
        } catch (e: IOException) { null } finally { call.cancel() }
    }

    private companion object {
        const val INTERNET = "https://speed.cloudflare.com/__down?bytes=25000000"
        const val SAMPLE_MS = 5_000L
        const val MAX_BYTES = 25_000_000L
    }
}
