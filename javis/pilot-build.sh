#!/usr/bin/env bash
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
src="$here/../app/src/main/java/vn/javis/iii"
: "${BUILD_TOOLS:?}" "${ANDROID_JAR:?}" "${ECJ_JAR:?}"
mkdir -p pilotbuild/classes pilotbuild/dex pilotbuild/shizuku
# Small pinned official API AARs; do not bundle any external manager APK.
declare -A checks=(
 [api]=4def9bde498ef8626614c2fc5db9af4749c86f16f6c33e3f5658d35e70bab59b
 [provider]=b0f18cd9812464ec171c53cac93a819fe411718a3965c311f01eb4de265381b3
 [aidl]=33fe7191cdd69fcb66d649264f3b0c47acb2f3d6343afc05b98dbbff6f221963
 [shared]=4659642c9339be0a26e9c65bb8648f7ad6d8f4a465f557993ccbc78802381635
)
for a in api provider aidl shared; do
  dest="pilotbuild/shizuku/$a.aar"
  if [[ -n "${SHIZUKU_AAR_DIR:-}" ]]; then cp "$SHIZUKU_AAR_DIR/shizuku-$a.aar" "$dest"
  else curl -fsSL --retry 2 --max-time 90 "https://repo.maven.apache.org/maven2/dev/rikka/shizuku/$a/13.1.5/$a-13.1.5.aar" -o "$dest"; fi
  echo "${checks[$a]}  $dest" | sha256sum -c -
  unzip -p "$dest" classes.jar > "pilotbuild/shizuku/$a.jar"
done
cpstub=$(printf ':%s' pilotbuild/shizuku/*.jar); cpstub=${cpstub:1}
java -jar "$ECJ_JAR" -1.8 -proc:none -bootclasspath "$ANDROID_JAR:$BUILD_TOOLS/core-lambda-stubs.jar" -classpath "$cpstub" -d pilotbuild/classes "$src"/*.java
"$BUILD_TOOLS/d8" --lib "$ANDROID_JAR" --min-api 34 --output pilotbuild/dex pilotbuild/classes/vn/javis/iii/*.class pilotbuild/shizuku/*.jar
cp pilotbuild/dex/classes.dex decoded/classes2.dex
