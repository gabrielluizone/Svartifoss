# Play Console — Data Safety section

Answers for **App content → Data safety**, based only on what's actually in
this codebase (see `mobile/build.gradle` for the Firebase dependencies,
`TimberCrashlytics.kt` / `CrashlyticsExceptionWearHandler.kt` for how crash
data flows, and `NotificationService.kt` / `ActiveMediaSessionProvider.kt`
for what the notification-access permission is actually used for).

Play Console's exact question wording and category list changes over time, so
double-check the precise checkboxes against the current form and Firebase's
[Android disclosure guide](https://firebase.google.com/docs/android/play-data-disclosure)
before submitting.

The phone app includes Firebase Crashlytics, Firebase Analytics, Firebase
Cloud Messaging, Firebase Authentication, and Cloud Firestore. Authentication
and Firestore are used only by optional, explicit Community-theme actions:
after a person chooses **Sign in and submit**, or taps **Like** (which signs in
anonymously, with no account and no prompt) and needs to
authenticate, Firebase Authentication processes the federated Google credential
(which can include the account email) and issues a Firebase Auth UID. Firestore
stores that UID — not the Google profile name or email — as ownership of one
immutable pending theme record and as the private path component of that
person's one-per-theme reaction. A submission also stores the author-selected
public pseudonym and theme name, complete typed theme profile JSON, fixed-sample
review preview, client version, and timestamps. If a moderator approves it and
the trusted publisher publishes it, the profile JSON, public theme name, and
pseudonym are committed publicly to GitHub/Pages; the Firebase UID and Google
name/email are not. A like document contains only a schema version and server
timestamp; voter lists are not readable by clients. The trusted publisher
eventually aggregates private likes into the static public catalogue, without
publishing voter identities. See `docs/privacy-policy.md#community-themes` for
the retention and manual takedown-request limits. A separate private UID-owned
Firestore quota record stores a submission count, most recent submission ID,
and a window timestamp solely to enforce at most ten submissions in a
rolling 24-hour window.

The app does not log custom Analytics events, but the Analytics SDK still
collects its standard automatic app/session events. Cloud Messaging is
topic-based only (see `AnnouncementNotifications.kt` /
`AnnouncementMessagingService.kt`) - there is no server of ours and no
per-user targeting, registration, or token storage. The announcements a phone
receives are kept on that phone only (`AnnouncementStore.kt`). Firebase In-App
Messaging (`InAppMessages.kt`) shows the developer's in-app messages and follows
the same switch: while it is on, the SDK asks Google for the current campaigns
and reports when one is shown, tapped or closed; while it is off, it does
neither. Separately, an
off-by-default setting (`streaming_shortcut_artwork`, see
`ShortcutArtworkFetcher.kt`) sends a saved shortcut's public share link
directly to that streaming service's own oEmbed endpoint (Spotify, YouTube,
SoundCloud, Deezer) to fetch a cover thumbnail and the item's title (the same
request also runs once per tap of "Get name from link" while the setting is
off) - no Firebase/Google involvement in that request. With the same setting on, the fixed public cover image of Spotify's Liked Songs is downloaded once from Spotify's image server when the collection is in use - a request for an image that is the same for every account, carrying no user data (YouTube Music's Liked Music cover ships inside the app and needs no request). The same setting (or a tap on "See songs" on the watch while it is off) also lists the songs of a saved YouTube playlist or album for the watch's shortcut screen, through Google's YouTube Data API (`playlistItems.list`, see `ShortcutTracksResponder.kt`): only the playlist id from the saved link is sent, with the app's API key and its package name and signing-certificate fingerprint; private playlists and Liked Music are never asked about. An on-by-default setting (`online_artwork_enabled`, see `OnlineArtworkFetcher.kt` and `YouTubeThumbnailFetcher.kt`) looks up a cover for a track whose player published none at all - a YouTube video or live stream, for instance - by sending its channel (or artist) name and title first to Google's YouTube Data API (`www.googleapis.com/youtube/v3/search`, with the app's API key and the app's package name and signing-certificate fingerprint) and, when nothing matches, to Deezer's public search; the face's own **Artist picture** and **Looked up online** album-art sources send the artist (and track) name to Deezer, only when the user picks them. No account and no Svartifoss identifier is attached to any of these, and Google and Deezer see the phone's IP address as in any web request. An on-by-default setting (`lyrics_enabled`, see
`LyricsFetcher.kt`) sends the playing track's name, artist and length to
LRCLIB when - and only when - the user opens the watch's lyrics screen or
selects the lyric-following Verse watch face; again
no Firebase/Google involvement, no account and no identifier.

---

## Does your app collect or share any of the required user data types?

**Yes** — because of Firebase Crashlytics (crash reporting), the standard
automatic collection performed by Firebase Analytics, the queue-cover fetch
(on by default, one switch to disable), the cover lookup for a track with no
cover at all (Google's YouTube Data API, then Deezer; on by default, one switch
to disable), the lyrics lookup (on by default, one
switch, and never fired unless the user opens the lyrics screen), the optional
shortcut-artwork fetch to the streaming service's own oEmbed endpoint, and the
explicit Community-theme submission or Like flow — and only the submission flow
involves a Google account. Everything else the app touches
(media metadata, button configs, search history, playlist shortcuts) stays
on-device or goes only to the user's own paired watch over the local Wearable
Data Layer connection — never to a server you operate.

## Data types to report

| Category | Type | Collected? | Shared? | Purpose | Notes |
|---|---|---|---|---|---|
| App info and performance | Crash logs | Yes | With Google (Firebase Crashlytics) | Crash/bug reporting | Stack traces + short diagnostic log lines the app already writes while running. These occasionally include the name of the track/app that was playing at crash time. |
| App info and performance | Diagnostics | Yes | With Google (Firebase Crashlytics) | Crash/bug reporting | Device model, OS version, standard crash-context data. |
| Device or other IDs | Device or other IDs | Yes | With Google (Firebase Crashlytics) | Crash correlation | The Firebase installation ID used internally by Crashlytics to group crash reports and compute the crash-free-users rate. Svartifoss does not add the optional Firebase Auth UID to Crashlytics reports. |
| App activity | App interactions | Yes | With Google (Firebase Analytics; Firestore only after an explicit Community-theme Like) | Analytics / app functionality | Automatically collected app lifecycle, screen-view and session events; Svartifoss does not add custom Analytics events. A Like stores only that device's private reaction and server timestamp under an anonymous Firebase Auth ID; no voter list or live public counter is collected by the app. |
| Location | Approximate location | Yes | With Google (Firebase Analytics) | Analytics | Coarse location derived by Google from a masked IP address; Svartifoss never requests GPS location. |
| Device or other IDs | Device or other IDs | Yes | With Google (Firebase Analytics) | Analytics | Per-installation app-instance ID and SDK-supported device identifiers used to compute usage metrics. No Svartifoss account or user ID is attached. |
| Device or other IDs | Device or other IDs | Yes | With Google (Firebase Cloud Messaging) | Push notification delivery | The install's FCM registration token, held by Google's messaging infrastructure to route messages to a shared topic. Svartifoss never receives, stores, or sees this token itself - there is no server of ours to receive it. |
| Device or other IDs | Device or other IDs | Yes, unless the user turns announcements off | With Google (Firebase In-App Messaging) | Developer communications | The Firebase installation ID that goes with each request for the current campaigns, along with the app ID and version, Android version, language, time zone and the campaigns already seen. Same type as the rows above, so it adds no new category to the form. |
| App activity | App interactions | Yes, unless the user turns announcements off | With Google (Firebase In-App Messaging) | Developer communications / analytics | Impressions, taps and dismissals of an in-app message, which the console shows as totals per campaign. Same type as the Firebase Analytics row, so it adds no new category; check that the declared purposes for App interactions and Device IDs include "Developer communications". |
| Personal info | User IDs | Only if the user explicitly submits a Community theme or taps Like | With Google (Firebase Authentication and Firestore) | App functionality / moderation | Firebase Auth UID. Google Sign-In is not opened while browsing or liking; after the user taps **Sign in and submit**, the Google-backed UID is stored as `ownerUid` for the pending record and its private rate-limit record. A Like uses an **anonymous** Firebase Auth UID, created silently and tied to no account, only for that device's private per-theme reaction. Neither is public or copied to GitHub Pages. |
| Personal info | Email address | Only if the user explicitly submits a Community theme | With Google (Firebase Authentication) | Authentication / account management | A federated Google identity response can contain the account email for Firebase Authentication. Liking never reaches this path, because it uses an anonymous account. The app does not write that email to Firestore or publish it. |
| Personal info | Name | Only if the user explicitly submits a Community theme | With Google (Firestore); public via GitHub Pages only if approved | App functionality / moderation | The author-selected pseudonym is stored with the pending submission. It may become public with the approved theme. The Google account name is not written into the submission or published. |
| App activity | Other user-generated content | Only if the user explicitly submits a Community theme | With Google (Firestore); public via GitHub Pages only if approved | App functionality / moderation | Public theme name; complete typed theme-profile JSON; fixed-sample WebP review preview; base face/revision; client version; and timestamps. The preview contains no current playback, album art, or media metadata. A submission may also carry one author-attached photograph, reported separately as Photos below. |
| Photos and videos | Photos | Only if the user explicitly attaches one to a Community theme submission | With Google (Firestore); public via GitHub Pages only if approved | App functionality / moderation | **Optional and off unless the author acts.** One image the author picks from the system photo picker on the submission screen, intended as a screenshot of their own watch. It is cropped square, resized to at most 450x450 and re-encoded as WebP on the device — which strips any camera/location metadata — before being stored with the pending record for moderation and, if approved, committed to the public repository. The app never opens the camera, never enumerates the gallery, and never captures the watch's screen; it receives only the single file handed to it by the picker, which needs no storage permission. |
| App activity | Other user-generated content | Only if the user enables it | With the streaming service (Spotify/YouTube/SoundCloud/Deezer) | Fetching a cover thumbnail and name for a saved shortcut | Off by default ("Fetch shortcut names and artwork online"); the "Get name from link" button makes the same single request on demand. Only the already-public share link the user saved is sent, directly to that service's own oEmbed endpoint - no account, API key, or Svartifoss/Google identifier is attached. |
| App activity | Other user-generated content | Only if the user enables it, or taps "See songs" on the watch | With Google (YouTube Data API, `www.googleapis.com`) | Listing the songs of a saved YouTube playlist or album on the watch's shortcut screen | Same switch as the row above ("Fetch shortcut names and artwork online", off by default); with it off, the watch's "See songs" row makes the same request on demand (see `ShortcutTracksResponder.kt`). Only the playlist id from the link the user saved is sent to `playlistItems.list`, with the app's API key (included in the build, or the user's own) and the app's package name and signing-certificate fingerprint. No account, no Svartifoss/Google identifier is attached; Google sees the IP address as for any web request. Private playlists and Liked Music are never asked about. The answer is cached on the phone for at most 28 days and never backed up. |
| App activity | Other user-generated content | Yes, unless the user turns it off | With whatever host the playing music app published | Downloading a cover for a playback-queue entry | **On by default** ("Fetch queue covers online", see `QueueArtworkResolver.kt`) - a streaming app's queue exposes no other cover source, so off meant permanently blank rows. Only the cover URL the music app itself put on the queue entry is requested, and only for entries currently being shown on the watch - no account, API key, or Svartifoss/Google identifier is attached. A single switch (Settings → Apps, or Watch face → Panels) disables it. |
| App activity | Other user-generated content | Yes, unless the user turns it off | With LRCLIB (lrclib.net) | Looking up the lyrics for the playing track | **On by default** ("Look up lyrics online", see `LyricsFetcher.kt`), but nothing is ever sent unless the user opens the watch's lyrics screen or selects the Verse watch face - no background lookups on any other face. Only the track name, artist name and track length are sent; LRCLIB matches on exactly those and needs no account or API key, so no account, API key, or Svartifoss/Google identifier is attached. Results are held in memory only and never written to disk. |
| App activity | Other user-generated content | Yes, unless the user turns it off | With Google (YouTube Data API, `www.googleapis.com`) | Finding the thumbnail of a video whose player published no cover | **On by default** ("Online artwork", see `YouTubeThumbnailFetcher.kt`), and only for a track whose app published no cover at all (a YouTube video or live stream). The channel (or artist) name and the title are sent as a search query, reduced to plain letters and digits, with the app's API key (included in the build, or the user's own under "YouTube Data API key") and the app's package name and signing-certificate fingerprint, which Google uses to check the key. No account, no Svartifoss/Google identifier and no record of which app was playing is attached; Google sees the IP address as for any web request. The thumbnail is cached on the phone for at most 28 days. The privacy policy names YouTube API Services and links the YouTube Terms of Service and the Google Privacy Policy. |
| App activity | Other user-generated content | Yes, for the cover of a track with no cover (unless the user turns it off); only if the user picks them, for the two face sources | With Deezer (deezer.com) | Looking up an artist picture or an album cover | **On by default** for a track whose app published no cover at all, after the YouTube step finds nothing ("Online artwork", see `OnlineArtworkFetcher.kt`); the **Artist picture** and **Looked up online** album-art sources only when the user selects them. Only the artist (or channel) name and, for a cover, the track name are sent to Deezer's public search, which needs no account or API key; no account, API key or Svartifoss/Google identifier is attached. Results are cached on the phone (a "no match" for a week). |
| App activity | Other user-generated content | Yes, only if the user turns it on | With MusicBrainz (musicbrainz.org) | Filling in track details the playing app did not publish (ISRC, label, release date) | **Off by default** ("Look up track details online", see `MusicBrainzMetadata.kt`). Nothing is sent unless the user both enables it and selects the Metadata watch face. Only the track name and artist name are sent; MusicBrainz needs no account or API key, so no account, API key or Svartifoss/Google identifier is attached. Results are held in memory only and never written to disk. |

