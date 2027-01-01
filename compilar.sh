#!/bin/bash
# Compila Gastos Diarios sin Gradle y firma con la llave en privado/
# (fuera del repo). Uso: ./compilar.sh
set -e
TOOLS=$HOME/workspace/android-tools
export PATH=$TOOLS/jdk17/bin:$PATH
BT=$TOOLS/sdk/build-tools/34.0.0
AJAR=$TOOLS/sdk/platforms/android-34/android.jar
cd "$(dirname "$0")"
rm -rf build && mkdir -p build/res build/classes build/dex build/gen
$BT/aapt2 compile --dir app/res -o build/res/app.zip
$BT/aapt2 link -o build/base.apk -I "$AJAR" --manifest app/AndroidManifest.xml --java build/gen build/res/app.zip
javac -encoding UTF-8 -source 17 -target 17 -cp "$AJAR" -d build/classes $(find app/src build/gen -name '*.java')
$BT/d8 --lib "$AJAR" --min-api 26 --output build/dex $(find build/classes -name '*.class')
mv build/dex/classes.dex build/classes.dex
(cd build && zip -q base.apk classes.dex)
$BT/zipalign -f 4 build/base.apk build/aligned.apk
$BT/apksigner sign --ks privado/gastos.keystore --ks-pass "pass:$(cat privado/clave.txt)" \
  --key-pass "pass:$(cat privado/clave.txt)" --out gastos-diarios-1.0.apk build/aligned.apk
$BT/apksigner verify gastos-diarios-1.0.apk && echo FIRMA_OK
ls -lh gastos-diarios-1.0.apk; sha256sum gastos-diarios-1.0.apk
