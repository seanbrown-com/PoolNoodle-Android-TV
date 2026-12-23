# PoolNoodle for Android TV

Browse and play the videos on your [PoolNoodle server](https://github.com/seanbrown-com/pool-noodle)
with a TV remote. This is a fork of [Immich Android TV](https://github.com/giejay/Immich-Android-TV).
It retains the Immich API, Android package ID, deep links and preference keys for compatibility.

## PoolNoodle TV sign-in

Use your PoolNoodle server address, account email and password. Sign-in goes directly to
the server. The TV encrypts the returned session token with Android Keystore and discards
the password when you leave the form. It keeps you signed in across restarts. To switch
accounts or disconnect, open **Settings → Server & account → Sign out**. If the server
was unreachable during sign-out, you can also revoke that session in the web app.

For the local Docker test, debug builds on Android Studio emulators prefill
`http://10.0.2.2:2284` (the host Mac). On physical TVs, use the reachable address of
your server, preferably HTTPS. **Other sign-in options** opens the existing API key and
phone flows. An API key is optional for email sign-in.

## Home videos

Pause on a video for 300 ms with the remote or a mouse to start a silent loop. Moving away stops it. OK opens normal playback. With an email session, TV uses the short clip from the Home videos index. When a clip is missing or you use an API key, TV streams the first six seconds of playback. If the server cannot play either, the thumbnail stays visible.

**Search** combines Anything, Description, Text on Screen and Spoken Word in the field selector. Use an email session for indexed tags and dialogue. The timeline shows one bar per recording day with a year selector, a focus summary and previous and next arrows.

**Map** uses the server’s map style and video markers. Press Left or Right to highlight a group, Up to zoom out, Down to zoom in, and OK to see its videos. Press Back to return to the same location, then Back again to return to the sidebar.

## Playback

Press OK to open the controls. Back closes them first. Press Back again to return to the
last video you watched. CC toggles available subtitles. Hide archives the video after
confirmation. You can restore it from Archive in the Immich web app.

**Autoplay** continues through videos in the current selection. It starts off for an individual
video and on for Play all and Shuffle all. **Shuffle** chooses the next video at random without
repeating one in the same pass. Both switches apply to the current playback session.

## Build

Use JDK 21, the Android SDK with platform 37 and Build Tools 37.0.0.

~~~sh
git clone --branch codex/video-captions https://github.com/seanbrown-com/PoolNoodle-Android-TV.git
cd PoolNoodle-Android-TV
cp -n app/google-services.example app/google-services.json
cp -n app/strings_other.xml.example app/src/main/res/values/strings-other.xml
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
   screensaver_components nl.giejay.android.tv.immich/.screensaver.ScreenSaverService'
7. Done!
