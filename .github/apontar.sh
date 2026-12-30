#!/usr/bin/env bash
# Apontar pelo celular, em um Android TV simulado: conecta por HTTPS como a página do celular, move o cursor e clica.
# Uso: apontar.sh <apk de teste>
P=app.tutto.tv.debug; A="$P/com.ultratv.tv.nativeapp.MainActivity"; D=.github/demo
python3 $D/servidor.py 8099 > servidor.txt 2>&1 &
adb install -r "$1" || { echo "RESULTADO|apontar|não instalou"; exit 1; }
adb shell svc wifi disable; sleep 3   # o simulador só repassa portas para a rede com fio dele (10.0.2.15)
adb logcat -c
adb shell am start -W -n "$A" --es debug_lang pt-BR --es debug_xtream "'http://10.0.2.2:8099|demo|demo'" --ez debug_controle true
sleep 45
adb shell input keyevent 4; sleep 2
adb shell am start -n "$A" --es debug_route home > /dev/null 2>&1; sleep 5
adb shell "ip -4 addr | grep inet"; adb logcat -d | grep -aE "TuttoControle|https: " | sed 's/k=.*/k=…/' | tail -5
for p in 8766 8776; do adb shell "echo | nc -w 2 10.0.2.15 $p > /dev/null && echo 'porta $p aberta no 10.0.2.15' || echo 'porta $p fechada no 10.0.2.15'"; adb emu redir add tcp:$p:$p; done
K=$(adb logcat -d -s TuttoControle | grep -oE 'k=[0-9a-f]{32}' | tail -1 | cut -c3-)
[ -n "$K" ] || { echo "RESULTADO|apontar|controle não ligou"; adb logcat -d -b crash | tail -40; exit 1; }
python3 .github/apontar.py "$K"; R=$?
echo "== telas"; adb logcat -d -s TuttoTela | tail -20 | cut -c1-160
echo "== erros"; adb logcat -d -b crash | tail -40
[ -n "$(adb shell pidof $P | tr -d '\r')" ] || { echo "RESULTADO|apontar|o app fechou"; exit 1; }
exit $R
