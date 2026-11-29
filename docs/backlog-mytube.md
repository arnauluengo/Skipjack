# MyTube backlog — what people ask for, and where MyTube stands

Sources: GitHub issue trackers of the players people use instead of the YouTube app
(`docs/backlog-research.md` is the raw log, refreshed by `scripts/research-requests.sh`),
plus r/youtube, r/NewPipe, r/AfterVanced threads.

Already in MyTube (nothing to do): no ads, no tracking, SponsorBlock, background audio,
Shorts (and a switch to turn them off), downloads (per video, audio-only, watched cleanup),
live streams + chat, captions (incl. on-phone translation), dubbing/audio tracks, queue with
reorder, swipe-to-queue, playlist search, watch history, Continue watching, "don't recommend
channel", hide watched, muted words/channels, comment sort, search filters (date/type/length),
chapters, storyboards, PiP, zoom to fill, hold for 2×, double-tap seek, sleep-safe resume,
Chromecast-free TV build, widgets, tablet/fold/TV layouts.

## Done in this fork

- Rebrand (name, icon, `com.mytube.app`), no upstream self-update, no developer card.
- Player controls default to on-the-video; video settings behind one ⋮ card.
- Home chips limited to All · Recently updated · first two topics · New to you.
- Multiple accounts with a switcher (avatar double tap or Settings › Account).

## Requested, worth doing (ranked)

1. **Sleep timer** (NewPipe #2830, asked constantly): 15/30/45/60 min or end of video, pausing
   in the service so background audio stops too. Small, self-contained.
2. **Bulk download** (NewPipe #5482, 89 pts): "Download all" on a playlist / queue page.
   The download machinery exists per video; this is the queue-side loop plus a confirm sheet.
3. **Return YouTube Dislike counts** (r/youtube: "bring back dislike" is the top recurring wish):
   `returnyoutubedislikeapi.com/votes?videoId=` shown next to the dislike button. Third-party
   API: sends the video id only, same as SponsorBlock already does.
4. **Copy transcript / copy description** (r/youtube "copy transcripts with one click"):
   the transcript panel and the description are already on screen; a copy action is a few lines.
5. **Mark watched / unwatched** by hand (NewPipe, SmartTube "watched videos not removed"):
   `WatchedStore` exists for downloads; the feed's hide-watched uses YouTube's progress.
6. **Sync between devices** (NewPipe #5325, and asked in chat about Supabase): metadata only
   (resume spots, queue, downloads list) — media stays local. Needs a backend decision.
7. **Cast to TV** (NewPipe #5060): Chromecast needs the Google Cast SDK and a receiver page.
   Big; skip unless it becomes the main ask.
8. **AI-content filter / slop blocklists** (SmartTube #6023, LibreTube #8534): a channel list
   imported from the community lists, on top of the existing muted words/channels.

## Rejected or out of reach

- Ad skipping on YouTube's own player: not applicable (MyTube plays streams directly).
- PO-token / bot-check fixes: upstream NewPipeExtractor work (SABR clients), not an app feature.
- DeArrow "clean" titles/thumbnails: rejected by the original author for this app's design.
- Sign-in suspension workarounds: the app already does what it can; iOS/TV clients need the
  player JS which the extractor can't run.
