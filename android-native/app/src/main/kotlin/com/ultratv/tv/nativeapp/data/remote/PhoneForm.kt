package com.ultratv.tv.nativeapp.data.remote

import com.ultratv.tv.nativeapp.data.net.XtreamUrl
import org.json.JSONObject

/** A lista que chegou do celular: os mesmos campos do formulário da TV. */
data class PhoneSource(val name: String, val url: String, val user: String = "", val password: String = "")

/** Leitura do que o celular mandou. Pura. */
object PhoneSourceReader {
    /** Campo com problema, para a página marcar; [source] nulo nesse caso. */
    class Result(val source: PhoneSource?, val error: String? = null)

    /** [login] : a lista pede usuário e senha (Xtream Codes); senão, é só um endereço (M3U). */
    fun read(json: String, login: Boolean): Result {
        val o = runCatching { JSONObject(json) }.getOrNull() ?: return Result(null, "url")
        fun f(k: String, max: Int) = o.optString(k).trim().take(max)
        var url = f("url", 1_000)
        if (url.isNotEmpty() && !url.contains("://")) url = "http://$url"
        if (!isAddress(url)) return Result(null, "url")
        val name = f("name", 80); var user = f("user", 200); var pass = f("pass", 200)
        if (!login) return Result(PhoneSource(name, url))
        // Colou o link inteiro que o provedor mandou: servidor, usuário e senha saem dele.
        XtreamUrl.parse(url)?.let { c -> url = c.server; if (user.isEmpty()) user = c.username; if (pass.isEmpty()) pass = c.password }
        if (user.isEmpty()) return Result(null, "user")
        if (pass.isEmpty()) return Result(null, "pass")
        return Result(PhoneSource(name, url, user, pass))
    }

    private fun isAddress(s: String): Boolean =
        (s.startsWith("http://", true) || s.startsWith("https://", true)) && !runCatching { java.net.URI(s).host }.getOrNull().isNullOrBlank()
}

/**
 * Formulário da lista, preenchido no celular. Nada é servido sem a chave do QR code, que é nova a cada vez que o formulário abre.
 * O que chega vai direto para a tela da TV; nada é guardado nem enviado para fora da rede de casa.
 */
class PhoneFormRouter(
    private val token: String, private val lang: String, private val login: Boolean, private val onSource: (PhoneSource) -> Unit,
) : HttpHandler {
    override suspend fun handle(req: HttpRequest): HttpResponse {
        if (!RemoteRouter.sameToken(req.headers["x-key"] ?: req.query["k"], token)) return RemoteRouter.json(401, JSONObject().put("error", "unauthorized"))
        return when {
            req.path == PATH && req.method == "GET" -> HttpResponse(
                200, "text/html; charset=utf-8", PhoneFormPage.html(lang, login).toByteArray(Charsets.UTF_8),
                mapOf("Content-Security-Policy" to "default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; connect-src 'self'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'"),
            )
            req.path == API && req.method == "POST" -> {
                val r = PhoneSourceReader.read(req.body, login)
                if (r.source != null) { onSource(r.source); RemoteRouter.json(200, JSONObject().put("ok", true)) }
                else RemoteRouter.json(400, JSONObject().put("error", r.error))
            }
            else -> RemoteRouter.json(404, JSONObject().put("error", "not_found"))
        }
    }

    companion object {
        const val PATH = "/lista"
        const val API = "/api/lista"
    }
}

/** Servidor do formulário: existe só enquanto o formulário da TV está aberto. */
class PhoneFormHost(
    private val lang: String, private val login: Boolean,
    /** Site com a página que lembra a lista no celular (« https://… »); null = o QR code abre direto a página da TV. */
    private val site: String? = null,
    private val onSource: (PhoneSource) -> Unit,
) : AutoCloseable {
    private var server: RemoteServer? = null
    private var closed = false

    /** Abre e devolve o endereço para o QR code; null = sem rede local. Chamar fora da thread principal. */
    @Synchronized
    fun open(): String? {
        if (closed || server != null) return null
        val ip = RemoteNet.pickLocalAddress(RemoteNet.interfaceAddresses()) ?: return null
        val token = RemoteNet.newToken()
        val s = runCatching { RemoteServer(PhoneFormRouter(token, lang, login, onSource), ip, firstPort = FIRST_PORT) }.getOrNull() ?: return null
        s.start(); server = s
        return address(site.takeIf { login }, "${ip.hostAddress}:${s.port}", token)
    }

    @Synchronized
    override fun close() { closed = true; server?.close(); server = null }

    companion object {
        private const val FIRST_PORT = 8790

        /**
         * Endereço do QR code. Pelo [site], o endereço da TV e a chave vão depois do « # », que o navegador não manda ao servidor; a página
         * de lá devolve a lista para a da TV do mesmo jeito.
         */
        internal fun address(site: String?, tv: String, token: String): String =
            if (site != null) "$site/entrar#t=$tv&k=$token" else "http://$tv${PhoneFormRouter.PATH}?k=$token"
    }
}