**Except for the User IDs, Email address, Name, and Photos rows above,
everything else in Play's standard list — Financial info, Health and fitness,
Messages, Videos, Audio files, Files and docs, Calendar, Contacts, Web browsing
— is NOT collected.**

A few of these deserve a specific note since the app touches adjacent
permissions:

- **Messages / notifications**: the app requests notification access for media-session metadata and, from the notifications of media players only, the cover with its title and artist, the action labels/icons and the app's small icon. Those travel only to the paired watch and are not developer collection, so this should **not** be marked as "Messages" data collection.
- **Photos**: two distinct things, and only one of them is collection.
  Saving the current album art to the device's photo gallery is a local write
  the user initiates and the file never leaves the device — that alone would
  not be collection. But the Community-theme submission screen also lets an
  author **attach one picture** from the system photo picker, which is uploaded
  and, once approved, published. Because of that second path, "Photos and
  videos" **is** marked as collected and shared, conditionally, per the table
  row above. It is not marked as required: attaching nothing is the ordinary
  case and no feature depends on it.
- **Audio files / Music**: the app requests `READ_MEDIA_AUDIO` (Android 13+)
  purely to decode album covers that a local music player referenced from the
  device's own media library for the queue entries currently shown on the
  watch. It never reads audio content, never enumerates the library, and
  nothing leaves the device, so this should **not** be marked as "Audio
  files" data collection. The permission is requested in context from
  Settings → Apps and the queue works without it.
