# MyTube

![MyTube](docs/screenshots/hero.png)

**A YouTube player for Android, without the ads, the tracking or the clutter.**

Native Kotlin + Jetpack Compose on top of Media3, with the streams read by
[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor). Sideloaded, no Play Store,
no ad SDK, no analytics.

> MyTube is a personal fork of **[Skipii](https://github.com/deciocrytek/Skipii)** by
> [Decio](https://github.com/deciocrytek). All credit for the app belongs to him and Skipii's
> contributors — this fork renames it, changes a few defaults and adds a sleep timer, multiple
> accounts, on-video controls, "download all" for playlists, channel blocking, translation and a
> few other things people asked for. [What MyTube changes](docs/features-mytube.md) lists them
> with the files involved. Licensed GPL-3.0, like upstream.

## Install

1. Download **MyTube.apk** from [Releases](../../releases/latest).
2. Allow installs from your browser or file manager, then open the file.
   (Or `adb install -r MyTube.apk`.)

Android 8.0 or newer. Works signed out; signing in with Google adds the account feeds and sync.

## What it does

**Playback**
- Ad-free playback of YouTube's own streams (DASH/HLS), 1080p and up, audio tracks and dubs.
- Background audio, audio-only mode, picture-in-picture, zoom-to-fill, hold for 2×.
- Double-tap to seek, chapters, storyboards while scrubbing, adjustable seek step.
- **Sleep timer**: 15/30/45/60 minutes or end of video — stops background audio too.
- **SponsorBlock**: skip/ask/show per category, marks on the progress bar.
- Live streams with chat (Top/All, replays), scheduled streams with reminders.
- Captions: creator and auto-generated tracks, transcript search (copyable in one tap), on-phone
  translation (ML Kit).
- Video quality picked once in Settings, for every video after it.
- Ambient light: the player's page is washed with the video's own lower edge, stretched from a tiny frame,
  so it follows the picture as it plays (Appearance, off in one switch).
- **Focus mode**: Home becomes one card and a search button — on by hand or between two hours every day
  (Settings › Focus mode), for when the feed is what you came to avoid.
- Translate a video's description and comments into the app's language, on the phone.
- Comments beside the video in fullscreen, so you read and post without leaving the picture.

**Library**
- **Downloads** for offline playback (video or audio only, resume, auto-download Watch Later,
  download a whole playlist at one quality).
- Queue with drag-to-reorder, swipe right on any card to queue it.
- Continue watching, history, Watch later, Liked, playlists — with search inside lists, and
  "mark as watched / unwatched" by hand.
- Shorts feed (can be turned off entirely).

**Home & feeds**
- Your feed or a general one; hide watched, mute words/channels, minimum length, sort rules.
- Comments: sort by top/newest, like, reply, post (signed in), and translate into the app's
  language with one tap (on the phone, like the captions).
- Block channels (from a video, a short or the channel's page — gone from Home, Subscriptions,
  search and More videos), dislike counts, and "not interested" that stays put.

**Everywhere**
- **Multiple accounts** with a switcher (double-tap or long-press the avatar).
- Phone, tablet, foldable, TV (leanback) and split-screen layouts.
- Home-screen widgets, Material 3 Expressive themes (incl. AMOLED), 13 languages.

## Screenshots

Screenshots of the app (Home, player, Settings) are on their way — they have to be taken on a
phone with an account, so they aren't placeholder feeds.

## Build

Needs JDK 21 and the Android SDK (platform 36, build-tools 36).

```sh
export JAVA_HOME=/path/to/jdk-21
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease      # signed with the debug key, installs over debug builds
./gradlew testDebugUnitTest    # parser tests (InnerTube captures)
```

`app/build.gradle.kts` holds the app id (`com.mytube.app`) and the version. `CLAUDE.md` is
upstream's working document for the codebase — read it before changing behaviour, it explains
how most of it works and why.

## FAQ

**Do I need a Google account?** No. Signed out you get search, channels, playlists, downloads,
Shorts and playback. Signed in adds Home, Subscriptions, history, likes/subscribes and comments.

**What does the app send to third parties?** SponsorBlock gets the video id and the segments it already
sends; Return YouTube Dislike gets the video id for the dislike count; captions translated on the phone use
Google's ML Kit, on the device. There is no analytics and no tracking SDK.

**Is this legal?** It plays publicly available streams the way a browser does, without ads.
Hosting or redistributing the media is not covered by that. SponsorBlock's data is CC BY-NC-SA,
so this app must not be used commercially.

**How do updates work?** Every six hours (and on the first start after a new version) MyTube asks
its own GitHub releases for the latest. A newer one downloads over Wi-Fi and **installs by itself
when you leave the app** (Settings › About turns that off; it never installs while something is
playing or on mobile data). The **Update** pill on Home shows what's new and installs on a tap if
you'd rather do it now.

**Known limits**: videos that need a PO token (age-restricted, some live) can't play — that's
upstream NewPipeExtractor's open issue, same as every other third-party client.

## Releases

`scripts/publish-apk.sh` builds the release APK and publishes it as a GitHub Release
(tag `v<versionName>`, asset `MyTube.apk`); the app's updater reads
`https://api.github.com/repos/arnauluengo/MyTube/releases`. Publishing from a fork means replacing
that URL in `AppUpdate.RELEASES_URL`, and **always sign with the same key**: a release signed with
another one can't install over the app already on the phone.

## Contact

Bugs and ideas: the **Email the developer** row in Settings › About, or
[an issue](https://github.com/arnauluengo/MyTube/issues). The in-app problem report
(Settings › About) comes with the log already attached.

## Credits

- [Skipii](https://github.com/deciocrytek/Skipii) by Decio ([@y7esdii](https://x.com/y7esdii)) — the app itself.
- [NewPipe / NewPipeExtractor](https://github.com/TeamNewPipe) — stream extraction.
- [SponsorBlock](https://sponsor.ajay.app) — segment data (CC BY-NC-SA).
- [AndroidX Media3](https://developer.android.com/media/media3), Compose, Coil, WorkManager.
- Contributions to Skipii by [@essopsp](https://github.com/essopsp), [@BaooRaami](https://github.com/BaooRaami),
  [@nsk-47](https://github.com/nsk-47) and the rest of its issue reporters.

## Licence

[GPL-3.0](LICENSE).
