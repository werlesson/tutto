package com.ultratv.tv.nativeapp.data.remote

/**
 * O controle no celular, em um documento só, sem nada de fora: Setas, Apontar e Buscar, na identidade do Tutto+ (cores da paleta escura).
 * `/r` abre em Setas e `/p` em Apontar. Em HTTP o navegador não libera o sensor: a aba Apontar explica o aviso do certificado e leva ao
 * endereço HTTPS ([securePort]), onde a página inteira continua funcionando. Os títulos entram com `textContent`, nunca como HTML ; a
 * chave é lida do endereço e volta no cabeçalho `X-Key`.
 */
object RemotePage {
    private val LANGS = setOf("pt", "fr", "en", "es", "ar")

    fun html(lang: String, securePort: Int = 0, point: Boolean = false, key: String = ""): String {
        val l = if (lang in LANGS) lang else "en"
        return TEMPLATE.replace("__LANG__", l).replace("__DIR__", if (l == "ar") "rtl" else "ltr")
            .replace("__SECURE__", securePort.toString()).replace("__TAB__", if (point) "point" else "keys")
            .replace("__KEY__", key).replace("__P__", if (point) "1" else "0")
    }

    private val TEMPLATE = """<!doctype html>
<html lang="__LANG__" dir="__DIR__">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover,user-scalable=no">
<meta name="color-scheme" content="dark">
<meta name="theme-color" content="#0a0e0d">
<meta name="referrer" content="no-referrer">
<title>Controle Tutto+</title>
<link rel="manifest" href="/app.webmanifest?k=__KEY__&amp;p=__P__">
<link rel="icon" type="image/png" sizes="512x512" href="/icone.png?k=__KEY__">
<link rel="apple-touch-icon" href="/icone.png?k=__KEY__">
<meta name="mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-status-bar-style" content="black">
<meta name="apple-mobile-web-app-title" content="Tutto+">
<style>
:root{--bg:#0a0e0d;--deep:#0e1412;--card:#161f1c;--btn:#1c2724;--line:#2a3833;--text:#f4f7f6;--mut:#a8b3ae;--acc:#12ce8c;--ink:#04140d;--soft:#6ee7b7;--pick:#0e2a1e;--err:#ff8a8a}
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent;-webkit-touch-callout:none}
[hidden]{display:none!important}
html,body{margin:0;height:100%;overflow:hidden;overscroll-behavior:none;background:var(--bg);color:var(--text);font:16px/1.35 system-ui,-apple-system,Segoe UI,Roboto,sans-serif;-webkit-user-select:none;user-select:none}
body{display:flex;flex-direction:column;height:100dvh;padding-top:env(safe-area-inset-top)}
button{font:inherit;color:inherit;border:0;background:none;padding:0;touch-action:manipulation}
button:focus-visible,input:focus-visible{outline:2px solid var(--soft);outline-offset:2px}
svg{display:block;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round;stroke-linejoin:round}
.f{fill:currentColor}
header{display:flex;align-items:center;justify-content:space-between;padding:14px 20px 10px}
.logo{height:26px;width:89px;stroke-width:28;stroke-linecap:butt;stroke-linejoin:miter}
.top{display:flex;align-items:center;gap:6px}
#full{width:44px;height:44px;margin:-9px -12px -9px 0;display:grid;place-items:center;color:var(--mut)}
#st{display:flex;align-items:center;gap:8px;color:var(--mut);font-size:14px}
#st:before{content:"";width:8px;height:8px;border-radius:50%;background:var(--err)}
#st.on:before{background:var(--acc)}
main{flex:1;min-height:0;display:flex;flex-direction:column;padding:4px 16px 0}
.view{flex:1;min-height:0;display:flex;flex-direction:column;gap:12px}
/* Apontar */
#pad{position:relative;flex:1;min-height:120px;touch-action:none;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px;padding:24px;text-align:center;border-radius:28px;background:var(--card);transition:background .15s}
#pad.held{background:var(--pick)}
#orb{width:104px;height:104px;margin-bottom:14px;border-radius:50%;display:grid;place-items:center;background:var(--btn);color:var(--text);transition:background .15s,color .15s}
#pad.held #orb{background:var(--acc);color:var(--ink)}
#pad b{font-size:19px}
#pad p{margin:0;color:var(--mut);max-width:30ch;transition:opacity .2s}
#pad.held b,#pad.held p{opacity:0}
#gear{position:absolute;top:8px;inset-inline-end:8px;width:48px;height:48px;display:grid;place-items:center;color:var(--mut);border-radius:50%}
#cfg{display:flex;flex-direction:column;gap:14px;padding:16px;border-radius:24px;background:var(--card)}
.seg{display:flex;gap:4px;padding:4px;border-radius:99px;background:var(--deep)}
.seg button{flex:1;min-height:44px;border-radius:99px;color:var(--mut);font-weight:600}
.seg button[aria-pressed=true]{background:var(--pick);color:var(--soft)}
.speed{display:flex;align-items:center;gap:14px;color:var(--mut)}
.speed input{flex:1;min-width:0;accent-color:var(--acc);height:32px}
#gate{flex:1;display:flex;flex-direction:column;justify-content:center;gap:14px;padding:8px 8px 16px}
#gate h2{margin:0;font-size:24px;line-height:1.2;text-wrap:balance}
#gate p{margin:0;color:var(--mut);max-width:38ch}
.cta{min-height:54px;padding:0 24px;border-radius:99px;background:var(--acc);color:var(--ink);font-weight:700}
.quiet{min-height:48px;border-radius:99px;color:var(--soft);font-weight:600}
/* Setas */
#keys{align-items:center;justify-content:center}
#dial{position:relative;width:min(78vw,46dvh,340px);aspect-ratio:1;border-radius:50%;background:var(--card);direction:ltr;touch-action:none}
#dial button{position:absolute;display:grid;place-items:center;color:var(--mut)}
#dial .u,#dial .d{left:30%;width:40%;height:30%}#dial .l,#dial .r{top:30%;height:40%;width:30%}
#dial .u{top:0}#dial .d{bottom:0}#dial .l{left:0}#dial .r{right:0}
#dial .ok{inset:30%;border-radius:50%;background:var(--btn);color:var(--text);font-weight:700;font-size:20px}
#dial button:active{color:var(--acc)}#dial .ok:active{background:var(--acc);color:var(--ink)}
/* Buscar */
.field{display:flex;align-items:center;gap:10px;padding:0 18px;border-radius:99px;background:var(--card);color:var(--mut)}
.field input{flex:1;min-width:0;height:52px;border:0;background:none;outline:none;color:var(--text);font:inherit;font-size:17px;-webkit-user-select:text;user-select:text}
#list{flex:1;min-height:0;overflow-y:auto;overscroll-behavior:contain;padding-bottom:8px}
.item{display:flex;align-items:center;gap:12px;width:100%;min-height:56px;padding:8px 6px;text-align:start;border-bottom:1px solid var(--line)}
.item:active{background:var(--card)}
.item b{flex:1;min-width:0;font-weight:600;overflow:hidden;text-overflow:ellipsis}
.item i{color:var(--mut);font-style:normal;font-size:14px;font-variant-numeric:tabular-nums}
#hint{color:var(--mut);text-align:center;margin:40px 8px}
/* Embaixo */
.dock{padding:12px 16px 0}
#play{display:flex;align-items:center;gap:4px;margin-bottom:10px;padding:6px 6px 6px 16px;border-radius:99px;background:var(--deep)}
#now{flex:1;min-width:0;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;font-size:15px;font-weight:600}
#play button{width:44px;height:44px;border-radius:50%;display:grid;place-items:center;font-size:14px;font-weight:600;color:var(--mut)}
#play #pp{background:var(--text);color:var(--bg)}
.acts{display:flex;gap:10px}
.acts button{flex:1;min-height:52px;display:flex;align-items:center;justify-content:center;gap:10px;border-radius:99px;background:var(--btn);font-weight:600}
.acts button:active,#play button:active{background:var(--acc);color:var(--ink)}
nav{display:flex;padding:8px 8px calc(8px + env(safe-area-inset-bottom))}
nav button{flex:1;min-height:56px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;font-size:13px;font-weight:600;color:var(--mut)}
nav button[aria-selected=true]{color:var(--soft)}
#toast{position:fixed;left:50%;top:calc(14px + env(safe-area-inset-top));transform:translateX(-50%);z-index:30;max-width:90%;padding:11px 18px;border-radius:99px;background:var(--text);color:var(--bg);font-weight:600}
@media (max-height:640px){#orb{width:72px;height:72px;margin-bottom:6px}.acts button{min-height:46px}header{padding:10px 20px 6px}}
@media (prefers-reduced-motion:reduce){*{transition:none!important}}
</style>
</head>
<body>
<header>
<svg class="logo" viewBox="22 20 616 180" role="img" aria-label="Tutto+"><path d="M50 62V160a26 26 0 0 0 26 26H92M22 104H92M130 90V144a42 42 0 0 0 84 0V90"/><path stroke="#12ce8c" d="M286 62V160a26 26 0 0 0 26 26H328M372 20V160a26 26 0 0 0 26 26H414M258 104H414M574 104H638M606 72V136"/><path class="f" stroke="none" fill-rule="evenodd" d="M438 144a56 56 0 1 0 112 0a56 56 0 1 0-112 0ZM476 112V176L530 144Z"/></svg>
<div class="top"><span id="st" role="status"></span><button id="full" hidden><svg width="20" height="20" viewBox="0 0 24 24"><path d="M9 4H4v5M15 4h5v5M9 20H4v-5M15 20h5v-5"/></svg></button></div>
</header>
<main>
<section class="view" id="point" hidden>
<div id="gate" hidden><h2 id="g1"></h2><p id="g2"></p><button class="cta" id="go"></button><button class="quiet" id="tp"></button></div>
<div id="cfg" hidden><div class="seg"><button id="m1"></button><button id="m2"></button></div><label class="speed"><span id="sl"></span><input id="sp" type="range" min="1" max="9" step="1"></label></div>
<div id="pad"><div id="orb"><svg width="44" height="44" viewBox="0 0 24 24"><path class="f" d="M5 4l5.2 15.2 3-6.8 6.8-3z"/></svg></div><b id="t1"></b><p id="t2"></p></div>
<button class="cta" id="ask" hidden></button>
</section>
<section class="view" id="keys" hidden>
<div id="dial">
<button class="u" data-k="up"><svg width="32" height="32" viewBox="0 0 24 24"><path d="M6 15l6-6 6 6"/></svg></button>
<button class="l" data-k="left"><svg width="32" height="32" viewBox="0 0 24 24"><path d="M15 6l-6 6 6 6"/></svg></button>
<button class="ok" data-k="ok">OK</button>
<button class="r" data-k="right"><svg width="32" height="32" viewBox="0 0 24 24"><path d="M9 6l6 6-6 6"/></svg></button>
<button class="d" data-k="down"><svg width="32" height="32" viewBox="0 0 24 24"><path d="M6 9l6 6 6-6"/></svg></button>
</div>
</section>
<section class="view" id="find" hidden>
<div class="field"><svg width="20" height="20" viewBox="0 0 24 24"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg><input id="q" type="search" enterkeyhint="search" autocomplete="off" autocapitalize="off" spellcheck="false"></div>
<div class="seg" id="kinds"><button data-t="movie"></button><button data-t="series"></button><button data-t="live"></button></div>
<div id="list"><div id="hint"></div></div>
</section>
</main>
<div class="dock">
<div id="play" hidden><span id="now"></span><button data-c="back10">&minus;10</button><button data-c="prev" class="lv"><svg width="20" height="20" viewBox="0 0 24 24"><path class="f" d="M18 6v12l-9-6zM6 6v12"/></svg></button><button id="pp" data-c="playpause"><svg width="20" height="20" viewBox="0 0 24 24"><path id="ppi" class="f" d=""/></svg></button><button data-c="next" class="lv"><svg width="20" height="20" viewBox="0 0 24 24"><path class="f" d="M6 6v12l9-6zM18 6v12"/></svg></button><button data-c="fwd10">+10</button></div>
<div class="acts"><button data-k="back"><svg width="20" height="20" viewBox="0 0 24 24"><path d="M9 7L4 12l5 5M4 12h11a5 5 0 0 1 0 10"/></svg><span id="bk"></span></button><button id="ce"><svg width="20" height="20" viewBox="0 0 24 24"><circle cx="12" cy="12" r="4"/><path d="M12 2v4M12 18v4M2 12h4M18 12h4"/></svg><span id="cl"></span></button></div>
</div>
<nav role="tablist">
<button role="tab" data-v="keys"><svg width="24" height="24" viewBox="0 0 24 24"><path d="M9 4h6v5h5v6h-5v5H9v-5H4V9h5z"/></svg><span></span></button>
<button role="tab" data-v="point"><svg width="24" height="24" viewBox="0 0 24 24"><path d="M5 4l5.2 15.2 3-6.8 6.8-3z"/></svg><span></span></button>
<button role="tab" data-v="find"><svg width="24" height="24" viewBox="0 0 24 24"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg><span></span></button>
</nav>
<div id="toast" role="status" hidden></div>
<script>
(function(){
var T={
pt:{full:'Tela cheia',keys:'Setas',point:'Apontar',find:'Buscar',a1:'Segure e mexa o celular',a2:'Toque curto clica. Dois dedos rolam. Na borda da TV, a tela anda sozinha.',b1:'Arraste o dedo',b2:'Toque curto clica. Dois dedos rolam.',m1:'Movimento',m2:'Touchpad',sp:'Velocidade',cfg:'Opções do cursor',bk:'Voltar',ce:'Centralizar',on:'Conectado',off:'Reconectando…',ask:'Permitir movimento',no:'Este navegador não liberou o movimento. Use como touchpad.',g1:'O celular vira o cursor da TV',g2:'O navegador vai avisar que a conexão não é particular: o certificado é da sua própria TV, e tudo fica na rede de casa. Toque em Avançado e continue.',go:'Continuar',tp:'Usar só como touchpad',ph:'Buscar na TV',movie:'Filmes',series:'Séries',live:'Ao vivo',type:'Digite pelo menos 2 letras.',none:'Nada encontrado.',opened:'Abriu na TV',err:'Não deu certo. Tente de novo.',auth:'Este link venceu. Leia o QR code da TV de novo.'},
en:{full:'Full screen',keys:'Arrows',point:'Point',find:'Search',a1:'Hold and move your phone',a2:'A short tap clicks. Two fingers scroll. At the edge of the TV, the screen moves by itself.',b1:'Drag your finger',b2:'A short tap clicks. Two fingers scroll.',m1:'Motion',m2:'Touchpad',sp:'Speed',cfg:'Cursor options',bk:'Back',ce:'Center',on:'Connected',off:'Reconnecting…',ask:'Allow motion',no:'This browser did not allow motion. Use it as a touchpad.',g1:'Your phone becomes the TV cursor',g2:'The browser will warn that the connection is not private: the certificate belongs to your own TV, and everything stays on your home network. Tap Advanced and continue.',go:'Continue',tp:'Use only as a touchpad',ph:'Search on the TV',movie:'Movies',series:'Series',live:'Live',type:'Type at least 2 letters.',none:'No results.',opened:'Opened on the TV',err:'That did not work. Try again.',auth:'This link expired. Scan the QR code on the TV again.'},
fr:{full:'Plein écran',keys:'Flèches',point:'Pointer',find:'Rechercher',a1:'Maintenez et bougez le téléphone',a2:'Un appui court clique. Deux doigts font défiler. Au bord de la TV, l’écran avance tout seul.',b1:'Glissez le doigt',b2:'Un appui court clique. Deux doigts font défiler.',m1:'Mouvement',m2:'Pavé tactile',sp:'Vitesse',cfg:'Options du curseur',bk:'Retour',ce:'Centrer',on:'Connecté',off:'Reconnexion…',ask:'Autoriser le mouvement',no:'Ce navigateur n’a pas autorisé le mouvement. Utilisez le pavé tactile.',g1:'Le téléphone devient le curseur de la TV',g2:'Le navigateur va signaler une connexion non privée : le certificat est celui de votre TV, et tout reste sur votre réseau. Touchez Paramètres avancés, puis continuez.',go:'Continuer',tp:'Seulement en pavé tactile',ph:'Rechercher sur la TV',movie:'Films',series:'Séries',live:'Direct',type:'Tapez au moins 2 lettres.',none:'Aucun résultat.',opened:'Ouvert sur la TV',err:'Échec. Réessayez.',auth:'Ce lien a expiré. Scannez de nouveau le QR code de la TV.'},
es:{full:'Pantalla completa',keys:'Flechas',point:'Apuntar',find:'Buscar',a1:'Mantén pulsado y mueve el móvil',a2:'Un toque corto hace clic. Dos dedos desplazan. En el borde de la TV, la pantalla avanza sola.',b1:'Arrastra el dedo',b2:'Un toque corto hace clic. Dos dedos desplazan.',m1:'Movimiento',m2:'Panel táctil',sp:'Velocidad',cfg:'Opciones del cursor',bk:'Atrás',ce:'Centrar',on:'Conectado',off:'Reconectando…',ask:'Permitir movimiento',no:'Este navegador no permitió el movimiento. Úsalo como panel táctil.',g1:'El móvil se convierte en el cursor de la TV',g2:'El navegador avisará de que la conexión no es privada: el certificado es de tu propia TV y todo queda en tu red. Toca Configuración avanzada y continúa.',go:'Continuar',tp:'Usar solo como panel táctil',ph:'Buscar en la TV',movie:'Películas',series:'Series',live:'En directo',type:'Escribe al menos 2 letras.',none:'Sin resultados.',opened:'Abierto en la TV',err:'No funcionó. Inténtalo de nuevo.',auth:'Este enlace caducó. Escanea de nuevo el código QR de la TV.'},
ar:{full:'ملء الشاشة',keys:'الأسهم',point:'تأشير',find:'بحث',a1:'اضغط مطولًا وحرّك الهاتف',a2:'لمسة قصيرة تنقر. إصبعان للتمرير. عند حافة التلفاز تتحرك الشاشة وحدها.',b1:'اسحب إصبعك',b2:'لمسة قصيرة تنقر. إصبعان للتمرير.',m1:'الحركة',m2:'لوحة لمس',sp:'السرعة',cfg:'خيارات المؤشر',bk:'رجوع',ce:'توسيط',on:'متصل',off:'إعادة الاتصال…',ask:'السماح بالحركة',no:'لم يسمح المتصفح بالحركة. استخدمه كلوحة لمس.',g1:'هاتفك يصبح مؤشر التلفاز',g2:'سيحذرك المتصفح من أن الاتصال ليس خاصًا: الشهادة من تلفازك نفسه، وكل شيء يبقى داخل شبكتك. اضغط على خيارات متقدمة ثم تابع.',go:'متابعة',tp:'لوحة لمس فقط',ph:'ابحث على التلفاز',movie:'أفلام',series:'مسلسلات',live:'مباشر',type:'اكتب حرفين على الأقل.',none:'لا نتائج.',opened:'تم الفتح على التلفاز',err:'لم ينجح ذلك. حاول مجددًا.',auth:'انتهت صلاحية الرابط. امسح رمز التلفاز مجددًا.'}
};
var S=T['__LANG__'],SP=__SECURE__,K=new URLSearchParams(location.search).get('k')||'',safe=window.isSecureContext;
function el(i){return document.getElementById(i)}
function all(q,f){Array.prototype.forEach.call(document.querySelectorAll(q),f)}
function load(k,d){try{return localStorage.getItem(k)||d}catch(e){return d}}
function save(k,v){try{localStorage.setItem(k,v)}catch(e){}}
function buzz(n){if(navigator.vibrate)navigator.vibrate(n)}
function toast(m){var t=el('toast');t.textContent=m;t.hidden=false;clearTimeout(toast.h);toast.h=setTimeout(function(){t.hidden=true},2600)}

// Conexão com a TV
var ws=null;
function status(on){el('st').className=on?'on':'';el('st').textContent=on?S.on:S.off}
function connect(){
  ws=new WebSocket((location.protocol==='https:'?'wss://':'ws://')+location.host+'/ws?k='+encodeURIComponent(K));
  ws.onopen=function(){status(true)};
  ws.onclose=function(){status(false);setTimeout(connect,1000)};
}
function send(m){if(ws&&ws.readyState===1&&ws.bufferedAmount<1024){ws.send(m);return true}return false}
setInterval(function(){send('p')},2000);
function api(path,body){
  var o={headers:{'X-Key':K}};
  if(body){o.method='POST';o.headers['Content-Type']='application/json';o.body=JSON.stringify(body)}
  return fetch(path,o).then(function(r){
    if(r.status===401){toast(S.auth);throw 0}
    return r.json().then(function(j){return{ok:r.ok,j:j}});
  });
}

// Abas
var tab='';
function show(v){
  tab=v;save('tab',v);
  ['keys','point','find'].forEach(function(x){el(x).hidden=x!==v});
  all('nav button',function(b){b.setAttribute('aria-selected',b.getAttribute('data-v')===v)});
  el('ce').hidden=v!=='point'||!el('gate').hidden;
  if(v==='point')enter();
}
all('nav button',function(b){b.lastChild.textContent=S[b.getAttribute('data-v')];b.onclick=function(){show(b.getAttribute('data-v'))}});

// Tela cheia: some a barra do navegador (no iPhone, isso vem ao adicionar à tela inicial)
if(document.fullscreenEnabled&&!matchMedia('(display-mode: standalone)').matches){
  el('full').hidden=false;el('full').setAttribute('aria-label',S.full);
  el('full').onclick=function(){if(document.fullscreenElement)document.exitFullscreen();else document.documentElement.requestFullscreen().catch(function(){})};
}

// Setas: segurar repete
function key(k){if(send('k '+k))buzz(10);else api('/api/control',{cmd:k}).catch(function(){})}
all('[data-k]',function(b){
  var k=b.getAttribute('data-k'),h=0,rep=k!=='ok'&&k!=='back';
  b.setAttribute('aria-label',k==='back'?S.bk:k);
  function stop(){clearTimeout(h);h=0}
  if(!rep){b.onclick=function(){key(k)};return}
  b.addEventListener('pointerdown',function(e){e.preventDefault();stop();key(k);h=setTimeout(function again(){key(k);h=setTimeout(again,130)},380)});
  ['pointerup','pointercancel','pointerleave'].forEach(function(n){b.addEventListener(n,stop)});
  b.addEventListener('click',function(e){if(e.detail===0)key(k)});   // teclado e leitor de tela
});
all('[data-c]',function(b){b.setAttribute('aria-label',b.getAttribute('data-c'));b.onclick=function(){buzz(10);api('/api/control',{cmd:b.getAttribute('data-c')}).then(function(){setTimeout(poll,300)}).catch(function(e){if(e!==0)toast(S.err)})}});

// Movimento acumulado, enviado uma vez por quadro
var ax=0,ay=0,sx=0,sy=0,queued=false;
function wake(){if(!queued){queued=true;requestAnimationFrame(flush)}}
function push(dx,dy){ax+=dx;ay+=dy;wake()}
function flush(){
  queued=false;
  if(ax||ay){if(send('m '+ax.toFixed(5)+' '+ay.toFixed(5)))ax=ay=0}
  if(sx||sy){if(send('s '+sx.toFixed(5)+' '+sy.toFixed(5)))sx=sy=0}
}

// Sensor. Só interessa para onde o topo do celular aponta: girar o pulso não atrapalha.
var motion=false,point=load('mode','1')==='1',last=null,down=null,RAD=Math.PI/180;
var DEG_FULL=36,TAP=230,HOLD=70;   // graus para atravessar a tela ; toque curto ; espera antes de andar
// Filtro « 1 euro »: parado, segura o tremor da mão ; em movimento, quase não atrasa.
function Euro(){this.x=null;this.v=0}
Euro.prototype.next=function(x,dt){
  if(this.x===null){this.x=x;this.raw=x;return x}
  function a(hz){var r=2*Math.PI*hz*dt;return r/(r+1)}
  this.v+=a(3)*((x-this.raw)/dt-this.v);this.raw=x;
  this.x+=a(0.5+0.6*Math.abs(this.v))*(x-this.x);
  return this.x;
};
var fy=new Euro(),fp=new Euro(),turn=0;
function speed(){return Math.pow(1.22,el('sp').value-5)}
function onOrient(e){
  if(e.alpha===null||e.beta===null)return;
  if(!motion){motion=true;el('ask').hidden=true;draw()}
  var a=e.alpha*RAD,b=e.beta*RAD,t=performance.now();
  var yaw=Math.atan2(-Math.sin(a)*Math.cos(b),Math.cos(a)*Math.cos(b))/RAD,pitch=Math.asin(Math.sin(b))/RAD;
  if(!last||t-last.t>200){fy=new Euro();fp=new Euro();turn=0;last={yaw:yaw,t:t,x:fy.next(0,0),y:fp.next(pitch,0)};return}
  var d=yaw-last.yaw;if(d>180)d-=360;if(d<-180)d+=360;turn+=d;
  var dt=Math.max(t-last.t,4)/1000,x=fy.next(turn,dt),y=fp.next(pitch,dt),dx=x-last.x,dy=last.y-y;
  last={yaw:yaw,t:t,x:x,y:y};
  if(!down||!point||down.two||t-down.t<HOLD)return;
  var g=speed()/DEG_FULL;move(dx*g,dy*g);flush();   // já vem no ritmo da tela: esperar o quadro só atrasaria
}
function move(dx,dy){down.mx+=dx;down.my+=dy;push(dx,dy)}

// A área grande: um dedo aponta, toque curto clica, dois dedos rolam
var pad=el('pad'),fingers={};
function count(){return Object.keys(fingers).length}
pad.addEventListener('pointerdown',function(e){
  if(e.target.closest('#gear'))return;
  pad.setPointerCapture(e.pointerId);fingers[e.pointerId]={x:e.clientX,y:e.clientY};
  if(count()===1){down={t:performance.now(),far:0,mx:0,my:0,two:false};pad.className='held';down.h=setTimeout(function(){if(down&&!down.two)send('h')},TAP)}
  else if(down&&!down.two){down.two=true;send('u')}
});
pad.addEventListener('pointermove',function(e){
  var f=fingers[e.pointerId];if(!f||!down)return;
  var dx=e.clientX-f.x,dy=e.clientY-f.y;f.x=e.clientX;f.y=e.clientY;down.far+=Math.abs(dx)+Math.abs(dy);
  var k=speed()/pad.clientWidth;
  if(down.two){sx+=dx*k*0.6/count()*2;sy+=dy*k*0.6/count()*2;wake()}
  else if(!point&&down.far>6)move(dx*k*0.75,dy*k*0.75);
});
function up(e){
  if(!fingers[e.pointerId])return;
  delete fingers[e.pointerId];if(count()||!down)return;
  var d=down;down=null;pad.className='';clearTimeout(d.h);
  if(!d.two&&e.type==='pointerup'&&performance.now()-d.t<TAP&&d.far<14){
    push(-d.mx,-d.my);flush();   // o tremor do próprio toque não tira o clique do lugar
    if(send('t'))buzz(15);
  }else send('u');
}
pad.addEventListener('pointerup',up);pad.addEventListener('pointercancel',up);

function draw(){
  el('m1').setAttribute('aria-pressed',point);el('m2').setAttribute('aria-pressed',!point);
  el('t1').textContent=point?S.a1:S.b1;el('t2').textContent=point?S.a2:S.b2;
}
function mode(p){point=p;save('mode',p?'1':'0');draw()}
var asks=window.DeviceOrientationEvent&&typeof DeviceOrientationEvent.requestPermission==='function',heard=false;
function noMotion(){if(motion)return;el('ask').hidden=true;point=false;draw();el('t2').textContent=S.no}
function enter(){
  var gate=!safe&&!!SP&&point;
  if(gate&&load('cert','')==='1'){away();return}
  el('gate').hidden=!gate;el('pad').hidden=gate;el('ce').hidden=gate;el('m1').disabled=!safe&&!SP;
  if(gate)el('cfg').hidden=true;
  if(gate||heard||!point)return;
  heard=true;window.addEventListener('deviceorientation',onOrient);
  // iPhone e Chrome recente: a permissão exige um toque
  if(asks)setTimeout(function(){el('ask').hidden=motion||!point},400);else setTimeout(noMotion,1500);
}
function away(){save('cert','1');location.href='https://'+location.hostname+':'+SP+'/p?k='+encodeURIComponent(K)}
el('go').onclick=away;
el('tp').onclick=function(){mode(false);enter()};
el('ask').onclick=function(){DeviceOrientationEvent.requestPermission().then(function(r){if(r==='granted')setTimeout(noMotion,1500);else noMotion()}).catch(noMotion)};
el('m1').onclick=function(){mode(true);enter()};
el('m2').onclick=function(){el('ask').hidden=true;mode(false)};
var gear=document.createElement('button');gear.id='gear';gear.setAttribute('aria-label',S.cfg);
gear.innerHTML='<svg width="22" height="22" viewBox="0 0 24 24"><path d="M4 7h9M19 7h1M4 17h1M11 17h9"/><circle cx="16" cy="7" r="2.5"/><circle cx="8" cy="17" r="2.5"/></svg>';
gear.onclick=function(){el('cfg').hidden=!el('cfg').hidden};pad.appendChild(gear);
el('sp').value=load('speed','5');el('sp').oninput=function(){save('speed',el('sp').value)};
el('ce').onclick=function(){if(send('c'))buzz(12)};

// Buscar
var kind='movie',timer=0,seq=0;
function hint(m){el('hint').textContent=m;el('hint').hidden=!m}
function render(res){
  var list=el('list');all('.item',function(x){x.remove()});list.scrollTop=0;
  res.forEach(function(r){
    var b=document.createElement('button'),t=document.createElement('b');b.className='item';t.textContent=r.title;b.appendChild(t);
    if(r.year){var y=document.createElement('i');y.textContent=String(r.year);b.appendChild(y)}
    b.onclick=function(){api('/api/open',{kind:r.kind,id:r.id}).then(function(x){toast(x.ok?S.opened:S.err);if(x.ok)buzz(20)}).catch(function(e){if(e!==0)toast(S.err)})};
    list.appendChild(b);
  });
}
function run(){
  var q=el('q').value.trim(),n=++seq;
  if(q.length<2){render([]);hint(S.type);return}
  api('/api/search?t='+kind+'&q='+encodeURIComponent(q)).then(function(x){
    if(n!==seq)return;var res=(x.j&&x.j.results)||[];render(res);hint(res.length?'':S.none);
  }).catch(function(){});
}
el('q').placeholder=S.ph;el('q').setAttribute('aria-label',S.ph);
el('q').oninput=function(){clearTimeout(timer);timer=setTimeout(run,250)};
function pick(){all('#kinds button',function(b){b.setAttribute('aria-pressed',b.getAttribute('data-t')===kind)})}
all('#kinds button',function(b){b.textContent=S[b.getAttribute('data-t')];b.onclick=function(){kind=b.getAttribute('data-t');pick();run()}});
pick();hint(S.type);

// O que está tocando
function poll(){
  clearTimeout(poll.h);
  (document.visibilityState==='visible'?api('/api/now'):Promise.reject(0)).then(function(x){
    var j=x.j||{},on=!!(j.player&&j.title),live=j.kind==='live';
    el('play').hidden=!on;
    if(on){el('now').textContent=j.title;el('ppi').setAttribute('d',j.playing===false?'M8 5v14l11-7z':'M8 6v12M16 6v12');all('.lv',function(b){b.hidden=!live});all('[data-c$="10"]',function(b){b.hidden=live})}
  }).catch(function(){}).then(function(){clearTimeout(poll.h);poll.h=setTimeout(poll,3000)});
}

['m1','m2','ask','g1','g2','go','tp','bk'].forEach(function(i){el(i).textContent=S[i]});
el('sl').textContent=S.sp;el('cl').textContent=S.ce;
document.addEventListener('contextmenu',function(e){e.preventDefault()});
// Tela do celular acesa enquanto o controle está aberto
function awake(){if(navigator.wakeLock&&document.visibilityState==='visible')navigator.wakeLock.request('screen').catch(function(){})}
document.addEventListener('visibilitychange',function(){awake();poll()});awake();
status(false);draw();connect();poll();
// Em HTTP, voltar a Apontar sozinho levaria a pessoa para fora da página: ali a primeira aba é sempre a do endereço.
show('__TAB__');
})();
</script>
</body>
</html>
"""
}