- **Search history / playlist shortcuts / recently-played tracks**: stored
  only in the app's private local storage. Not collected by the developer,
  so not reportable here either.
- **Financial info / purchases (Play build only)**: the Play build sells an optional tip through Google Play Billing (`support/TipJar.kt`, see `docs/play-tips.md`). Google Play handles the payment end to end; the app never receives a payment method, card or name, and is handed only a purchase token and an order ID, which stay on the phone, are used only to consume the purchase, and are not transmitted anywhere by the app. So "Purchase history" and "User payment info" should stay **not collected** - re-check that against the live form, since Play's wording for data processed by Play itself changes. The tip unlocks nothing; the store listing will show "Offers in-app purchases" once the bundle carries the Billing permission. The GitHub build has no billing code at all.
- **In-app review card (Play build only)**: the Play build can raise Google Play's own in-app review card (`review/ReviewPrompt.kt`, `play` flavor only). The stars and the optional comment are typed into Play's card, not into the app, and Play posts them to the Store listing; Google's own data-safety table for the library lists the rating and the free text as used to post the review, public on the listing (private to the developer on a closed test track), encrypted, and deletable by the user from their Google account. The app is never handed the rating or the text, is not told whether the card was shown, and sends nothing anywhere: all it keeps is a few counters in a private file (days it was opened on, asks made, when it last asked). So the draft assumes nothing is **collected by the app** for the form's purposes - re-check that against the live form, because Google states that the developer alone answers for it and the wording for data handled by Play itself changes. The GitHub build has no review code at all.

