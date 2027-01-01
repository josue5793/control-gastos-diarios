#!/bin/bash
# Compila Control Gastos Diarios sin Gradle y firma con la llave en privado/
# (fuera del repo, nunca se sube). Uso: ./compilar.sh
# La versión sale SOLO de version.properties: sincroniza manifiesto,
# constantes (Version.java generado) y nombre del APK.
set -euo pipefail
TOOLS=$HOME/workspace/android-tools
export PATH=$TOOLS/jdk17/bin:$PATH
BT=$TOOLS/sdk/build-tools/34.0.0
AJAR=$TOOLS/sdk/platforms/android-34/android.jar
cd "$(dirname "$0")"

VERSION=$(sed -n 's/^VERSION=//p' version.properties | tr -d ' \r')
VERSION_CODE=$(sed -n 's/^VERSION_CODE=//p' version.properties | tr -d ' \r')
[ -n "$VERSION" ] && [ -n "$VERSION_CODE" ] || { echo "version.properties incompleto"; exit 1; }
APK="gastos-diarios-$VERSION.apk"
echo "== Control Gastos Diarios v$VERSION (versionCode $VERSION_CODE) =="

rm -rf build && mkdir -p build/res build/classes build/dex build/gen/com/josue/gastos build/test-classes

# 1) Tests de lógica pura (montos, formato, PIN/backoff, versiones)
javac -encoding UTF-8 -d build/test-classes \
  app/src/com/josue/gastos/Calculos.java \
  app/src/com/josue/gastos/Seguridad.java \
  app/src/com/josue/gastos/VersionUtil.java \
  tests/TestCalculos.java
java -ea -cp build/test-classes TestCalculos

# 2) Generar constantes y manifiesto desde version.properties
cat > build/gen/com/josue/gastos/Version.java <<EOF
package com.josue.gastos;
// GENERADO por compilar.sh desde version.properties. No editar a mano.
public final class Version {
  public static final String VERSION="$VERSION";
  public static final int VERSION_CODE=$VERSION_CODE;
}
EOF
sed -e "s/@VERSION_CODE@/$VERSION_CODE/g" -e "s/@VERSION@/$VERSION/g" \
  app/AndroidManifest.xml > build/AndroidManifest.xml
grep -q '@VERSION' build/AndroidManifest.xml && { echo "Quedaron marcadores sin sustituir"; exit 1; } || true

# 3) Icono (solo si falta)
if [ ! -f app/res/mipmap-xxxhdpi/ic_launcher.png ]; then
mkdir -p app/res/mipmap-xxxhdpi
python3 -c "from PIL import Image,ImageDraw; im=Image.new('RGBA',(192,192),(0,0,0,0)); d=ImageDraw.Draw(im); d.rounded_rectangle([4,4,188,188],radius=44,fill=(234,242,255,255)); d.ellipse([36,36,156,156],fill=(46,107,196,255)); d.ellipse([52,52,140,140],fill=(255,209,102,255)); d.text((96,96),'$',fill=(22,50,79,255),anchor='mm'); im.save('app/res/mipmap-xxxhdpi/ic_launcher.png')"
fi

# 4) Compilar y empaquetar (sin Gradle/Kotlin/AndroidX)
$BT/aapt2 compile --dir app/res -o build/res/app.zip
$BT/aapt2 link -o build/base.apk -I "$AJAR" --manifest build/AndroidManifest.xml --java build/gen build/res/app.zip
javac -encoding UTF-8 -source 17 -target 17 -cp "$AJAR" -d build/classes $(find app/src build/gen -name '*.java')
$BT/d8 --lib "$AJAR" --min-api 26 --output build/dex $(find build/classes -name '*.class')
mv build/dex/classes.dex build/classes.dex
(cd build && zip -q base.apk classes.dex)
$BT/zipalign -f 4 build/base.apk build/aligned.apk

# 5) Firmar con la MISMA llave de siempre (privado/, fuera del repo)
$BT/apksigner sign --ks privado/gastos.keystore --ks-pass "pass:$(cat privado/clave.txt)" \
  --key-pass "pass:$(cat privado/clave.txt)" --out "$APK" build/aligned.apk

# 6) Verificación local: firma, certificado y SHA-256 del APK
$BT/apksigner verify --verbose --print-certs "$APK" | grep -E 'Verified|Signer #1 certificate SHA-256'
echo FIRMA_OK
ls -lh "$APK"; sha256sum "$APK"
echo "Listo: $APK (instala encima de la versión anterior, conserva datos)"
