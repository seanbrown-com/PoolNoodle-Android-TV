# Releasing PoolNoodle TV

The release channel is [GitHub Releases](https://github.com/seanbrown-com/PoolNoodle-Android-TV/releases).
The public APK is `com.seanbrown.poolnoodle.tv`. Keep this application ID and the signing
key stable so users can install updates over their existing app. The Kotlin namespace stays
`nl.giejay.android.tv.immich` to keep class names compatible.

## Publish a new version

1. Start on the reviewed TV branch with a clean working tree and fetch existing tags.
2. Run `./create-release.sh 1.0.1`, replacing the example with the new version.
   The script increments Android's version code, commits the version change and creates
   an annotated local tag. If the version is already set, the script tags the current commit.
3. Review `git show HEAD`. Run the exact `git push --atomic` command printed by the script
   to push the branch and tag together. An ordinary branch push only runs CI.
4. Follow **Publish PoolNoodle TV** in [Actions](https://github.com/seanbrown-com/PoolNoodle-Android-TV/actions).
   The tag must be `poolnoodle-tv-MAJOR.MINOR.PATCH` and match `app/build.gradle`.
   The build runs tests and detekt, checks dependencies, and produces an unsigned APK.
   A separate runner signs and verifies it. Only the publish job has permission to write a release.
5. Follow the [installation instructions](README.md#installation) from a signed-out browser.
   Verify both files come from the same release and smoke-test login, navigation, playback,
   captions, and sign-out using a test account. Keep private server details out of reports.

For a transient failure, rerun the failed jobs on the existing tag. For a source fix,
create a higher version with a new tag. Never replace assets on a published release.
The stable links always end in `releases/latest/download/PoolNoodle-TV.apk` and
`releases/latest/download/PoolNoodle-TV.apk.sha256`.

## One-time maintainer setup

Enable GitHub Actions for the fork. Under **Settings → Environments**, create
`poolnoodle-tv-release` with **Selected branches and tags**. Allow only tags matching
`poolnoodle-tv-*`. Limit who can create release tags and review changes to workflows and
signing scripts. Keep the signing credentials scoped to this environment.

| Environment secret | Value |
| --- | --- |
| `POOLNOODLE_TV_KEYSTORE_B64` | Base64 of the production PKCS12 keystore, alias `poolnoodle-tv` |
| `POOLNOODLE_TV_KEYSTORE_PASSWORD` | Password shared by that keystore and key |

Keep an encrypted offline backup of the keystore and store the password separately.
The public certificate fingerprint in [scripts/tv-release-cert.sha256](scripts/tv-release-cert.sha256)
must match `apksigner verify --print-certs PoolNoodle-TV.apk`. Never commit a key or
include credentials in Gradle properties, release notes, uploaded artifacts, or issue reports.

The release build uses only the blank public resource template. For local checks on a
clean Linux checkout with Android command-line tools and JDK 25, run
`./scripts/ci-build.sh release`. This leaves an unsigned APK in
`app/build/outputs/apk/release/`. Only distribute the signed and verified artifact.
