# PoolNoodle Android TV end-to-end tests

Black-box Appium + WebdriverIO + Cucumber scenarios driven by [`@giejay/android-e2e-runner`](https://github.com/giejay/android-e2e-runner) against an isolated Immich server stack (`docker-compose.e2e.yml`).

## Sign-in with a remote

Launch a signed-out TV build on the email sign-in screen with the on-screen keyboard enabled.
Set `ANDROID_SERIAL` to that device and run `python3 e2e/login_focus.py` with ADB on your path.
The check moves through the three fields and both buttons. It opens each editor with Select,
dismisses it with Back and checks that moving focus leaves the keyboard closed. It never submits
the form or saves a screen dump.

## Playback controls and return focus

On a signed-in emulator using English labels, open a video grid and focus a recording
with at least a minute of playback. Set ANDROID_SERIAL and run **python3 e2e/playback.py**.
It checks the initial overlays, opens the controls, waits past the former timeout, tests
Shuffle and Autoplay, cancels Hide and verifies both Back presses. It saves no screenshots,
video titles or identifiers. For automatic advancement, start on a shorter clip and run
**python3 e2e/playback.py --advance** with another clip following it in the same row.
Use clips over 15 seconds long for this mode to allow time for UI inspection.

## Video card layout

On a signed-in emulator, open a video-only grid at the top of its first row with known durations and filenames. Set `ANDROID_SERIAL` and run `python3 e2e/video_cards.py`. Repeat on Timeline, Seasonal, Concerts, search results and albums. This checks the preview aspect ratio, duration placement and text below the picture without saving images or filenames.

## Local preview check

For an existing, signed-in PoolNoodle TV emulator, focus a video on Timeline with a second video directly to its right. Choose two recordings that visibly move in the first six seconds. With ADB on your path and `ANDROID_SERIAL` pointing to that emulator, run `python3 e2e/tile_previews.py`. This check uses Python 3 and ADB only. It samples both pictures in memory, presses Right, then checks that playback changes tiles. It leaves the second tile selected and keeps the library and account intact.

## Prerequisites

- Docker, Node 22+, and an Android SDK (`ANDROID_HOME`) with an Android TV AVD (default `Television_4K`).
- First-time setup inside `e2e/`:

```bash
npm install
npm run setup:appium
```

## Running

```bash
# Static checks only (TypeScript, Cucumber dry-run, Compose validation)
npm run test:android -- --static-only

# Build debug APK, start emulators/stack, and run all scenarios across 2 slots
npm run test:android -- --build-apk --slots 2 --start-emulators

# Run one feature or scenario
npm run test:android:suite -- overlay_editor
npm run test:android:single -- "Open a seeded album"

# View failure summary & retry failed scenarios from the latest full run
npm run test:android:report
npm run test:android:retry -- --all
```

## Slow scenarios

Scenarios tagged `@slow` (such as the 3,000-album picker in `large_album_library.feature`) are
skipped unless `E2E_RUN_SLOW=1` is set. Run them locally when you change what they cover; the
GitHub workflow never sets it.

```bash
E2E_RUN_SLOW=1 npm run test:android -- --feature large_album_library
```

## Ports

Slot *i* binds host port `22830 + i` (`E2E_IMMICH_PORT`) for `immich-server`, forwarded to `http://localhost:2283` inside the slot's emulator via `adb reverse`.
