#!/usr/bin/env bash
# Exercise the Android signing tools with disposable fixtures before touching release secrets.
set -euo pipefail
umask 077
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
cp "$(dirname "$0")/sign-apk.sh" "$tmp/"
cd "$tmp"
export PATH="$ANDROID_HOME/build-tools/37.0.0:$PATH"
platform=$(find "$ANDROID_HOME/platforms" -path '*/android-37.0*/android.jar' -print -quit)
test -n "$platform"
pass=$(openssl rand -hex 32)
export pass
keytool -genkeypair -storetype PKCS12 -alias poolnoodle-tv -keystore dummy.p12 -storepass:env pass -keyalg RSA -keysize 2048 -validity 1 -dname 'CN=Test Only'
keytool -exportcert -alias poolnoodle-tv -keystore dummy.p12 -storepass:env pass | sha256sum | cut -d ' ' -f1 > tv-release-cert.sha256
fixture() {
  cat > AndroidManifest.xml <<XML
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="$1" android:versionCode="160" android:versionName="1.0.0">
  <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="37"/>
  <application android:label="Test" android:debuggable="$2">
    <activity android:name=".MainActivity" android:exported="true">
      <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.$3" />
      </intent-filter>
    </activity>
  </application>
</manifest>
XML
  aapt package -f -M AndroidManifest.xml -I "$platform" -F test.apk
}
sign() {
 printf '%s\n' "$pass" | ./sign-apk.sh test.apk dummy.p12 "$1" "$2"
}
reject() {
 if sign "$1" failure > /dev/null 2>&1; then echo "Incorrectly signed $2"; exit 1; fi
 test ! -e failure/PoolNoodle-TV.apk
 echo "Rejected $2"
}
pkg=com.seanbrown.poolnoodle.tv
fixture "$pkg" false LEANBACK_LAUNCHER
sign 1.0.0 success
reject 1.0.1 wrong-version
fixture org.example.test false LEANBACK_LAUNCHER
reject 1.0.0 wrong-package
fixture "$pkg" true LEANBACK_LAUNCHER
reject 1.0.0 debug
fixture "$pkg" false LAUNCHER
reject 1.0.0 non-tv
fixture "$pkg" false LEANBACK_LAUNCHER
printf '%064d\n' 0 > tv-release-cert.sha256
reject 1.0.0 wrong-certificate
