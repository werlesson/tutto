package com.ultratv.tv.nativeapp.data.remote

import org.json.JSONObject

/** O que a página do celular pede ao app. */
interface PhoneBackupActions {
    /** Conteúdo do arquivo, já criptografado com [password]. */
    suspend fun save(password: String): String
    suspend fun restore(text: String, password: String): Restore

    enum class Restore { OK, BAD_PASSWORD, BAD_FILE }
}

/**
 * Backup pelo celular: baixar o arquivo ou mandar um de volta. Como no formulário da lista, nada é servido sem a chave do QR code, que é
 * nova a cada vez que a tela abre, e nada sai da rede de casa.
 */
class PhoneBackupRouter(private val token: String, private val lang: String, private val actions: PhoneBackupActions) : HttpHandler {
    override suspend fun handle(req: HttpRequest): HttpResponse {
        if (!RemoteRouter.sameToken(req.headers["x-key"] ?: req.query["k"], token)) return RemoteRouter.json(401, JSONObject().put("error", "unauthorized"))
        if (req.path == PATH && req.method == "GET") return HttpResponse(
            200, "text/html; charset=utf-8", PhoneBackupPage.html(lang).toByteArray(Charsets.UTF_8),
            mapOf("Content-Security-Policy" to "default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; connect-src 'self'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'"),
        )
        if (req.method != "POST" || (req.path != SAVE && req.path != RESTORE)) return RemoteRouter.json(404, JSONObject().put("error", "not_found"))
        val o = runCatching { JSONObject(req.body) }.getOrNull() ?: return RemoteRouter.json(400, JSONObject().put("error", "file"))
        val pass = o.optString("pass").take(200)
        if (req.path == SAVE) {
            // O arquivo leva a senha da lista: sem senha própria, não sai.
            if (pass.length < MIN_PASSWORD) return RemoteRouter.json(400, JSONObject().put("error", "short"))
            return HttpResponse(200, "application/json; charset=utf-8", actions.save(pass).toByteArray(Charsets.UTF_8))
        }
        return when (actions.restore(o.optString("data"), pass)) {
            PhoneBackupActions.Restore.OK -> RemoteRouter.json(200, JSONObject().put("ok", true))
            PhoneBackupActions.Restore.BAD_PASSWORD -> RemoteRouter.json(400, JSONObject().put("error", "pass"))
            PhoneBackupActions.Restore.BAD_FILE -> RemoteRouter.json(400, JSONObject().put("error", "file"))
        }
    }

    companion object {
        const val PATH = "/backup"
        const val SAVE = "/api/backup"
        const val RESTORE = "/api/restaurar"
        const val MIN_PASSWORD = 10
        const val MAX_BYTES = 6 * 1024 * 1024
    }
}

/** Servidor da página de backup: existe só enquanto a tela da TV está aberta. */
class PhoneBackupHost(private val lang: String, private val actions: PhoneBackupActions) : AutoCloseable {
    private var server: RemoteServer? = null
    private var closed = false

    /** Abre e devolve o endereço para o QR code; null = sem rede local. Chamar fora da thread principal. */
    @Synchronized
    fun open(): String? {
        if (closed || server != null) return null
        val ip = RemoteNet.pickLocalAddress(RemoteNet.interfaceAddresses()) ?: return null
        val token = RemoteNet.newToken()
        val s = runCatching { RemoteServer(PhoneBackupRouter(token, lang, actions), ip, firstPort = 8800, maxBody = PhoneBackupRouter.MAX_BYTES) }.getOrNull() ?: return null
        s.start(); server = s
        return "http://${ip.hostAddress}:${s.port}${PhoneBackupRouter.PATH}?k=$token"
    }

    @Synchronized
    override fun close() { closed = true; server?.close(); server = null }
}

/** Página do backup: um documento só, sem nada de fora, com as cores do Tutto+. Português, inglês e espanhol. */
object PhoneBackupPage {
    fun html(lang: String): String {
        val t = TEXTS[lang] ?: TEXTS.getValue("en")
        var s = TEMPLATE.replace("__LANG__", if (lang in TEXTS) lang else "en").replace("__MIN__", PhoneBackupRouter.MIN_PASSWORD.toString())
        t.forEach { (k, v) -> s = s.replace("{{$k}}", v) }
        return s
    }

