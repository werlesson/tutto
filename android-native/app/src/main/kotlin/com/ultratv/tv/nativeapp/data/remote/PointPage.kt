package com.ultratv.tv.nativeapp.data.remote

/**
 * Página `/p`, « Apontar »: segura a área grande e mexe o celular para mover o cursor da TV; um toque curto clica.
 * Sem sensor (ou sem permissão), a mesma área vira um touchpad. Um documento só, sem nada de fora.
 */
object PointPage {
    fun html(lang: String): String {
        val l = if (lang in setOf("pt", "fr", "en", "es", "ar")) lang else "en"
        return TEMPLATE.replace("__LANG__", l).replace("__DIR__", if (l == "ar") "rtl" else "ltr")
    }

    private val TEMPLATE = """<!doctype html>
<html lang="__LANG__" dir="__DIR__">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover,user-scalable=no">
<meta name="color-scheme" content="dark">
<meta name="referrer" content="no-referrer">
<title>Tutto+</title>
<style>
:root{--bg:#0b0b0f;--surf:#16161d;--surf2:#20202a;--line:#2b2b38;--text:#f2f2f6;--mut:#9a9aae;--acc:#067A51;--ink:#35c98f}
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent;-webkit-user-select:none;user-select:none;-webkit-touch-callout:none}
[hidden]{display:none!important}
html,body{margin:0;height:100%;overflow:hidden;overscroll-behavior:none;background:var(--bg);color:var(--text);font:16px/1.35 system-ui,-apple-system,Segoe UI,Roboto,sans-serif}
body{display:flex;flex-direction:column;gap:12px;height:100dvh;padding:calc(12px + env(safe-area-inset-top)) 14px calc(12px + env(safe-area-inset-bottom))}
header{display:flex;align-items:center;gap:10px}
header b{flex:1;font-size:17px}
#st{display:flex;align-items:center;gap:8px;color:var(--mut);font-size:14px}
#st:before{content:"";width:9px;height:9px;border-radius:50%;background:#c9574f}
#st.on:before{background:var(--ink)}
.seg{display:flex;gap:4px;padding:4px;border-radius:14px;background:var(--surf);border:1px solid var(--line)}
.seg button{flex:1;padding:11px 6px;border:0;border-radius:10px;background:none;color:var(--mut);font:inherit;font-weight:700}
.seg button[aria-pressed=true]{background:var(--acc);color:#fff}
#pad{flex:1;min-height:150px;touch-action:none;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:8px;padding:20px;text-align:center;border-radius:24px;border:2px solid var(--line);background:var(--surf)}
#pad.held{border-color:var(--ink);background:#0d2119}
#pad b{font-size:20px}
#pad span{color:var(--mut);max-width:28ch}
#ask{padding:14px;border:0;border-radius:14px;background:var(--acc);color:#fff;font:inherit;font-weight:700}
.speed{display:flex;align-items:center;gap:12px;color:var(--mut);font-size:14px}
.speed input{flex:1;accent-color:var(--ink);height:32px}
.keys{display:grid;grid-template-columns:repeat(4,1fr);gap:8px}
.keys button{min-height:54px;border-radius:14px;border:1px solid var(--line);background:var(--surf2);color:var(--text);font:inherit;font-weight:700;padding:0}
.keys .w{grid-column:span 2}
.keys button:active{background:var(--acc);border-color:var(--acc)}
</style>
</head>
<body>
<header><b>Tutto+</b><span id="st" role="status"></span></header>
<div class="seg"><button id="m1"></button><button id="m2"></button></div>
<button id="ask" hidden></button>
<div id="pad"><b id="t1"></b><span id="t2"></span></div>
<label class="speed"><span id="sl"></span><input id="sp" type="range" min="1" max="9" step="1"></label>
<div class="keys">
<button data-k="left" aria-label="left">&#9664;</button><button data-k="up" aria-label="up">&#9650;</button><button data-k="down" aria-label="down">&#9660;</button><button data-k="right" aria-label="right">&#9654;</button>
<button class="w" data-k="back" id="bk"></button><button class="w" id="ce"></button>
</div>
<script>
(function(){
var T={
pt:{m1:'Apontar',m2:'Touchpad',a1:'Segure e mexa o celular',a2:'Um toque curto clica.',b1:'Arraste o dedo',b2:'Um toque curto clica.',sp:'Velocidade',bk:'Voltar',ce:'Centralizar',on:'Conectado',off:'Reconectando…',ask:'Permitir movimento',no:'Este navegador não liberou o movimento. Use o touchpad.'},
en:{m1:'Point',m2:'Touchpad',a1:'Hold and move your phone',a2:'A short tap clicks.',b1:'Drag your finger',b2:'A short tap clicks.',sp:'Speed',bk:'Back',ce:'Center',on:'Connected',off:'Reconnecting…',ask:'Allow motion',no:'This browser did not allow motion. Use the touchpad.'},
fr:{m1:'Pointer',m2:'Pavé tactile',a1:'Maintenez et bougez le téléphone',a2:'Un appui court clique.',b1:'Glissez le doigt',b2:'Un appui court clique.',sp:'Vitesse',bk:'Retour',ce:'Centrer',on:'Connecté',off:'Reconnexion…',ask:'Autoriser le mouvement',no:'Ce navigateur n’a pas autorisé le mouvement. Utilisez le pavé tactile.'},
es:{m1:'Apuntar',m2:'Panel táctil',a1:'Mantén pulsado y mueve el móvil',a2:'Un toque corto hace clic.',b1:'Arrastra el dedo',b2:'Un toque corto hace clic.',sp:'Velocidad',bk:'Atrás',ce:'Centrar',on:'Conectado',off:'Reconectando…',ask:'Permitir movimiento',no:'Este navegador no permitió el movimiento. Usa el panel táctil.'},
ar:{m1:'تأشير',m2:'لوحة لمس',a1:'اضغط مطولًا وحرّك الهاتف',a2:'لمسة قصيرة تنقر.',b1:'اسحب إصبعك',b2:'لمسة قصيرة تنقر.',sp:'السرعة',bk:'رجوع',ce:'توسيط',on:'متصل',off:'إعادة الاتصال…',ask:'السماح بالحركة',no:'لم يسمح المتصفح بالحركة. استخدم لوحة اللمس.'}
};
var S=T['__LANG__'],K=new URLSearchParams(location.search).get('k')||'';
function el(i){return document.getElementById(i)}
function load(k,d){try{return localStorage.getItem(k)||d}catch(e){return d}}
function save(k,v){try{localStorage.setItem(k,v)}catch(e){}}
function buzz(n){if(navigator.vibrate)navigator.vibrate(n)}

// Conexão com a TV
var ws=null;
function status(on){el('st').className=on?'on':'';el('st').textContent=on?S.on:S.off}
function connect(){
  ws=new WebSocket((location.protocol==='https:'?'wss://':'ws://')+location.host+'/ws?k='+encodeURIComponent(K));
  ws.onopen=function(){status(true)};
  ws.onclose=function(){status(false);setTimeout(connect,1000)};
}
function send(m){if(ws&&ws.readyState===1&&ws.bufferedAmount<2048){ws.send(m);return true}return false}
setInterval(function(){send('p')},2000);

// Movimento acumulado, enviado uma vez por quadro
var ax=0,ay=0,queued=false;
function push(dx,dy){ax+=dx;ay+=dy;if(!queued){queued=true;requestAnimationFrame(flush)}}
function flush(){queued=false;if(ax||ay){send('m '+ax.toFixed(5)+' '+ay.toFixed(5));ax=ay=0}}

// Modo e velocidade
var motion=false,point=true;
function draw(){
  el('m1').setAttribute('aria-pressed',point);el('m2').setAttribute('aria-pressed',!point);
  el('t1').textContent=point?S.a1:S.b1;el('t2').textContent=point?S.a2:S.b2;
}
function speed(){return Math.pow(1.22,el('sp').value-5)}
el('sp').value=load('speed','5');el('sp').oninput=function(){save('speed',el('sp').value)};

// Sensor: só interessa para onde o topo do celular aponta; girar o pulso não atrapalha
var last=null,down=null,RAD=Math.PI/180;
var DEG_FULL=36;   // graus para atravessar a tela na velocidade do meio
var TAP=220,HOLD=150;
function onOrient(e){
  if(e.alpha===null||e.beta===null)return;
  if(!motion){motion=true;el('ask').hidden=true}
  var a=e.alpha*RAD,b=e.beta*RAD;
  var now={yaw:Math.atan2(-Math.sin(a)*Math.cos(b),Math.cos(a)*Math.cos(b))/RAD,pitch:Math.asin(Math.sin(b))/RAD,t:performance.now()};
  var old=last;last=now;
  if(!old||now.t-old.t>200||!down||!point||now.t-down.t<HOLD)return;   // leitura velha: sem salto
  var dx=now.yaw-old.yaw,dy=old.pitch-now.pitch;
  if(dx>180)dx-=360;if(dx<-180)dx+=360;
  var v=Math.sqrt(dx*dx+dy*dy);if(!v||v>25)return;
  var g=v/(v+0.03)*speed()/DEG_FULL;   // tremor pequeno quase não anda
  push(dx*g,dy*g);
}
var asks=window.DeviceOrientationEvent&&typeof DeviceOrientationEvent.requestPermission==='function';
function noMotion(){if(!motion){el('ask').hidden=true;point=false;draw();el('t2').textContent=S.no}}
function wait(){setTimeout(noMotion,1500)}
window.addEventListener('deviceorientation',onOrient);
if(asks){   // iPhone e Chrome recente: a permissão exige um toque
  el('ask').textContent=S.ask;setTimeout(function(){el('ask').hidden=motion},400);
  el('ask').onclick=function(){DeviceOrientationEvent.requestPermission().then(function(r){if(r==='granted')wait();else noMotion()}).catch(noMotion)};
}else wait();
el('m1').onclick=function(){point=true;draw();if(!motion){if(asks)el('ask').hidden=false;else el('t2').textContent=S.no}};
el('m2').onclick=function(){point=false;draw()};

// A área grande
var pad=el('pad');
pad.addEventListener('pointerdown',function(e){
  if(down)return;
  pad.setPointerCapture(e.pointerId);
  down={id:e.pointerId,t:performance.now(),x:e.clientX,y:e.clientY,far:0};
  pad.className='held';
});
pad.addEventListener('pointermove',function(e){
  if(!down||e.pointerId!==down.id)return;
  var dx=e.clientX-down.x,dy=e.clientY-down.y;down.x=e.clientX;down.y=e.clientY;down.far+=Math.abs(dx)+Math.abs(dy);
  if(!point&&down.far>6)push(dx/pad.clientWidth*0.7*speed(),dy/pad.clientWidth*0.7*speed());
});
function up(e){
  if(!down||e.pointerId!==down.id)return;
  var tap=e.type==='pointerup'&&performance.now()-down.t<TAP&&down.far<14;
  down=null;pad.className='';
  if(tap&&send('t'))buzz(15);
}
pad.addEventListener('pointerup',up);pad.addEventListener('pointercancel',up);
document.addEventListener('contextmenu',function(e){e.preventDefault()});

var b=document.querySelectorAll('[data-k]');
for(var i=0;i<b.length;i++)(function(x){x.onclick=function(){if(send('k '+x.getAttribute('data-k')))buzz(12)}})(b[i]);
el('ce').onclick=function(){if(send('c'))buzz(12)};
el('m1').textContent=S.m1;el('m2').textContent=S.m2;el('sl').textContent=S.sp;el('bk').textContent=S.bk;el('ce').textContent=S.ce;

// Tela do celular acesa enquanto a página está aberta
function awake(){if(navigator.wakeLock&&document.visibilityState==='visible')navigator.wakeLock.request('screen').catch(function(){})}
document.addEventListener('visibilitychange',awake);awake();
status(false);draw();connect();
})();
</script>
</body>
</html>
"""
}
