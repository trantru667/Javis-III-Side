#!/usr/bin/env bash
# Deliberately runs without a release credential or a model account.
set -euo pipefail
umask 077
base="$(cd "$(dirname "$0")/.." && pwd)"
cd "$base"
out="$base/ci-result"
mkdir -p "$out"
work="$(mktemp -d)"
log="$work/verify.log"
phase=prepare
touch "$log"
report() {
    rc=$?
    set +e
    if [[ "$rc" -eq 0 ]]; then
        { echo "PASS | Javis III Side $version | CI test key only"
          grep -E '^(PASS:|Permission declarations:|Equal assets|[0-9]+ [0-9]+ resource IDs|Checksum verified)' "$log"
        } > "$out/summary.txt"
    else
        { echo "FAIL | $phase | exit $rc"
          tail -32 "$log" | cut -c1-240
        } > "$out/summary.txt"
    fi
    cat "$out/summary.txt"
    if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
        { echo '### Javis III Side'
          sed 's/^/    /' "$out/summary.txt"
        } >> "$GITHUB_STEP_SUMMARY"
    fi
    rm -rf "$work"
    exit "$rc"
}
trap report EXIT
version="$(python3 javis/versioning.py name)"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+(-D)?$ ]]
download_checked(){
    local file="$1" digest="$2" url="$3"
    phase="fetch $file"
    if [[ -n "${JAVIS_OFFLINE_INPUTS:-}" ]]; then
        cp "$JAVIS_OFFLINE_INPUTS/$file" "$work/$file"
    else
        curl --fail --silent --show-error --location --retry 2 --max-time 180 "$url" -o "$work/$file"
    fi
    echo "$digest  $work/$file" | sha256sum -c -
}
{
download_checked apktool.jar 66cf4524a4a45a7f56567d08b2c9b6ec237bcdd78cee69fd4a59c8a0243aeafa https://github.com/iBotPeaches/Apktool/releases/download/v2.12.1/apktool_2.12.1.jar
download_checked ecj.jar 05cc22a24e7982970f63a405fc6c820bc80b806f27f3c5a6236fc475f8f7152b https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.40.0/ecj-3.40.0.jar
download_checked tools.zip 5d9ac77fb6ff43d9da518a337b4fcf8f9097113df531d99ccefe80ef7ce8250b https://dl.google.com/android/repository/build-tools_r36_linux.zip
download_checked platform.zip 37607369a28c5b640b3a7998868d45898ebcb777565a0e85f9acf36f29631d2e https://dl.google.com/android/repository/platform-36_r02.zip
download_checked eta.apk f880b40745854b79a9fe47db5d38b33f63ac3b91905603a6cdb004906f44bd6c https://github.com/Mangi-11/Eta/releases/download/v4.0.3/Eta-v4.0.3.apk
phase=tools
unzip -q "$work/tools.zip" -d "$work"
unzip -q "$work/platform.zip" -d "$work"
export BUILD_TOOLS="$work/android-16" ANDROID_JAR="$work/android-36/android.jar"
export APKTOOL_JAR="$work/apktool.jar" ECJ_JAR="$work/ecj.jar"
export J3_KEYSTORE="$work/ci.p12" J3_UNSIGNED_OUT="$work/unsigned.apk"
J3PASS="$(python3 -c 'import secrets;print(secrets.token_hex(20))')"
export J3PASS
keytool -genkeypair -keystore "$J3_KEYSTORE" -storepass:env J3PASS -keypass:env J3PASS -alias ci -keyalg RSA -keysize 3072 -validity 30 -dname "CN=CI test only" -storetype PKCS12
phase=package
bash javis/repack.sh "$work/eta.apk" "$work/ci.apk"
unset J3PASS
phase=verify
python3 javis/verify.py "$work/eta.apk" "$work/ci.apk"
phase=touch
python3 javis/test-touch.py
phase=pilot
python3 javis/test-pilot.py
phase=standard-display
python3 javis/test-standard-display.py
phase=shizuku
python3 javis/test-shizuku.py
python3 javis/test-side-backend.py
python3 javis/test-side-v12.py
python3 javis/test-side-v13.py
python3 javis/test-side-v14.py
phase=artifacts
prefix="Javis-III-$version-Side"
cp "$work/ci.apk" "$out/$prefix-CI-only.apk"
cp "$work/unsigned.apk" "$out/$prefix-unsigned.apk"
(cd "$out" && sha256sum "$prefix-CI-only.apk" "$prefix-unsigned.apk" > SHA256SUMS)
} >> "$log" 2>&1
