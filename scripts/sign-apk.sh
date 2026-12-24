#!/usr/bin/env bash
# Run on Linux with Android Build Tools. The password is read by apksigner from stdin.
set -euo pipefail
umask 077

if [[ $# != 4 || ! $3 =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "Usage: $0 unsigned.apk key.p12 version output-directory < password" >&2
  exit 2
fi
input=$1
key=$2
version=$3
dest=$4
tools=${ANDROID_HOME:?}/build-tools/37.0.0
expected=$(cat "$(dirname "$0")/tv-release-cert.sha256")
[[ $expected =~ ^[a-f0-9]{64}$ ]]
mkdir -p "$dest"
name=PoolNoodle-TV.apk
test ! -e "$dest/$name"
work=$(mktemp -d "$dest/.sign.XXXXXXXX")
trap 'rm -rf "$work"' EXIT

"$tools/aapt" dump badging "$input" > "$work/badging"
grep -F "package: name='com.seanbrown.poolnoodle.tv' " "$work/badging" | grep -F "versionName='$version'"
grep -F 'android.intent.category.LEANBACK_LAUNCHER' <("$tools/aapt" dump xmltree "$input" AndroidManifest.xml)
if grep -q '^application-debuggable' "$work/badging"; then
  echo "Refusing to sign a debuggable app" >&2
  exit 1
fi
"$tools/zipalign" -P 16 4 "$input" "$work/aligned.apk"
"$tools/apksigner" sign --ks "$key" --ks-type PKCS12 --ks-key-alias poolnoodle-tv \
  --ks-pass stdin --v4-signing-enabled false --out "$work/$name" "$work/aligned.apk"
"$tools/zipalign" -c -P 16 4 "$work/$name"
"$tools/apksigner" verify --verbose --print-certs "$work/$name" > "$work/verify"
# Build Tools 37 prefixes the digest with "V3.0 Signer:" and older tools use "Signer #1".
actual=$(sed -nE 's/^(V[0-9.]+ Signer:|Signer #[0-9]+) certificate SHA-256 digest: ([a-f0-9]{64})$/\2/p' "$work/verify" | sort -u)
if [[ "$actual" != "$expected" ]]; then
  echo 'Signing certificate mismatch' >&2
  exit 1
fi
echo "Verified release certificate $actual"
(cd "$work" && sha256sum "$name" > "$name.sha256" && sha256sum -c "$name.sha256")
mv "$work/$name" "$work/$name.sha256" "$dest/"