/** Página do formulário: um documento só, sem nada de fora, com as cores do Tutto+. Português, inglês e espanhol. */
object PhoneFormPage {
    fun html(lang: String, login: Boolean): String {
        val t = TEXTS[lang] ?: TEXTS.getValue("en")
        var s = TEMPLATE.replace("__LANG__", if (lang in TEXTS) lang else "en").replace("__LOGIN__", if (login) "" else "hidden")
        t.forEach { (k, v) -> s = s.replace("{{$k}}", v) }
        return s.replace("__URLPH__", if (login) "http://servidor:porta" else "https://servidor/lista.m3u")
            .replace("__URLLABEL__", if (login) t.getValue("url") else t.getValue("m3u"))
    }

    private val TEXTS = mapOf(
        "pt" to mapOf(
            "title" to "Sua lista", "sub" to "Preencha aqui. A TV conecta sozinha.", "url" to "Endereço do servidor", "m3u" to "Link da lista",
            "hint" to "Recebeu um link inteiro? Cole aqui.", "user" to "Usuário", "pass" to "Senha", "name" to "Nome (opcional)", "nameph" to "ex.: Sala de estar",
            "show" to "Mostrar", "hide" to "Esconder", "send" to "Enviar para a TV", "sending" to "Enviando…", "done" to "Pronto! Continue na TV.",
            "eurl" to "Confira o endereço.", "euser" to "Falta o usuário.", "epass" to "Falta a senha.", "eauth" to "Este código venceu. Aponte a câmera para o que está na TV.",
            "enet" to "Sem conexão com a TV. O celular está no mesmo Wi-Fi?", "priv" to "Vai direto para a TV, pela rede da sua casa.",
        ),
        "en" to mapOf(
            "title" to "Your playlist", "sub" to "Fill it in here. The TV connects by itself.", "url" to "Server address", "m3u" to "Playlist link",
            "hint" to "Got one full link? Paste it here.", "user" to "Username", "pass" to "Password", "name" to "Name (optional)", "nameph" to "e.g. Living room",
            "show" to "Show", "hide" to "Hide", "send" to "Send to the TV", "sending" to "Sending…", "done" to "Done! Continue on the TV.",
            "eurl" to "Check the address.", "euser" to "The username is missing.", "epass" to "The password is missing.", "eauth" to "This code expired. Scan the one on the TV.",
            "enet" to "No connection to the TV. Is the phone on the same Wi-Fi?", "priv" to "Goes straight to the TV, over your home network.",
        ),
        "es" to mapOf(
            "title" to "Tu lista", "sub" to "Rellena aquí. La TV se conecta sola.", "url" to "Dirección del servidor", "m3u" to "Enlace de la lista",
            "hint" to "¿Recibiste un enlace completo? Pégalo aquí.", "user" to "Usuario", "pass" to "Contraseña", "name" to "Nombre (opcional)", "nameph" to "ej.: Sala",
            "show" to "Mostrar", "hide" to "Ocultar", "send" to "Enviar a la TV", "sending" to "Enviando…", "done" to "¡Listo! Sigue en la TV.",
            "eurl" to "Revisa la dirección.", "euser" to "Falta el usuario.", "epass" to "Falta la contraseña.", "eauth" to "Este código caducó. Escanea el de la TV.",
            "enet" to "Sin conexión con la TV. ¿El móvil está en el mismo Wi-Fi?", "priv" to "Va directo a la TV, por la red de tu casa.",
        ),
    )

