# MyTube

A personal Android YouTube player: a fork of **[Skipii](https://github.com/deciocrytek/Skipii)**,
rebranded and adjusted for one person's use.

No ads, no tracking SDK, sideloaded. Native Android (Kotlin + Jetpack Compose + Media3),
streams read with NewPipeExtractor.

## What this fork changes

- Name, application id (`com.mytube.app`), launcher icon, status-bar icon.
- The developer card on Settings' front page is gone.
- Problem reports are shared through the share sheet (no e-mail address is baked in).
- The GitHub self-updater is off (`AppUpdate.RELEASES_URL` is empty): a build of this fork is
  signed with a different key, so the upstream releases would not install anyway. Fill the
  constant with `https://api.github.com/repos/<you>/MyTube/releases?per_page=30` and ship
  releases with `scripts/publish-apk.sh` to turn it back on.
- Everything else is upstream's work: playback, Shorts, downloads, live streams, captions and
  dubbing, SponsorBlock, comments, widgets, TV and tablet layouts, 13 languages.

## Build

Needs JDK 21 and the Android SDK (platform 36, build-tools 36).

```sh
export JAVA_HOME=/path/to/jdk-21
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease        # signed with the debug key, installs over debug builds
./gradlew testDebugUnitTest      # InnerTube / parser tests
```

`app/build.gradle.kts` has the app id and the version. `CLAUDE.md` is upstream's working
document for the codebase: read it before changing behaviour, it explains how most of it works
and why.

## Licence

GPL-3.0, as upstream: see [LICENSE](LICENSE). All credit for the app belongs to
[Decio](https://github.com/deciocrytek) (@y7esdii) and Skipii's contributors; this fork only
renames it and makes the small changes listed above. SponsorBlock data is CC BY-NC-SA, so this
fork must not be used commercially either.

Skipii's own README, changelog and design notes are kept in the repository
([CHANGELOG.md](CHANGELOG.md), `docs/`).
