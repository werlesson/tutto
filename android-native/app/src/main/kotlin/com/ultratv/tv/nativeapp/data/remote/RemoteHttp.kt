package com.ultratv.tv.nativeapp.data.remote

import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.net.URLDecoder
import java.security.MessageDigest

class HttpRequest(val method: String, val path: String, val query: Map<String, String>, val headers: Map<String, String>, val body: String)

class HttpResponse(val status: Int, val contentType: String, val body: ByteArray, val extraHeaders: Map<String, String> = emptyMap()) {
    val reason: String get() = when (status) {
        200 -> "OK"; 400 -> "Bad Request"; 401 -> "Unauthorized"; 404 -> "Not Found"; 405 -> "Method Not Allowed"
        413 -> "Payload Too Large"; 503 -> "Service Unavailable"; else -> "Error"
    }
    fun toBytes(): ByteArray {
        val head = StringBuilder("HTTP/1.1 $status $reason\r\nContent-Type: $contentType\r\nContent-Length: ${body.size}\r\nConnection: close\r\n")
        head.append("Cache-Control: no-store\r\nReferrer-Policy: no-referrer\r\nX-Content-Type-Options: nosniff\r\n")
        extraHeaders.forEach { (k, v) -> head.append("$k: $v\r\n") }
        head.append("\r\n")
        return head.toString().toByteArray(Charsets.ISO_8859_1) + body
    }
}

/** Quem responde às requisições do servidor local: o controle no celular, ou o formulário da lista. */
fun interface HttpHandler { suspend fun handle(req: HttpRequest): HttpResponse }

/** Lecture d'une requête HTTP/1.1 minimale (pas de keep-alive, pas de chunked) avec des limites strictes. */
object HttpParser {
    const val MAX_HEAD = 8 * 1024
    const val MAX_BODY = 4 * 1024

    class Bad(val status: Int) : Exception()

    fun read(input: InputStream, maxBody: Int = MAX_BODY): HttpRequest {
        val head = readHead(input)
        val lines = head.split("\r\n")
        val parts = lines.first().split(' ')
        if (parts.size < 3) throw Bad(400)
        val headers = HashMap<String, String>()
        for (l in lines.drop(1)) { val i = l.indexOf(':'); if (i > 0) headers[l.substring(0, i).trim().lowercase()] = l.substring(i + 1).trim() }
        val len = headers["content-length"]?.toIntOrNull() ?: 0
        if (len < 0 || len > maxBody) throw Bad(413)
        val body = if (len == 0) "" else {
            val buf = ByteArray(len); var n = 0
            while (n < len) { val r = input.read(buf, n, len - n); if (r < 0) throw Bad(400); n += r }
            String(buf, Charsets.UTF_8)
        }
        val target = parts[1]
        return HttpRequest(parts[0].uppercase(), target.substringBefore('?'), parseQuery(target.substringAfter('?', "")), headers, body)
    }

    private fun readHead(input: InputStream): String {
        val sb = java.io.ByteArrayOutputStream()
        var last4 = 0
        while (true) {
            val b = input.read()
            if (b < 0) throw Bad(400)
            sb.write(b)
            if (sb.size() > MAX_HEAD) throw Bad(413)
            last4 = (last4 shl 8) or b
            if (last4 == 0x0D0A0D0A) break
        }
        return String(sb.toByteArray(), Charsets.ISO_8859_1).trimEnd('\r', '\n')
    }

