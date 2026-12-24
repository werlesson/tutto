#!/usr/bin/env bash
# Prova a atualização de ponta a ponta: um Tutto+ antigo instalado avisa da versão publicada, baixa, confere e instala.
# Uso: atualizar.sh <apk antigo> <nome> [MB livres a deixar no aparelho]
P=app.tutto.tv; N="$2"; LIVRE="$3"
versao() { adb shell dumpsys package $P | grep -m1 versionName | tr -d '\r' | sed 's/.*=//'; }
foto() {
  adb exec-out screencap -p > "$N-$1.png"
  python3 - "$N-$1.png" "$N-$1" <<'P'
import base64,io,sys
from PIL import Image
im=Image.open(sys.argv[1]).convert('RGB'); im.thumbnail((1280,1280)); b=io.BytesIO(); im.save(b,'JPEG',quality=70)
t=base64.b64encode(b.getvalue()).decode()
for i in range(0,len(t),3000): print(f'FOTO|{sys.argv[2]}.png|{i//3000}|{t[i:i+3000]}')
P
}
# Toca no primeiro texto da tela que combinar com a expressão.
tocar() {
  # Com a tela em movimento a leitura falha: apaga a anterior e tenta de novo, senão procuraria na tela de antes.
  rm -f t.xml; adb shell rm -f /sdcard/t.xml
  for k in 1 2 3 4; do adb shell uiautomator dump /sdcard/t.xml >/dev/null 2>&1; adb pull /sdcard/t.xml t.xml >/dev/null 2>&1 && break; sleep 2; done
  [ -f t.xml ] || { echo "== não consegui ler a tela"; return 1; }
  local xy; xy=$(python3 - "$1" <<'P'
import re,sys
s=open('t.xml',encoding='utf-8').read()
for m in re.finditer(r'<node[^>]*>',s):
    t=re.search(r'\btext="([^"]*)"',m[0]); b=re.search(r'bounds="\[(\d+),(\d+)]\[(\d+),(\d+)]"',m[0])
    if t and b and re.fullmatch(sys.argv[1],t[1],re.I): x=list(map(int,b.groups())); print((x[0]+x[2])//2,(x[1]+x[3])//2); break
P
)
  [ -n "$xy" ] && { echo "== toque em $1: $xy"; adb shell input tap $xy; } || { echo "== não achei $1"; grep -oE 'text="[^"]+"' t.xml | head -20; return 1; }
}
echo "== Android $(adb shell getprop ro.build.version.release | tr -d '\r')"
adb install -r "$1" || exit 1
ANTES=$(versao); echo "== instalado: $ANTES"
adb shell df -h /data | tail -1
if [ -n "$LIVRE" ]; then
  T=$(adb shell df -k /data | tail -1 | awk '{print int($4/1024)}'); F=$((T-LIVRE)); n=0
  while [ $F -gt 0 ]; do q=$((F>1000?1000:F)); adb shell "fallocate -l ${q}M /data/local/tmp/cheio$n"; F=$((F-q)); n=$((n+1)); done
  echo "== enchi o aparelho"; adb shell df -h /data | tail -1
fi
adb shell appops set $P REQUEST_INSTALL_PACKAGES allow
adb logcat -c
adb shell am start -W -n $P/com.ultratv.tv.nativeapp.MainActivity
# O aviso só aparece dentro do app, nunca por cima das boas-vindas.
for i in 1 2 3 4 5; do sleep 8; tocar "Skip for now|Agora não|Pular por enquanto|Configurar depois|Fazer depois" && break; done
sleep 45; foto aviso
# O GitHub só responde 60 consultas por hora a cada endereço sem conta, e as máquinas de teste dividem o endereço com outras.
cota() { curl -s https://api.github.com/rate_limit | python3 -c 'import json,sys; c=json.load(sys.stdin)["resources"]["core"]; print(c["remaining"], "de", c["limit"])' 2>/dev/null; }
echo "== consultas restantes neste endereço: $(cota)"
if ! tocar "Install now|Instalar agora"; then
  adb logcat -d | grep -iE "github|update" | grep -v "WM-\|Nodeinfo" | tail -8 | cut -c1-200
  case "$(cota)" in "0 de"*) echo "RESULTADO|$N|sem aviso porque o GitHub limitou este endereço de teste";; *) echo "RESULTADO|$N|sem aviso";; esac
  exit 1
fi
textos() { adb shell uiautomator dump /sdcard/t.xml >/dev/null 2>&1; adb pull /sdcard/t.xml t.xml >/dev/null 2>&1; grep -oE 'text="[^"]+"' t.xml | sort -u | tr '\n' ' ' | cut -c1-600; echo; }
# RECUSA=1: sem espaço, o app precisa dizer quanto falta e, se a pessoa insistir, mostrar o motivo dado pelo sistema.
if [ -n "$RECUSA" ]; then
  sleep 8; foto falta; F=$(textos); echo "falta: $F"
  tocar "Install now|Instalar agora"
  for i in $(seq 1 12); do sleep 5; tocar "Update|Install|Atualizar|Instalar" > /dev/null && { echo "== confirmado"; break; }; done
  sleep 25; foto motivo; M=$(textos); echo "motivo: $M"; adb logcat -d | grep -iE "session (refused|install)|not enough space|allocat" | tail -6 | cut -c1-220
  echo "$F" | grep -qiE "Falta espaço|Not enough free space" && echo "$M" | grep -qiE "Motivo dado pelo sistema|Reason given by the system" \
    && echo "RESULTADO|$N|disse quanto falta e o motivo" || { echo "RESULTADO|$N|não explicou a recusa"; exit 1; }
  exit 0
fi
for i in $(seq 1 12); do sleep 5; tocar "Update|Install|Atualizar|Instalar" > /dev/null && { echo "== confirmado"; break; }; done
for i in 1 2 3 4 5 6; do sleep 4; textos; done
foto instalado
DEPOIS=$(versao); echo "== agora: $DEPOIS"; adb shell df -h /data | tail -1; adb shell "run-as $P ls -l files/updates 2>/dev/null"
adb logcat -d | grep -iE "PackageInstaller|INSTALL_FAILED|UltraTV|PackageManager: (Fail|Not enough)|AndroidRuntime.*FATAL|not enough space|allocat" | grep -vi "webview\|gms" | grep -v 'Nodeinfo\|eglCodec\|AccessibilityNode' | tail -14 | cut -c1-220
[ -n "$DEPOIS" ] && [ "$DEPOIS" != "$ANTES" ] && echo "RESULTADO|$N|atualizou de $ANTES para $DEPOIS" || { echo "RESULTADO|$N|não atualizou"; exit 1; }