## Standard follow-up questions

| Question | Answer |
|---|---|
| Is all data encrypted in transit? | Yes — Firebase SDKs and GitHub Pages use HTTPS for these network transfers. |
| Do you provide a way for users to request data deletion? | Yes, by email to the address in `docs/privacy-policy.md#contact` for a pending-theme takedown, removal of a current public listing, or help identifying a record. Requests are manual. There is no in-app self-service deletion and no promise to erase prior Git commits, forks, caches, or third-party copies; Firebase Auth account deletion is not implemented by the app. |
| Is data collection required or optional? | Community-theme Auth/Firestore data is optional and collected only after the user explicitly chooses **Sign in and submit** or taps **Like** (the latter under an anonymous account); it is not needed for playback, browsing, searching, filtering, or sorting. Crashlytics is optional: "Send crash reports" is enabled by default but can be disabled in-app. Crashlytics automatic upload remains off; queued reports are sent manually only after the app reads this choice. Cloud Messaging is likewise optional: "Announcement notifications" is enabled by default and, when disabled, unsubscribes the install from the shared topic and stops Firebase In-App Messaging, which follows the same switch. Firebase Analytics automatic collection is not currently exposed as a user setting. None of these gate a core app feature. |
| Do you use the data for advertising or sell it? | No. No ads SDK is present, and nothing is sold. |