    private val TEMPLATE = """<!doctype html>
<html lang="__LANG__">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta name="color-scheme" content="dark">
<meta name="referrer" content="no-referrer">
<title>Tutto+</title>
<style>
:root{--bg:#0a0e0d;--card:#161f1c;--line:#2a3833;--text:#f4f7f6;--mut:#a8b3ae;--acc:#12ce8c;--ink:#04140d;--err:#ff8a8a}
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
[hidden]{display:none!important}
body{margin:0;background:var(--bg);color:var(--text);font:16px/1.4 system-ui,-apple-system,"Segoe UI",Roboto,sans-serif}
main{max-width:460px;margin:0 auto;padding:28px 20px calc(28px + env(safe-area-inset-bottom))}
.brand{font-weight:800;font-size:18px;color:var(--acc)}
h1{font-size:28px;line-height:1.15;margin:18px 0 6px}
p{margin:0;color:var(--mut)}
label{display:block;font-weight:700;margin:20px 0 8px}
input{width:100%;font:inherit;font-size:17px;padding:15px 16px;border-radius:12px;border:2px solid var(--line);background:var(--card);color:var(--text);outline:none}
input:focus{border-color:var(--acc)}
.small{font-size:14px;margin-top:6px}
.pw{display:flex;gap:8px}.pw input{flex:1;min-width:0}
.pw button{border:2px solid var(--line);background:var(--card);color:var(--text);border-radius:12px;padding:0 14px;font:inherit;font-size:15px}
#send{width:100%;margin-top:26px;min-height:56px;border:0;border-radius:28px;background:var(--acc);color:var(--ink);font:inherit;font-size:18px;font-weight:800}
#send:disabled{opacity:.6}
#msg{min-height:24px;margin-top:14px;text-align:center;color:var(--err);font-weight:600}
#msg.ok{color:var(--acc);font-size:20px}
.priv{text-align:center;font-size:14px;margin-top:18px}
</style>
</head>
<body>
<main>
<div class="brand">Tutto+</div>
<h1>{{title}}</h1>
<p>{{sub}}</p>
<form id="f" autocomplete="off" novalidate>
<label for="url">__URLLABEL__</label>
<input id="url" type="url" inputmode="url" autocapitalize="off" autocorrect="off" spellcheck="false" placeholder="__URLPH__">
<p class="small" __LOGIN__>{{hint}}</p>
<div __LOGIN__>
<label for="user">{{user}}</label>
<input id="user" type="text" autocapitalize="off" autocorrect="off" spellcheck="false" autocomplete="off">
<label for="pass">{{pass}}</label>
<div class="pw"><input id="pass" type="password" autocapitalize="off" autocorrect="off" spellcheck="false" autocomplete="new-password"><button id="eye" type="button">{{show}}</button></div>
</div>
<label for="name">{{name}}</label>
<input id="name" type="text" maxlength="80" placeholder="{{nameph}}">
<button id="send" type="submit">{{send}}</button>
</form>
<div id="msg" role="status" aria-live="polite"></div>
<p class="priv">{{priv}}</p>
</main>
<script>
(function(){
var K=new URLSearchParams(location.search).get('k')||'';
function el(i){return document.getElementById(i)}
var E={url:'{{eurl}}',user:'{{euser}}',pass:'{{epass}}'};
function say(m,ok){var x=el('msg');x.textContent=m;x.className=ok?'ok':''}
el('eye').onclick=function(){var p=el('pass'),s=p.type==='password';p.type=s?'text':'password';this.textContent=s?'{{hide}}':'{{show}}'};
el('f').onsubmit=function(ev){
  ev.preventDefault();
  var b=el('send');b.disabled=true;b.textContent='{{sending}}';say('');
  function back(){b.disabled=false;b.textContent='{{send}}'}
  fetch('/api/lista',{method:'POST',headers:{'X-Key':K,'Content-Type':'application/json'},body:JSON.stringify({name:el('name').value,url:el('url').value,user:el('user').value,pass:el('pass').value})})
  .then(function(r){
    if(r.ok){el('f').hidden=true;say('{{done}}',true);return}
    if(r.status===401){back();say('{{eauth}}');return}
    return r.json().then(function(j){back();say(E[j.error]||E.url);var f=el(j.error);if(f)f.focus()});
  }).catch(function(){back();say('{{enet}}')});
};
// Veio da página que lembra a lista: preenche e envia, sem deixar os dados no endereço nem no histórico.
var m=/^#l=([A-Za-z0-9_-]+)$/.exec(location.hash);
if(m){
  history.replaceState(null,'',location.pathname+location.search);
  try{
    var b=atob(m[1].replace(/-/g,'+').replace(/_/g,'/')),u=new Uint8Array(b.length);
    for(var i=0;i<b.length;i++)u[i]=b.charCodeAt(i);
    var o=JSON.parse(new TextDecoder().decode(u));
    el('url').value=o.url||'';el('user').value=o.user||'';el('pass').value=o.pass||'';el('name').value=o.name||'';
    el('f').onsubmit({preventDefault:function(){}});
  }catch(e){}
}
})();
</script>
</body>
</html>
"""
}
