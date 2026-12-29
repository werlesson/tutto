#!/usr/bin/env bash
# Usa o Tutto+ com o controle, em um Android TV simulado e com a lista inventada de .github/demo, e grava a tela.
# Uso: demo.sh <apk de teste>
P=app.tutto.tv.debug; A="$P/com.ultratv.tv.nativeapp.MainActivity"; D=.github/demo
python3 $D/servidor.py 8099 > servidor.txt 2>&1 &
for k in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $k 1; done
echo "== Android $(adb shell getprop ro.build.version.release | tr -d '\r') $(adb shell getprop ro.build.characteristics | tr -d '\r')"
adb install -r "$1" || { echo "RESULTADO|demo|não instalou"; exit 1; }
manda() { # manda <arquivo> <nome>
  base64 -w 3000 "$1" | awk -v n="$2" '{print "FOTO|" n "|" NR-1 "|" $0}'; }
foto() { adb exec-out screencap -p > f.png; python3 -c "
from PIL import Image
im=Image.open('f.png').convert('RGB'); im.thumbnail((1280,1280)); im.save('f.jpg',quality=72)"; manda f.jpg "demo-$1.png"; }
grava() { adb shell "screenrecord --size 1280x720 --bit-rate 8000000 --time-limit $2 /sdcard/$1.mp4" & G=$!; sleep 1.5; }
fim() { wait $G; adb pull "/sdcard/$1.mp4" "$1.mp4" > /dev/null 2>&1; ffmpeg -y -loglevel error -i "$1.mp4" -vf "scale=960:-2,fps=30" -c:v libx264 -preset slow -crf 27 -pix_fmt yuv420p -an -movflags +faststart "$1-p.mp4" && manda "$1-p.mp4" "demo-$1.mp4"; }
# teclas com a pausa depois de cada uma: tecla:segundos
tec() { local s=""; for k in "$@"; do s="$s input keyevent ${k%%:*}; sleep ${k##*:};"; done; adb shell "$s"; }
U=19 B=20 L=21 R=22 OK=23 V=4 CH=166
adb logcat -c
adb shell am start -W -n "$A" --es debug_lang pt-BR --es debug_xtream "'http://10.0.2.2:8099|demo|demo'"
sleep 45; foto inicio
# O Android TV pergunta se o canal vai para a tela dele : fora do caminho.
tec $V:2; adb shell pidof $P > /dev/null || echo "== saiu do app"
vai() { adb shell am start -n "$A" --es debug_route "$1" > /dev/null 2>&1; }
vai home; sleep 4
grava inicio 24
tec $B:1.4 $R:0.9 $R:1.6 $OK:3.0; foto filme
tec $V:3.0 $R:1.5
fim inicio; foto volta-inicio
vai series; sleep 9; foto series
grava series 34
tec $B:1.6 $R:0.9 $R:0.9 $R:1.6 $L:1.4 $B:2.2; foto fundo
tec $OK:3.2; foto ficha
tec $B:1.6 $R:0.8 $R:1.2; foto episodios
tec $U:1.0 $U:1.4 $V:2.6
fim series; foto volta-series
vai live; sleep 9; foto aovivo
tec $OK:6; foto canal
grava canal 22
tec $CH:6 $CH:6
fim canal; foto canal2
# Início do aparelho no meio do canal: a conexão tem de fechar, e abrir de novo na volta.
telas() { grep -a '^telas' servidor.txt | tail -1 | cut -d' ' -f2; }
echo "TELAS|assistindo|$(telas)"
tec 3:9; echo "TELAS|fora do app|$(telas)"; FORA=$(telas)
adb shell am start -n "$A" > /dev/null 2>&1; sleep 9; foto canal-de-volta; echo "TELAS|de volta|$(telas)"
tec $V:4; foto volta-aovivo
# Descanso de tela: sozinho depois de 4 minutos parado; Voltar só fecha; « Ver agora » e OK abrem o título.
vai home; sleep 5; tec $B:1; echo "TELAS|no Início|$(telas)"
sleep 225; foto descanso-antes; sleep 32; foto descanso; sleep 21; foto descanso-2
tec $V:2; foto descanso-fechou
vai settings-saver; sleep 5; foto descanso-config
tec $B:0.8 $B:0.8 $OK:2; foto cidade-menu
tec $OK:2; foto cidade-permitir
tec $OK:7; foto cidade-achada
tec $V:2.5; foto cidade-foco
tec $OK:2 $B:0.8 $OK:3; adb shell input text Aracati; sleep 1; foto cidade-digitar
tec 66:2 $OK:6; foto cidade-lista
tec $OK:3; foto cidade-escolhida
tec $B:0.8 $OK:9; foto descanso-agora
tec $OK:5; foto descanso-abriu
[ "$FORA" = 0 ] && echo "RESULTADO|conexao|fechou" || echo "RESULTADO|conexao|ficou aberta"
echo "== telas"; adb logcat -d | grep -aE "→ |UltraPlay" | tail -40 | cut -c1-160
echo "== erros"
adb logcat -d -b crash | tail -60
adb logcat -d | grep -E "FATAL|E AndroidRuntime|ANR in" | tail -20
tail -5 servidor.txt
[ -n "$(adb shell pidof $P | tr -d '\r')" ] && echo "RESULTADO|demo|aberto" || { echo "RESULTADO|demo|fechou"; exit 1; }
