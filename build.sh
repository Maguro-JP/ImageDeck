#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
export PATH="$JAVA_HOME/bin:${BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}:$PATH"
jar=${ANDROID_JAR:-$ANDROID_HOME/platforms/android-35/android.jar}
work=$(mktemp -d)
mkdir -p "$work"/{assets/src/core,assets/src/features,classes,gen} build
cp index.html "$work/assets/"
cp -r assets "$work/assets/"
cp src/core/*.{js,css} "$work/assets/src/core/"
cp src/features/*.js "$work/assets/src/features/"
aapt2 compile --dir res -o "$work/res.zip"
aapt2 link -I "$jar" --manifest AndroidManifest.xml --java "$work/gen" -A "$work/assets" -o "$work/base.apk" "$work/res.zip"
javac --release 8 -encoding UTF-8 -classpath "$jar" -d "$work/classes" $(find src "$work/gen" -name '*.java')
d8 --min-api 26 --lib "$jar" --output "$work" $(find "$work/classes" -name '*.class')
(cd "$work" && zip -q base.apk classes.dex)
zipalign -f 4 "$work/base.apk" "$work/aligned.apk"
key=build/debug.jks
if [ ! -f "$key" ]; then
 keytool -genkeypair -keystore "$key" -storepass android -keypass android -alias debug -keyalg RSA -validity 3650 -dname CN=ImageDeck
fi
apksigner sign --ks "$key" --ks-pass pass:android --out build/ImageDeck.apk "$work/aligned.apk"
apksigner verify -v build/ImageDeck.apk