    fun parseQuery(raw: String): Map<String, String> {
        if (raw.isEmpty()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (kv in raw.split('&')) {
            if (kv.isEmpty()) continue
            val k = decode(kv.substringBefore('='))
            if (k !in out) out[k] = decode(kv.substringAfter('=', ""))
        }
        return out
    }

    private fun decode(s: String) = runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault("")
}

/**
 * Routage et contrôle du jeton, sans réseau (testable). RIEN n'est servi sans jeton valide, pas même la page ni un 404 :
 * une requête sans jeton reçoit toujours 401, qu'elle vise une route connue ou non.
 * Le jeton est lu dans `?k=` ou dans l'en-tête `X-Key` (la page l'envoie en en-tête, donc hors des journaux d'URL).
 */
class RemoteRouter(
    private val token: () -> String,
    private val api: RemoteApi,
    /** Porta HTTPS da página « Apontar » ; 0 = indisponível, e o botão não aparece. */
    private val securePort: () -> Int = { 0 },
    /** Ícone para a tela inicial do celular (PNG). */
    private val icon: () -> ByteArray? = { null },
    private val lang: suspend () -> String,
) : HttpHandler {

    override suspend fun handle(req: HttpRequest): HttpResponse {
        val sent = req.headers["x-key"] ?: req.query["k"]
        if (!sameToken(sent, token())) return json(401, JSONObject().put("error", "unauthorized"))
        return when (req.path) {
            "/r" -> if (req.method == "GET") page(RemotePage.html(lang(), securePort(), key = token()), socketHost(req)) else notAllowed()
            "/p" -> if (req.method == "GET") page(RemotePage.html(lang(), securePort(), point = true, key = token()), socketHost(req)) else notAllowed()
            "/app.webmanifest" -> if (req.method == "GET") manifest(if (req.query["p"] == "1") "/p" else "/r") else notAllowed()
            "/icone.png" -> icon()?.let { HttpResponse(200, "image/png", it) } ?: json(404, JSONObject().put("error", "not_found"))
            "/api/search" -> if (req.method == "GET") search(req) else notAllowed()
            "/api/now" -> if (req.method == "GET") now() else notAllowed()
            "/api/open" -> if (req.method == "POST") open(req) else notAllowed()
            "/api/control" -> if (req.method == "POST") control(req) else notAllowed()
            else -> json(404, JSONObject().put("error", "not_found"))
        }
    }

    /** O Safari antigo não aceita `'self'` para WebSocket: o endereço da TV vai por extenso. */
    private fun socketHost(req: HttpRequest): String =
        req.headers["host"]?.takeIf { Regex("[0-9.]+:[0-9]+").matches(it) }?.let { " ws://$it wss://$it" }.orEmpty()

    private fun page(html: String, connect: String = "") = HttpResponse(
        200, "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8),
        mapOf("Content-Security-Policy" to "default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; img-src 'self'; manifest-src 'self'; connect-src 'self'$connect; base-uri 'none'; form-action 'none'; frame-ancestors 'none'"),
    )

    /** « Adicionar à tela inicial »: nome, ícone e a página certa, já com a chave. */
    private fun manifest(start: String): HttpResponse {
        val image = JSONObject().put("src", "/icone.png?k=${token()}").put("sizes", "512x512").put("type", "image/png").put("purpose", "any maskable")
        val o = JSONObject().put("name", "Controle Tutto+").put("short_name", "Tutto+").put("id", start).put("start_url", "$start?k=${token()}").put("scope", "/")
            .put("display", "standalone").put("background_color", "#0a0e0d").put("theme_color", "#0a0e0d").put("icons", JSONArray().put(image))
        return HttpResponse(200, "application/manifest+json; charset=utf-8", o.toString().toByteArray(Charsets.UTF_8))
    }

    private suspend fun search(req: HttpRequest): HttpResponse {
        val q = req.query["q"].orEmpty().trim().take(80)
        val kind = req.query["t"] ?: RemoteKinds.MOVIE
        if (kind !in RemoteKinds.all) return json(400, JSONObject().put("error", "bad_kind"))
        val hits = if (q.length < 2) emptyList() else runCatching { api.search(q, kind) }.getOrDefault(emptyList())
        return json(200, searchJson(hits))
    }

    private fun now(): HttpResponse {
        val n = api.now()
        return json(200, JSONObject()
            .put("title", n.title ?: JSONObject.NULL).put("kind", n.kind ?: JSONObject.NULL)
            .put("playing", n.playing ?: JSONObject.NULL).put("player", n.playerShown))
    }

    private suspend fun open(req: HttpRequest): HttpResponse {
        val o = runCatching { JSONObject(req.body) }.getOrNull() ?: return json(400, JSONObject().put("error", "bad_json"))
        val kind = o.optString("kind"); val id = o.optLong("id", -1)
        if (kind !in RemoteKinds.all || id < 0) return json(400, JSONObject().put("error", "bad_target"))
        val ok = runCatching { api.open(kind, id) }.getOrDefault(false)
        return json(if (ok) 200 else 404, JSONObject().put("ok", ok))
    }

    private fun control(req: HttpRequest): HttpResponse {
        val o = runCatching { JSONObject(req.body) }.getOrNull() ?: return json(400, JSONObject().put("error", "bad_json"))
        val action = RemoteCommands.parse(o.optString("cmd")) ?: return json(400, JSONObject().put("error", "bad_command"))
        api.control(action)
        return json(200, JSONObject().put("ok", true))
    }

    private fun notAllowed() = json(405, JSONObject().put("error", "method_not_allowed"))

    companion object {
        /** Comparaison à temps constant. */
        fun sameToken(sent: String?, real: String): Boolean =
            !sent.isNullOrEmpty() && real.isNotEmpty() && MessageDigest.isEqual(sent.toByteArray(Charsets.UTF_8), real.toByteArray(Charsets.UTF_8))

        fun json(status: Int, o: JSONObject) = HttpResponse(status, "application/json; charset=utf-8", o.toString().toByteArray(Charsets.UTF_8))

        /** Réponse de `/api/search` : uniquement kind, id local, titre, année. */
        fun searchJson(hits: List<RemoteHit>): JSONObject = JSONObject().put("results", JSONArray().also { arr ->
            hits.forEach { h -> arr.put(JSONObject().put("kind", h.kind).put("id", h.id).put("title", h.title).also { if (h.year != null && h.year > 0) it.put("year", h.year) }) }
        })
    }
}
