#!/usr/bin/env bash
set -euo pipefail
: "${APKTOOL_JAR:?Set APKTOOL_JAR}" "${BUILD_TOOLS:?Set BUILD_TOOLS}" "${J3_KEYSTORE:?Set J3_KEYSTORE}" "${J3PASS:?Set J3PASS}"
here="$(cd "$(dirname "$0")" && pwd)"
jar="$(realpath "$APKTOOL_JAR")"
bt="$(realpath "$BUILD_TOOLS")"
key="$(realpath "$J3_KEYSTORE")"
version="$(python3 "$here/versioning.py" name)"
name="$(realpath -m "${2:-Javis-III-$version-Side-arm64.apk}")"
if [[ -e "$name" ]]; then echo "Output already exists: $name" >&2; exit 1; fi
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
cp "${1:?Supply the original Eta 4.0.3 APK}" "$tmp/base.apk"
cd "$tmp"
echo 'f880b40745854b79a9fe47db5d38b33f63ac3b91905603a6cdb004906f44bd6c  base.apk' | sha256sum -c -
"$bt/apksigner" verify base.apk
java -Xmx1600m -jar "$jar" d -s -o decoded base.apk
java -Xmx3500m -jar "$jar" d -r -o bytecode base.apk
python3 "$here/ident.py"
python3 "$here/pilot.py"
python3 -B "$here/display.py"
python3 -B "$here/zoom.py"
python3 -B "$here/touch.py"
python3 -B "$here/side.py"
python3 -B "$here/standard-display.py"
python3 -B "$here/shizuku-agent.py"
bash "$here/pilot-build.sh"
java -Xmx2700m -jar "$jar" b bytecode -o identity.apk
unzip -p identity.apk classes.dex >decoded/classes.dex
python3 "$here/prepare.py"
# Restore the original binary voice service descriptor with API 37 attributes.
# The old baseline profile is indexed to the upstream DEX and must be omitted.
java -Xmx1600m -jar "$jar" b -f decoded -o packed-eta.apk
python3 - <<'PY'
from zipfile import ZipFile,ZIP_STORED
with ZipFile('base.apk') as base,ZipFile('packed-eta.apk') as build,ZipFile('rebuilt.apk','w') as out:
 for info in build.infolist():
  f=info.filename
  if f.startswith('assets/dexopt/'): continue
  data=base.read('res/N8.xml') if f=='res/xml/voice_interaction_service.xml' else build.read(f)
  if f=='resources.arsc':info.compress_type=ZIP_STORED
  out.writestr(info,data)
PY
"$bt/zipalign" -f -P 16 4 rebuilt.apk aligned-eta.apk
if [[ -n "${J3_UNSIGNED_OUT:-}" ]]; then
    [[ ! -e "$J3_UNSIGNED_OUT" ]] || exit 1
    cp aligned-eta.apk "$J3_UNSIGNED_OUT"
fi
"$bt/apksigner" sign --ks "$key" --ks-pass env:J3PASS --out "$name" aligned-eta.apk
"$bt/apksigner" verify --verbose --print-certs "$name"|head -15
"$bt/zipalign" -c -P 16 4 "$name"
"$bt/aapt" dump badging "$name"|grep -E 'package:|launchable|application-label|native-code|locales:'
python3 "$here/test-presets.py" base.apk "$name"
python3 "$here/test-display.py" "$name"
python3 "$here/test-side.py"
python3 "$here/check-bindings.py" "$name"
sha256sum "$name"
