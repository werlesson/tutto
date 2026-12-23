#!/usr/bin/env bash
# Instala o APK em um Android simulado, abre pelo atalho da TV e mostra no log o que aconteceu (foto e erro).
# Uso: abrir.sh <apk> <nome> [outro apk que já estava instalado]
P=app.tutto.tv; F="$1"; N="$2"; TV=android.intent.category.LEANBACK_LAUNCHER
echo "== Android $(adb shell getprop ro.build.version.release | tr -d '\r') · ABIs $(adb shell getprop ro.product.cpu.abilist | tr -d '\r')"
[ -n "$3" ] && { echo "== antes: $3"; adb install -r "$3"; }
adb install -r "$F" || { echo "RESULTADO|$N|não instalou"; exit 1; }
echo "== atalhos registrados"
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c $TV $P
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER $P
# O simulador vem com as animações desligadas, e aí a abertura não aparece.
for k in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $k 1; done
adb logcat -c
C=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c $TV $P | tail -1 | tr -d '\r')
case "$C" in */*) ;; *) C="$P/com.ultratv.tv.nativeapp.MainActivity";; esac
adb shell "screenrecord --time-limit 7 --bit-rate 6000000 /sdcard/abertura.mp4" & 
sleep 1
adb shell am start -W -a android.intent.action.MAIN -c $TV -n "$C"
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
sleep 25; foto abriu
adb pull /sdcard/abertura.mp4 "$N.mp4" >/dev/null 2>&1 && base64 -w 3000 "$N.mp4" | awk -v n="$N.mp4" '{print "FOTO|" n "|" NR-1 "|" $0}'
echo "== processo: $(adb shell pidof $P || adb shell ps | grep $P)"
echo "== erros"
adb logcat -d -b crash | tail -80
adb logcat -d | grep -E "FATAL|AndroidRuntime|UnsatisfiedLink|$P.*(died|crash|ANR)|ActivityManager.*$P" | tail -40
VIVO=$(adb shell pidof $P | tr -d '\r'); [ -z "$VIVO" ] && VIVO=$(adb shell ps | grep $P | tr -d '\r')
[ -n "$VIVO" ] && echo "RESULTADO|$N|aberto" || { echo "RESULTADO|$N|fechou"; exit 1; }
