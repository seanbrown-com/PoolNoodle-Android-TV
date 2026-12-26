# PoolNoodle for Android TV

Browse and play the videos on your [PoolNoodle server](https://github.com/seanbrown-com/pool-noodle)
with a TV remote. This is a fork of [Immich Android TV](https://github.com/giejay/Immich-Android-TV).
It uses the Immich API and its own Android application ID, `com.seanbrown.poolnoodle.tv`.

## Installation

Download the [latest signed APK](https://github.com/seanbrown-com/PoolNoodle-Android-TV/releases/latest/download/PoolNoodle-TV.apk)
and its [SHA-256 checksum](https://github.com/seanbrown-com/PoolNoodle-Android-TV/releases/latest/download/PoolNoodle-TV.apk.sha256)
to the same folder. For an older build, download both files from the same [release](https://github.com/seanbrown-com/PoolNoodle-Android-TV/releases).

1. Use Android TV or Android-based Fire TV running Android 7.0 (API 24) or later. Vega OS cannot install APKs.
2. On your computer, install [Android SDK Platform Tools](https://developer.android.com/tools/releases/platform-tools).
   On Fire TV, open **Settings → My Fire TV → About**. Select the device name seven times if **Developer Options** is hidden.
   Enable **ADB debugging** under **Developer Options** and find the TV's IP address under **About → Network**.
3. Open a terminal in the download folder. Replace `TV_IP` with the TV's address and accept the connection prompt on the TV.

~~~sh
shasum -a 256 -c PoolNoodle-TV.apk.sha256
adb connect TV_IP:5555
adb -s TV_IP:5555 install -r PoolNoodle-TV.apk
adb disconnect TV_IP:5555
~~~

Stop if verification fails. On Linux, `sha256sum -c PoolNoodle-TV.apk.sha256` also works.
Turn off ADB debugging when done. Launch **PoolNoodle** from the TV's apps.
This first release installs alongside earlier debug builds and Immich Android TV. Sign in once in the new app.
Future updates use the same installation command and retain your settings.

Public builds have no preconfigured server, demo login, Firebase Analytics or Crashlytics.
For signing details and future releases, see [Releasing PoolNoodle TV](RELEASING.md).

## PoolNoodle TV sign-in

Use your PoolNoodle server address, account email and password. Sign-in goes directly to
the server. The TV encrypts the returned session token with Android Keystore and discards
the password when you leave the form. It keeps you signed in across restarts. To switch
accounts or disconnect, open **Settings → Server & account → Sign out**. If the server
was unreachable during sign-out, you can also revoke that session in the web app.

For the local Docker test, debug builds on Android Studio emulators prefill
`http://10.0.2.2:2284` (the host Mac). On physical TVs, use the reachable address of
your server, preferably HTTPS. **Other sign-in options** allows API key sign-in.
Email sign-in requires no API key.

## Home videos

Starting with v1.0.4, the TV timeline requests the same Live Photo exclusions as PoolNoodle web.
On a compatible server, both the day count and the grid omit paired motion clips and short
videos with a Live Photo identifier. Ordinary short recordings stay visible. Duplicate groups
remain available for review under **Utilities → Duplicates** in Immich.

The launcher has a 16∶9 banner and a square PNG. Both include the PoolNoodle name beside
the noodle. Some Fire TV launchers place a square icon inside a wider tile and control the
padding around it.

Pause on a video for 300 ms with the remote or a mouse to start a silent loop. Moving away stops it. OK opens normal playback. With an email session, TV uses the short clip from the Home videos index. When a clip is missing or you use an API key, TV streams the first six seconds of playback. If the server cannot play either, the thumbnail stays visible.

**Search** combines Anything, Description, Text on Screen and Spoken Word in the field selector. Use an email session for indexed tags and dialogue. The timeline shows one bar per recording day with a year selector, a focus summary and previous and next arrows.

**Map** uses the server’s map style and video markers. Press Left or Right to highlight a group, Up to zoom out, Down to zoom in, and OK to see its videos. Press Back to return to the same location, then Back again to return to the sidebar.

## Playback

Leave **Force original video** off for automatic playback. Starting with v1.0.3, the TV
tries the original for unedited videos. If decoding fails or buffering lasts eight seconds,
it requests an adaptive stream at the same position. Enable **Real-time Transcoding** in
the server's video transcoding settings for this fallback. If the stream is unavailable,
the player tries the normal Immich playback URL, which can serve a saved conversion.
A session without permission to download originals uses the normal playback URL directly.

Press OK to open the controls. Back closes them first. Press Back again to return to the
last video you watched. CC toggles available subtitles. Hide archives the video after
confirmation. You can restore it from Archive in the Immich web app.

**Autoplay** continues through videos in the current selection. It starts off for an individual
video and on for Play all and Shuffle all. **Shuffle** chooses the next video at random without
repeating one in the same pass. Both switches apply to the current playback session.

## Build

Use JDK 25, Android SDK Platform 37.0 and Build Tools 37.0.0.

~~~sh
git clone --branch main https://github.com/seanbrown-com/PoolNoodle-Android-TV.git
cd PoolNoodle-Android-TV
cp -n app/strings_other.xml.example app/src/main/res/values/strings_other.xml
./gradlew :app:assembleDebug :app:testDebugUnitTest detekt
~~~

The APK is in **app/build/outputs/apk/debug**. Run
**adb install -r -t app/build/outputs/apk/debug/PoolNoodle-TV-*.apk** with a single
Android TV emulator or Fire TV connected. Debug and release builds use separate package IDs.

## Contributing

Read [AGENTS.md](AGENTS.md) and run the [end-to-end checks](e2e/README.md) before opening a
[pull request](https://github.com/seanbrown-com/PoolNoodle-Android-TV/pulls).
Use test footage for screenshots to protect your home videos.

## Credits

PoolNoodle builds on [giejay’s Immich Android TV](https://github.com/giejay/Immich-Android-TV)
and [Immich](https://github.com/immich-app/immich). You can
[support the original Android TV author](https://www.buymeacoffee.com/giejay).

## FAQ

#### How do I set the app as a screensaver?

1. Enable development mode on the device (click the build number or "Android TV OS Build" 7 times in
   the System->About settings).
2. Go to System -> Developer Options and enable USB Debugging.
3. If you don't have ADB installed on your PC, follow these
   instructions: https://www.xda-developers.com/install-adb-windows-macos-linux/
4. After downloading/installing ADB on the PC, connect to the device using it's IP: adb connect
   192.168.xx.xx.
5. If you have an Amazon Fire TV, first execute this command and reboot after: 'adb shell settings put secure amazon_ambient_enabled 0'
6. Execute the following command: 'adb shell settings put secure
   screensaver_components com.seanbrown.poolnoodle.tv/nl.giejay.android.tv.immich.screensaver.ScreenSaverService'
7. Done!
