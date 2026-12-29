#!/bin/bash
# Compila y firma el APK. Necesita: javac, aapt, dalvik-exchange, zipalign, apksigner y android.jar
set -e; cd "$(dirname "$0")"; J=${JUEGO:-juego}; JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}; rm -rf sal; mkdir -p sal/gen sal/cls sal/sop sal/assets/juego
for f in index.html $(cd $J; ls *.js *.json | grep -v "servidor.js\|cuentas.js\|config\|package") CREDITOS.md CREDITOS-SONIDO.md LICENCIA-ROCKETBOX.md; do cp $J/$f sal/assets/juego/; done; cp -r $J/tex $J/son $J/fue sal/assets/juego/
V=$(grep -o 'versionName="[^"]*"' AndroidManifest.xml | cut -d'"' -f2); N=$(grep -o "NATIVO = [0-9]*" src/net/kravenai/ghetto507/Principal.java | grep -o "[0-9]*$"); python3 lista.py sal/assets/juego $V $N > sal/assets/juego.txt
aapt package -f -m -J sal/gen -M AndroidManifest.xml -S res -I $JAR
javac -nowarn --release 8 -encoding UTF-8 -cp $JAR -d sal/sop $(find soporte -name "*.java") 2>&1 | grep -v "warning\|Picked\|Note" || true
javac -nowarn --release 8 -encoding UTF-8 -cp $JAR:sal/sop -d sal/cls $(find src sal/gen -name "*.java") 2>&1 | grep -v "warning\|Picked\|Note" || true
dalvik-exchange --dex --min-sdk-version=24 --output=sal/classes.dex sal/cls 2>&1 | grep -v Picked || true
aapt package -f -M AndroidManifest.xml -S res -A sal/assets -I $JAR -0 mp3 -0 mp4 -0 webp -0 jpg -0 png -0 woff2 -F sal/a.apk 2>&1 | grep -v Picked || true
# android.jar 23 no conoce "density" ni "colorMode" en configChanges: se agregan sus bits al manifiesto ya compilado
(cd sal && unzip -qo a.apk AndroidManifest.xml && python3 -c "b=open('AndroidManifest.xml','rb').read(); v=(0x40002ffc).to_bytes(4,'little'); assert b.count(v)==1; open('AndroidManifest.xml','wb').write(b.replace(v,(0x40007ffc).to_bytes(4,'little')))" && zip -q a.apk AndroidManifest.xml)
(cd sal && aapt add a.apk classes.dex >/dev/null); zipalign -f 4 sal/a.apk sal/b.apk
. ./llave.properties; apksigner sign --ks llave.jks --ks-key-alias $alias --ks-pass pass:$clave --out El-Ghetto-507.apk sal/b.apk 2>&1 | grep -v Picked || true; ls -la El-Ghetto-507.apk
