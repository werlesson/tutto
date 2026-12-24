#!/usr/bin/env bash
# Quanto espaço livre o Android exige para atualizar o Tutto+, e o motivo quando recusa.
# Uso: espaco.sh <apk antigo> <apk novo> <nome>
P=app.tutto.tv; N="$3"
versao() { adb shell dumpsys package $P | grep -m1 versionName | tr -d '\r' | sed 's/.*=//'; }
livre() { adb shell df -k /data | tail -1 | awk '{print int($4/1024)}'; }
echo "== Android $(adb shell getprop ro.build.version.release | tr -d '\r')"; adb shell df -h /data | tail -1
adb push "$2" /data/local/tmp/novo.apk > /dev/null; ls -l "$1" "$2"
for alvo in 0 1000 800 700 650 600 550 500 400 300; do
  adb uninstall $P > /dev/null 2>&1; adb shell "rm -f /data/local/tmp/cheio*"; sleep 2
  adb install "$1" > /dev/null 2>&1 || echo "== não instalou o antigo"
  if [ $alvo -gt 0 ]; then F=$(( $(livre) - alvo )); n=0
    while [ $F -gt 0 ]; do q=$((F>1000?1000:F)); adb shell "dd if=/dev/zero of=/data/local/tmp/cheio$n bs=1048576 count=$q" > /dev/null 2>&1; F=$((F-q)); n=$((n+1)); done; fi
  L=$(livre); A=$(versao); R=$(adb shell pm install -r /data/local/tmp/novo.apk 2>&1 | tr -d '\r' | tail -1); echo "RESULTADO|$N|livre ${L} MB|$A -> $(versao)|$R"
done