    private val TEXTS = mapOf(
        "pt" to mapOf(
            "title" to "Backup do Tutto+", "sub" to "Listas, perfis, favoritos, histórico e preferências.",
            "save" to "Salvar no celular", "saveh" to "Crie uma senha para o arquivo, com 10 letras ou números. Sem ela, não dá para restaurar.", "pass" to "Senha do arquivo", "savebtn" to "Baixar backup",
            "rest" to "Restaurar na TV", "resth" to "Nada do que já está na TV é apagado.", "file" to "Arquivo de backup", "restbtn" to "Restaurar", "wait" to "Aguarde…",
            "saved" to "Arquivo baixado. Ele leva a senha da sua lista: não envie para outras pessoas.", "done" to "Pronto! Continue na TV.",
            "eshort" to "Use pelo menos 10 letras ou números.", "epass" to "Senha errada. Nada foi mudado na TV.", "efile" to "Este arquivo não é um backup do Tutto+. Nada foi mudado na TV.",
            "enofile" to "Escolha o arquivo primeiro.", "ebig" to "O arquivo é grande demais para ser um backup.", "eauth" to "Este código venceu. Aponte a câmera para o que está na TV.",
            "enet" to "Sem conexão com a TV. O celular está no mesmo Wi-Fi?", "priv" to "Vai direto entre a TV e o celular, pela rede da sua casa.",
        ),
        "en" to mapOf(
            "title" to "Tutto+ backup", "sub" to "Playlists, profiles, favourites, history and preferences.",
            "save" to "Save to the phone", "saveh" to "Create a password for the file, 10 letters or numbers. It cannot be restored without it.", "pass" to "File password", "savebtn" to "Download backup",
            "rest" to "Restore on the TV", "resth" to "Nothing already on the TV is deleted.", "file" to "Backup file", "restbtn" to "Restore", "wait" to "Please wait…",
            "saved" to "File downloaded. It holds your playlist password: do not send it to other people.", "done" to "Done! Continue on the TV.",
            "eshort" to "Use at least 10 letters or numbers.", "epass" to "Wrong password. Nothing changed on the TV.", "efile" to "This file is not a Tutto+ backup. Nothing changed on the TV.",
            "enofile" to "Choose the file first.", "ebig" to "The file is too big to be a backup.", "eauth" to "This code expired. Scan the one on the TV.",
            "enet" to "No connection to the TV. Is the phone on the same Wi-Fi?", "priv" to "Goes straight between the TV and the phone, over your home network.",
        ),
        "es" to mapOf(
            "title" to "Copia de Tutto+", "sub" to "Listas, perfiles, favoritos, historial y preferencias.",
            "save" to "Guardar en el móvil", "saveh" to "Crea una contraseña para el archivo, de 10 letras o números. Sin ella no se puede restaurar.", "pass" to "Contraseña del archivo", "savebtn" to "Descargar copia",
            "rest" to "Restaurar en la TV", "resth" to "No se borra nada de lo que ya está en la TV.", "file" to "Archivo de copia", "restbtn" to "Restaurar", "wait" to "Espera…",
            "saved" to "Archivo descargado. Lleva la contraseña de tu lista: no lo envíes a otras personas.", "done" to "¡Listo! Sigue en la TV.",
            "eshort" to "Usa al menos 10 letras o números.", "epass" to "Contraseña incorrecta. No cambió nada en la TV.", "efile" to "Este archivo no es una copia de Tutto+. No cambió nada en la TV.",
            "enofile" to "Elige primero el archivo.", "ebig" to "El archivo es demasiado grande para ser una copia.", "eauth" to "Este código caducó. Escanea el de la TV.",
            "enet" to "Sin conexión con la TV. ¿El móvil está en el mismo Wi-Fi?", "priv" to "Va directo entre la TV y el móvil, por la red de tu casa.",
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
body{margin:0;background:var(--bg);color:var(--text);font:16px/1.4 system-ui,-apple-system,"Segoe UI",Roboto,sans-serif}
main{max-width:460px;margin:0 auto;padding:28px 20px calc(28px + env(safe-area-inset-bottom))}
.brand{font-weight:800;font-size:18px;color:var(--acc)}
h1{font-size:28px;line-height:1.15;margin:18px 0 6px}
h2{font-size:20px;margin:0 0 4px}
p{margin:0;color:var(--mut)}
section{background:var(--card);border-radius:20px;padding:20px;margin-top:20px}
label{display:block;font-weight:700;margin:16px 0 8px}
input{width:100%;font:inherit;font-size:17px;padding:14px 16px;border-radius:12px;border:2px solid var(--line);background:var(--bg);color:var(--text);outline:none}
input:focus{border-color:var(--acc)}
button{width:100%;margin-top:18px;min-height:54px;border:0;border-radius:27px;background:var(--acc);color:var(--ink);font:inherit;font-size:18px;font-weight:800}
button:disabled{opacity:.6}
.msg{margin-top:12px;color:var(--err);font-weight:600}
.msg:empty{display:none}
.msg.ok{color:var(--acc)}
.priv{text-align:center;font-size:14px;margin-top:20px}
</style>
</head>
<body>
<main>
<div class="brand">Tutto+</div>
<h1>{{title}}</h1>
<p>{{sub}}</p>
<section>
<h2>{{save}}</h2>
<p>{{saveh}}</p>
<label for="p1">{{pass}}</label>
<input id="p1" type="password" autocomplete="new-password" autocapitalize="off" autocorrect="off" spellcheck="false">
<button id="b1" type="button">{{savebtn}}</button>
<div class="msg" id="m1" role="status" aria-live="polite"></div>
</section>
<section>
<h2>{{rest}}</h2>
<p>{{resth}}</p>
<label for="f2">{{file}}</label>
<input id="f2" type="file">
<label for="p2">{{pass}}</label>
<input id="p2" type="password" autocomplete="off" autocapitalize="off" autocorrect="off" spellcheck="false">
<button id="b2" type="button">{{restbtn}}</button>
<div class="msg" id="m2" role="status" aria-live="polite"></div>
</section>
<p class="priv">{{priv}}</p>
</main>
<script>
(function(){
var K=new URLSearchParams(location.search).get('k')||'';
function el(i){return document.getElementById(i)}
function say(i,m,ok){var x=el('m'+i);x.textContent=m;x.className=ok?'msg ok':'msg'}
function busy(i,on,label){var b=el('b'+i);b.disabled=on;b.textContent=on?'{{wait}}':label}
function post(path,body){return fetch(path,{method:'POST',headers:{'X-Key':K,'Content-Type':'application/json'},body:JSON.stringify(body)})}
el('b1').onclick=function(){
  if(el('p1').value.length<__MIN__){say(1,'{{eshort}}');el('p1').focus();return}
  say(1,'');busy(1,true);
  post('/api/backup',{pass:el('p1').value}).then(function(r){
    if(!r.ok){busy(1,false,'{{savebtn}}');say(1,r.status===401?'{{eauth}}':'{{eshort}}');return}
    return r.text().then(function(t){
      var a=document.createElement('a'),d=new Date();
      a.href=URL.createObjectURL(new Blob([t],{type:'application/octet-stream'}));
      a.download='tutto-backup-'+d.getFullYear()+'-'+('0'+(d.getMonth()+1)).slice(-2)+'-'+('0'+d.getDate()).slice(-2)+'.tutto';
      document.body.appendChild(a);a.click();a.remove();
      busy(1,false,'{{savebtn}}');say(1,'{{saved}}',true);
    });
  }).catch(function(){busy(1,false,'{{savebtn}}');say(1,'{{enet}}')});
};
el('b2').onclick=function(){
  var f=el('f2').files[0];
  if(!f){say(2,'{{enofile}}');return}
  if(f.size>4000000){say(2,'{{ebig}}');return}
  say(2,'');busy(2,true);
  f.text().then(function(t){return post('/api/restaurar',{pass:el('p2').value,data:t})}).then(function(r){
    busy(2,false,'{{restbtn}}');
    if(r.ok){say(2,'{{done}}',true);el('b2').disabled=true;return}
    if(r.status===401){say(2,'{{eauth}}');return}
    return r.json().then(function(j){say(2,j.error==='pass'?'{{epass}}':'{{efile}}')});
  }).catch(function(){busy(2,false,'{{restbtn}}');say(2,'{{enet}}')});
};
})();
</script>
</body>
</html>
"""
}
