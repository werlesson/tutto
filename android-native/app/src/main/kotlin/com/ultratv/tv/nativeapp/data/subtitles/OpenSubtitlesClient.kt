package com.ultratv.tv.nativeapp.data.subtitles

import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.tmdb.TmdbGateway
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class SubtitleHit(val id: String, val language: String, val release: String, val downloads: Int)

/** O que procurar: filme ([year]) ou episódio ([season] e [episode]). */
data class SubtitleQuery(val title: String, val year: Int? = null, val season: Int? = null, val episode: Int? = null)

sealed interface SubtitleDownload {
    data class Ok(val file: File) : SubtitleDownload
    /** Acabaram as legendas de hoje na conta do OpenSubtitles. */
    data object Quota : SubtitleDownload
    data object Failed : SubtitleDownload
    /** O código da casa falta ou foi trocado. */
    data object Code : SubtitleDownload
}

/** A função não aceitou o código da casa, ou ele ainda não foi digitado. */
class HomeCodeException : IOException("código da casa")

/**
 * Legendas do OpenSubtitles pela função do Tutto+ (servidor/api/legendas.js), que guarda a chave. Saem daqui só o título, o ano e o
 * número do episódio; nunca a lista, o servidor, o usuário ou a senha.
 */
@Singleton
class OpenSubtitlesClient internal constructor(okHttp: OkHttpClient, private val site: String?, private val code: suspend () -> String) {
    @Inject constructor(okHttp: OkHttpClient, prefs: UserPreferencesStore) : this(okHttp, TmdbGateway.site, { prefs.homeCode.first() })

    private val http = okHttp.newBuilder().followRedirects(false).followSslRedirects(false).readTimeout(40, TimeUnit.SECONDS).callTimeout(45, TimeUnit.SECONDS).build()

    /** A função respondeu que não tem chave: a busca fica desligada até o app abrir de novo. */
    @Volatile var serviceMissing: Boolean = false
        private set

    fun isAvailable(): Boolean = site != null && !serviceMissing

    /** Ordem: idioma preferido primeiro e, em cada um, as mais baixadas. IOException se o serviço falhar (diferente de « nada achado »). */
    suspend fun search(q: SubtitleQuery, languages: List<String>): List<SubtitleHit> = withContext(Dispatchers.IO) {
        val url = url("buscar")?.addQueryParameter("query", q.title)?.addQueryParameter("languages", languages.joinToString(","))?.apply {
            q.year?.let { addQueryParameter("year", "$it") }
            if (q.season != null && q.episode != null) { addQueryParameter("season", "${q.season}"); addQueryParameter("episode", "${q.episode}") }
        }?.build() ?: throw IOException("sem função")
        http.newCall(request(url)).execute().use { r ->
            if (r.code == 503) serviceMissing = true
            if (r.code == 401) throw HomeCodeException()
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            ordered(parseResults(r.body?.string().orEmpty()), languages)
        }
    }

    suspend fun download(hit: SubtitleHit, dir: File): SubtitleDownload = withContext(Dispatchers.IO) {
        try {
            val url = url("baixar")?.addQueryParameter("id", hit.id)?.build() ?: return@withContext SubtitleDownload.Failed
            http.newCall(request(url)).execute().use { r ->
                if (r.code == 429) return@withContext SubtitleDownload.Quota
                if (r.code == 401) return@withContext SubtitleDownload.Code
                val body = r.body
                if (!r.isSuccessful || body == null || body.contentLength() > MAX_BYTES) return@withContext SubtitleDownload.Failed
                dir.mkdirs()
                SubtitleDownload.Ok(File(dir, "sub-${hit.id.filter { it.isLetterOrDigit() }.take(24)}.srt").also { it.writeText(body.string()) })
            }
        } catch (e: HomeCodeException) { SubtitleDownload.Code } catch (e: IOException) { SubtitleDownload.Failed }
    }

    /** Só ASCII visível: outro caractere não cabe em cabeçalho e derrubaria o pedido. Sem código, nem sai do aparelho. */
    private suspend fun request(url: HttpUrl): Request {
        val c = code().filter { it in '!'..'~' }
        if (c.isEmpty()) throw HomeCodeException()
        return Request.Builder().url(url).header("X-Tutto-Codigo", c).build()
    }

    private fun url(action: String): HttpUrl.Builder? = site?.let { "$it/api/legendas/$action".toHttpUrlOrNull() }?.newBuilder()

    companion object {
        const val MAX_BYTES = 2L * 1024 * 1024
        fun parseResults(json: String): List<SubtitleHit> = runCatching {
            val a = JSONObject(json).optJSONArray("results") ?: return emptyList()
            (0 until a.length()).mapNotNull { i ->
                val o = a.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                SubtitleHit(id, o.optString("language"), o.optString("release"), o.optInt("downloads", 0))
            }.sortedByDescending { it.downloads }
        }.getOrDefault(emptyList())

        /** « pt » vale para pt-BR e pt-PT, com a brasileira na frente. */
        fun ordered(hits: List<SubtitleHit>, languages: List<String>): List<SubtitleHit> = hits.sortedBy { h ->
            val l = h.language.lowercase()
            val i = languages.indexOf(l.take(2)).let { if (it < 0) languages.size else it }
            i * 2 + if (l == "pt-pt") 1 else 0
        }
    }
}

/** Adianta ou atrasa todos os tempos de um SRT. É o que acerta a legenda feita para outra versão do filme. */
object SrtShift {
    private val TIME = Regex("""(\d{1,2}):(\d{2}):(\d{2})[,.](\d{3})""")
    const val STEP_MS = 500
    const val MAX_MS = 60_000

    fun shift(srt: String, ms: Int): String = if (ms == 0) srt else srt.lineSequence().joinToString("\n") { l ->
        if ("-->" !in l) l else TIME.replace(l) { m ->
            val (h, mi, s, f) = m.destructured
            val t = ((h.toLong() * 60 + mi.toLong()) * 60 + s.toLong()) * 1000 + f.toLong() + ms
            val v = t.coerceAtLeast(0)
            String.format(java.util.Locale.ROOT, "%02d:%02d:%02d,%03d", v / 3_600_000, v / 60_000 % 60, v / 1000 % 60, v % 1000)
        }
    }
}
