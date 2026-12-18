# Skipjack

![Skipjack](docs/screenshots/hero.png)

**YouTube with the lights off.** An ad-free YouTube player for Android.

Website: **<https://arnauluengo.github.io/Skipjack/>** · Download: [releases](../../releases/latest)

Native Kotlin + Jetpack Compose on top of Media3, with the streams read by
[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor). Sideloaded, no Play Store,
no ad SDK, no analytics.

Made by [@arnauluengo](https://github.com/arnauluengo). [How it's put together](docs/features.md)
lists the pieces and the files behind them. Licensed GPL-3.0.

<div align="center">

## Support Skipjack

Skipjack is free, ad-free and has no tracking. If it saves you time, a coffee funds the next release.

<a href="https://ko-fi.com/arnauluengo"><img src="https://img.shields.io/badge/Buy%20me%20a%20coffee-Ko--fi-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=white" width="360" alt="Buy me a coffee on Ko-fi"></a>

</div>

## Install

1. Download **Skipjack.apk** from [Releases](../../releases/latest).
2. Allow installs from your browser or file manager, then open the file.
   (Or `adb install -r Skipjack.apk`.)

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
- Ambient light, the browser-extension way: the page takes a blurred copy of the whole video (a 32×18
  frame scaled up, saturated), following it at up to 30 frames a second (Appearance, off in one switch).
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
  search and More videos), see and unblock them in Settings › Your feed, hide videos YouTube labels
  as made with AI, dislike counts, and "not interested" that stays put.

**Everywhere**
- **Multiple accounts** with a switcher (double-tap or long-press the avatar).
- Phone, tablet, foldable, TV (leanback) and split-screen layouts.
- Home-screen widgets, Material 3 Expressive themes (incl. AMOLED), 13 languages.

## Screenshots

| Home | Player | Settings |
|---|---|---|
| <img src="docs/screenshots/home.jpg" width="260" alt="Home"> | <img src="docs/screenshots/player.jpg" width="260" alt="Player"> | <img src="docs/screenshots/settings.jpg" width="260" alt="Settings"> |

More: [Library](docs/screenshots/library.jpg) · [Search](docs/screenshots/search.jpg) ·
[Focus mode](docs/screenshots/focus.jpg) · [Fullscreen](docs/screenshots/fullscreen.jpg).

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

**How do updates work?** Every six hours (and on the first start after a new version) Skipjack asks
its own GitHub releases for the latest. A newer one downloads over Wi-Fi and **installs by itself
when you leave the app** (Settings › About turns that off; it never installs while something is
playing or on mobile data). The **Update** pill on Home shows what's new and installs on a tap if
you'd rather do it now.

**Known limits**: videos that need a PO token (age-restricted, some live) can't play — that's
upstream NewPipeExtractor's open issue, same as every other third-party client.

## Releases

`scripts/publish-apk.sh` builds the release APK and publishes it as a GitHub Release
(tag `v<versionName>`, asset `Skipjack.apk`); the app's updater reads
`https://api.github.com/repos/arnauluengo/Skipjack/releases`. **Always sign with the same key**: a
release signed with another one can't install over the app already on the phone.

## Contact

Bugs and ideas: the card at the bottom of Settings, or
[an issue](https://github.com/arnauluengo/Skipjack/issues). The in-app problem report
(Settings › About) comes with the log already attached.

## Thanks

- [NewPipe / NewPipeExtractor](https://github.com/TeamNewPipe) — stream extraction.
- [SponsorBlock](https://sponsor.ajay.app) — segment data (CC BY-NC-SA).
- [AndroidX Media3](https://developer.android.com/media/media3), Compose, Coil, WorkManager.

## Licence

[GPL-3.0](LICENSE).

## Support

<div align="center">

Skipjack stays free and ad-free. If it's useful to you, a coffee pays for the next release.

<a href="https://ko-fi.com/arnauluengo"><img src="https://img.shields.io/badge/Buy%20me%20a%20coffee-Ko--fi-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=white" width="360" alt="Buy me a coffee on Ko-fi"></a>

</div>
