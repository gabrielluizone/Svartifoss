# Privacy Policy for Svartifoss

**Last updated: 31-12-2026**

Svartifoss ("the app", "we", "our") is a Wear OS companion app that lets a
paired watch control music playback on your phone. This policy explains what
information the app accesses, what it stores, and what — if anything — leaves
your device.

The short version: **Svartifoss does not require an account for playback,
watch control, or Community-theme browsing; does not operate its own backend
server; and does not sell or share your data with advertisers.** The phone and
watch talk to each other directly over your local Bluetooth/Wi-Fi connection.
Optional update checks and the opt-in Community themes gallery contact GitHub
Pages. If you explicitly submit one of your themes, Google Firebase
Authentication processes the Google credential needed for that action; your
Google account name and email are not published. Liking a published theme,
installing one, and reporting one need no Google account at all — they use a
silent, anonymous Firebase identity — and Google Cloud Firestore keeps the
corresponding private record in each case. The phone app also includes
Google Firebase Crashlytics and
Analytics for diagnostics, plus Firebase Cloud Messaging and Firebase In-App
Messaging for occasional developer announcements. Crash reporting and announcement notifications are
both enabled by default and can each be disabled at any time — see [Crash
reports](#crash-reports) and [Announcement
notifications](#announcement-notifications) below. A separate,
**off-by-default** setting can also fetch cover art for your saved playlist
shortcuts directly from the streaming service — see [Streaming shortcut
artwork](#streaming-shortcut-artwork-optional) below. When a track has no cover at all
(a YouTube video, for instance) the phone can also look one up, first in YouTube's Data API
(a Google service) and then in Deezer, and it can look up lyrics in LRCLIB — see [Artwork looked up
online](#artwork-looked-up-online) and [Song lyrics](#song-lyrics) below.
The Google Play build also lets you leave an optional tip, paid entirely through Google Play Billing and unlocking nothing — see [Tips in the Play Store build](#tips-in-the-play-store-build) below.
It may also, now and then, ask you to rate the app with Google Play's own review card — see [Rating prompt in the Play Store build](#rating-prompt-in-the-play-store-build) below.

## What the app needs access to, and why

### Notification access / media session (Android's "Notification access" permission)

Svartifoss requests **notification access** so it can read which app is
currently playing music and its media-session metadata (track title, artist,
album art, playback position, shuffle/repeat state).

From the notifications of media players, and from no others, it also reads:

- **the cover, with the title and the artist shown beside it**, for players that put their cover only there. The title and the artist are compared with the track that is playing, so that one song never shows the cover of another;
- **the labels and icons of the player's buttons**, so that the watch and the queue window can show the same controls. Your phone and your watch keep these icons in their cache, so that the buttons look right as soon as you open the watch app. They are in no backup, and clearing the app's cache removes them. The action behind each button stays on the phone and runs only when you tap that button;
- **the app's small icon**, which the phone keeps so that your lists and shortcuts can show it.

The covers, labels and icons are sent only to your paired watch.

This permission is **not** used to read the content of your messages, emails,
or unrelated notifications. Svartifoss does not store, transmit to a server or
log such content.

### Phone ⟷ watch communication

All communication between the phone app and the watch app happens over the
Wearable Data Layer API — a local, direct connection between your own two
paired devices (via Bluetooth or local Wi-Fi). This does not go through any
server we operate, and does not require an internet connection or a Google
account beyond what your device already needs to have its watch paired at
all.

### Other permissions

| Permission                                                   | What it's for                                                                                                                                                                                  |
| ------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Foreground service / "Post notifications"                    | Keeps the phone↔watch connection alive while music plays, shown as a persistent notification (required by Android for background media apps). Also required to show the optional developer announcement notifications described below.                                                 |
| Photos                                                       | Only used if you explicitly choose to save the current album art to your device's photo gallery. Nothing is saved unless you tap that option. Separately, if you set Album art source to **Picture from my gallery** or **Random from a folder**, the app reads the one image or folder you pick through Android's own file picker — it receives access to nothing else, and those pictures stay between your phone and your watch.                                                  |
| Vibrate                                                      | Haptic feedback on the watch when you press a button, if you enable that setting.                                                                                                              |
| Run Tasker tasks                                             | Only relevant if you have the separate Tasker app installed and choose to bind a Tasker task to a button. Svartifoss does not read Tasker's data — it only triggers a task you've configured. |
| Music and audio (Android 13+) / Storage (older versions)     | Only used to read album covers for entries in the playback queue, when the music app publishes them as references into your music library rather than as images. Requested from Settings → Apps, never at startup, and only ever read locally — nothing is uploaded. Decline it and the queue simply shows blank thumbnails. On very old Android versions the same legacy Storage permission also covers saving the current album art to your gallery, which only happens if you tap that option. |
| Internet                                                     | Used for optional update checks, the opt-in Community themes gallery, and — only after you explicitly choose to submit a theme (Google Sign-In/Firebase Authentication) or to like, install or report one (a silent anonymous Firebase identity) — Firebase Authentication and Firestore. It is also used for the Firebase diagnostics described below, looking up song lyrics when you open the lyrics screen on the watch, and — only if you turn them on — fetching public shortcut artwork and link details from the streaming service, listing the songs of a saved YouTube playlist (also when you tap **See songs** on the watch) and downloading queue covers that the music app published as links. Core playback mirroring and control work locally between your two devices.                         |

## What's stored locally on your phone

The following normally stays only in the app's private storage on your phone.
An exception is a theme you expressly submit to the Community-themes moderation
queue, described below.

- Your button/gesture configuration (what each button, tap zone, or gesture
  does).
- Your search history and playlist shortcuts, if you use those features.
- A short local history of recently played tracks, used as a fallback when an
  app doesn't expose a real playback queue. The newest five (title and artist
  only) are also sent to your paired watch for the Recently played Tile; they
  never leave your two devices.
- Your private theme library and other app preferences (theme, colors,
  timeouts, etc.). A profile leaves the device only if you select it for an
  explicit Community-theme submission.
- A copy of any font file you import (Watch tab → Text → My own font) and, if you set Album art source to one of the two options that use your own pictures, the reference to the image or folder you picked. The font is copied into the app's private storage so it keeps working if you move or delete the original; the pictures are read from where they already are. Both are sent to your paired watch so it can render them, and neither leaves your two devices — a theme that uses them cannot be submitted to the Community themes gallery, and the app refuses such a submission rather than sharing the file.
- A YouTube Data API key, only if you paste your own under Settings → Apps → Music apps & services. It stays in the app's private storage: it is never sent to the watch and never included in a settings backup.
- A disposable cache of the public Community themes catalogue, theme files and author screenshots after you open that gallery. It contains only the public JSON served from this project's GitHub Pages site, is not included in configuration backups, and can be cleared with Android's app-cache controls.

Uninstalling the app removes all of this data. If you use the app's
Export Config feature, that file is saved wherever you choose to save it
(e.g. your own device storage or cloud drive) — that's your copy, under your
control, and we never see it.

## Crash reports

Svartifoss uses **Firebase Crashlytics** (a Google service) to receive crash
reports when the app misbehaves, so we can find and fix bugs. A crash report
can include: a stack trace, the Android version and device model, and short
diagnostic log lines the app already writes internally while running — these
log lines occasionally include the name of the track or app that was playing
at the time, since that's part of normal app operation, but never your
personal messages, contacts, or notification content from other apps.

Crash reporting is **enabled by default**. You can disable it under
**Settings → Data & support → Privacy → Send crash reports**. Disabling the
setting stops Svartifoss from adding custom Crashlytics logs or non-fatal
reports and deletes reports still queued on the device without sending them.
Automatic Crashlytics upload remains disabled at all times; when this setting
is enabled, Svartifoss explicitly sends finalized reports only after reading
your choice at startup. It cannot recall a report that had already been
uploaded before you opted out.

This sends data to Google's Firebase infrastructure, governed by
[Google's Privacy Policy](https://policies.google.com/privacy) and
[Firebase's data processing terms](https://firebase.google.com/support/privacy).
We do not have access to unrelated data Google may hold through its other
services.

## Announcement notifications

Svartifoss uses **Firebase Cloud Messaging** (a Google service) to let the
developer send occasional push notifications — for example, about a new
release or an important notice. There is no Svartifoss account and no server
of ours involved: every installation subscribes to a single shared FCM topic,
and a notification sent to that topic reaches every subscribed device. We do
not receive or hold a list of users, devices, or install identifiers through
this feature — Google's Firebase infrastructure routes the message to
subscribed devices without exposing that list to us.

A notification may include a title, a short message, and an optional link
that opens when you tap it (for example, to a release page). Svartifoss does
not use this channel for advertising, and does not send anything through it
based on your listening activity, location, or any other on-device data —
whatever gets sent is written by the developer at the time it's sent.

The phone app keeps the announcements it receives, up to the latest 50, so you
can read them again behind the bell at the top of the app. That list, and which
ones you have already seen, stay on the phone: they are not sent to us, to the
watch or into a settings export, and they go away when you uninstall the app or
clear its data. If an announcement has a picture, the phone downloads it from
the address the developer gave it.

Some messages appear inside the app instead of in your notifications. They come
through **Firebase In-App Messaging** (also a Google service). To know whether
there is one for you, the app asks Google for the current messages, and that
request carries an identifier of this installation, the version of the app and
of Android, your language, your time zone and which messages you have already
seen. When one is shown, tapped or closed, the app reports that to Google, and
we see only the totals.

Announcement notifications are **enabled by default**. You can disable them
under **Settings → Data & support → Privacy → Announcement notifications**.
Disabling unsubscribes this installation from the topic, stops the app from
asking for in-app messages, and an announcement that still arrives is neither
shown nor kept. Android's own notification permission still applies on top of
this setting.

This uses Google's Firebase infrastructure, governed by
[Google's Privacy Policy](https://policies.google.com/privacy) and
[Firebase's data processing terms](https://firebase.google.com/support/privacy).

## Community themes

### Browsing and installing

Opening **Community themes** from the Watch themes screen requests a public
catalogue and, as needed for a preview or installation, public theme JSON files
from this project's [GitHub Pages](https://gabrielluizone.github.io/Svartifoss/)
site. Nothing is requested until you open that screen. Searching, filtering by
base layout, and ordering by newest or most liked happen locally over that
downloaded public catalogue. Browsing does not start Google Sign-In or write to
Firebase, and does not send your playback, library, saved themes, account
details, or a device identifier. The request identifies the app only with a
generic Svartifoss user-agent, while GitHub necessarily receives ordinary
web-request information such as your IP address under its own privacy terms.

A card opens a detail page before a theme is added to **My themes**. Gallery
cards remain synthetic, and the detail page renders its Player, always-on
display, Volume, Progress, Quick panel, and Queue previews locally from the
profile with sample labels, timing, and queue data. The detail preview may show
only the current album cover already held in memory on your phone. It does not
use the current title, artist, playback position, queue, or other live media
metadata; the cover is never uploaded or transmitted.

**Svartifoss never captures anything from your watch.** It does not request,
take, or trigger a screenshot on the watch, and the watch never sends the app a
picture of its own screen.

Some themes carry **one photograph published by their author**: a screenshot
that author took on their own watch and chose to attach when submitting. Where
one exists, the detail page's Player shows it instead of the generated preview,
labelled as the author's watch, with a control to switch back to the generated
one. That control is remembered, and turning it off stops the app requesting
these images at all rather than merely hiding them. The image is a public file
served from the same GitHub Pages site as the rest of the catalogue, requested
only when you open a detail page for a theme that has one, and cached in the
app's disposable cache. The downloaded catalogue, profile and image files are
public content and are not part of a configuration backup.

### Likes

Liking a published Community theme is optional and starts only when you tap its
**Like** button. **It never asks you to sign in.** If this device has no
Firebase identity yet, that explicit tap silently creates an anonymous one,
which is not linked to a Google account, a name, or an email address. The
separate **Liked** filter works the same way and reads only that identity's
reactions for IDs already in the downloaded public catalogue. Opening a detail
page may read only your own reaction for that theme, so the button can show its
current state. Browsing, searching, filtering by base layout and sorting read
nothing from Firebase at all.

Because that identity lives only in this app's local Firebase state, clearing
the app's data produces a new one. A reaction left under the old identity stays
counted and can no longer be removed from this device. The count is a rough
popularity signal rather than an audited ballot, and it is stated that way
rather than implying a precision the design does not have.

Each like is a private per-account document at
`communityThemeLikes/<theme ID>/voters/<Firebase Auth UID>`. It contains only a
schema version and a Firestore server timestamp; it does not contain your
Google name or email. Firestore rules permit you to create, read, or delete
only your own reaction. They do not permit any client to list voters, read
another person's reaction, update a reaction, or write a public count.

The **Liked** filter does not list a voter collection or discover theme IDs
through Firebase. It checks only the current Firebase Auth UID's document at
the known private-reaction path for each ID already public in the downloaded
catalogue.

The public catalogue shows only a trusted aggregate count. The GitHub publisher
counts the private reactions and later writes the total into the static
catalogue, so a like or unlike can take until the next publication that
rewrites it — and at most about a week — to appear there or affect the **most
liked** ordering. Your own reaction is shown immediately on your own device.
The public count never identifies who reacted.

### Download counts

Each gallery card and detail page shows how many people have installed the
theme. Because the catalogue is a static file served from GitHub Pages, nothing
on the serving side ever observes a download — refreshing the catalogue, or
fetching a profile to preview it, is not counted and could not be told apart
from browsing.

What is counted is the moment an install actually succeeds on a phone. Adding a
theme to **My themes** from the gallery writes one private document at
`communityThemeInstalls/<theme ID>/installers/<Firebase Auth UID>`, containing
only a schema version and a Firestore server timestamp — no Google name, no
email, no device identifier, and nothing about the phone or its music. It uses
the same silent anonymous identity described under [Likes](#likes) and never
asks you to sign in. Firestore rules permit you to create only your own
document; no client can list installers, read another person's document, change
one, or write a public count. If the write fails for any reason the install
still succeeds — nothing about your theme depends on it.

Unlike a like, an install record cannot be removed by the app and removing the
theme from **My themes** does not decrement the number: it records that a
download happened, not that a theme is still installed. As with likes, the
public total is aggregated by the trusted GitHub publisher and can take until
its next run — at most about a week — to move. Deleting your community account
removes your own install records; see [Deleting your community
account](#deleting-your-community-account).

### Reporting a theme

Every published theme's detail page has a **Report theme** control. Reporting
also needs no Google account: it uses the same silent anonymous identity as a
like, because asking someone to identify themselves before they can flag
offensive content puts the cost on the wrong person.

A report is one private document at
`communityThemeReports/<theme ID>/themeReporters/<Firebase Auth UID>`
containing a schema version, a Firestore server timestamp, a reason chosen from
a fixed list, and — only if you type one — a short note of at most 300
characters. Nothing else about you, your phone, or your music is included.

Reports are **not public**. No count is ever published in the catalogue, no
client can read another person's report, and the author of the reported theme
can never read reports about it or learn who filed one. Only the project's
moderators can read the queue. A report cannot be edited or withdrawn once
sent, and only one is kept per identity per theme.

Moderators act on a report by leaving the theme in place, correcting its public
name, or withdrawing it from the gallery — the same actions available for any
listing. When a theme is withdrawn, the reports about it are deleted along with
it: once the listing is gone, the only thing they still record is who
complained about what. Deleting your community account also removes any reports
you filed.

### Submitting a theme

Submitting is separate from browsing. You can explicitly connect Google first
under **Settings → General → Community themes → Community account**, or
choose **Submit to community** for a private, user-owned saved theme and tap
**Sign in and submit**. Firebase keeps that connection on this device, so later
submissions reuse it without showing the account picker again. Before sending a
theme, the app creates and checks a fresh public profile locally. The current
preflight requires at least **12** setting values to differ from the selected
base face; this is an eligibility filter, not a promise that the theme will be
approved.

At that explicit point, Firebase Authentication processes the Google
credential and account information needed to authenticate you, then issues a
Firebase Auth UID. Svartifoss stores that UID — rather than your Google account
name or email — in the Firestore submission document as the ownership
identifier (`ownerUid`). It does not show your Google account name or email to
gallery visitors or publish them. Instead, you choose the public theme name and
either an author pseudonym or the public credit **Anonymous** yourself.

Firestore receives one immutable **pending** submission record. Its submitted
content includes the fresh public theme ID; the complete typed profile JSON and
its settings digest; the public theme name and selected public author credit; the base face,
revision, client version, and Firestore server timestamp. It also includes a
fixed-sample 200×200 WebP review preview rendered from Svartifoss's built-in
sample track, not your current playback, album art, or media metadata. A
configured moderator can later add only an approval or rejection decision,
their reviewer UID, and a server timestamp; neither the author nor a moderator
can edit the submitted theme content through the app.

#### Attaching a photograph of your watch (optional)

The submission screen lets you attach **one** image, of the Player screen, from
your phone's photo picker. It is entirely optional: attaching nothing is the
normal case, and a theme submitted without one shows only the generated preview.
Svartifoss does not take the picture — you choose an existing image, and the
app never reads your gallery beyond the single file you hand it through the
system picker, which needs no storage permission.

What you attach is published, and the submission screen says so before the
picker opens. The image is cropped to a square, resized to at most 450×450 and
re-encoded as WebP on your phone; re-encoding removes any camera or location
metadata the original file carried. It is then stored in Firestore alongside the
submission, shown to a moderator, and — if approved — committed to this
project's public Git repository and served from GitHub Pages. **Everything
visible in it becomes public permanently**, including the album cover, track
name, artist and clock time that happen to be on the watch screen, and it
remains in the repository's history even if the theme is later removed. A
moderator may approve a theme and refuse its photograph, in which case only the
theme is published.

Firestore also keeps a separate private quota record tied to your Firebase Auth
UID. It records the submission count, most recent submission ID, and the
timestamp needed to enforce at most **ten** Community-theme submissions in a
24-hour period. It is not public.

Google processes Authentication and Firestore data under
[Google's Privacy Policy](https://policies.google.com/privacy) and
[Firebase's data processing terms](https://firebase.google.com/support/privacy).

### Moderation and publication

The pending record is private to its owner and configured moderators. Approval
does not make a theme public immediately. When an approved submission is
published, the trusted publisher validates it again and commits the public
profile JSON, public theme name, selected public author credit, and any approved
author photograph to this project's Git
repository; GitHub Pages then serves those public files in the catalogue. The
Firebase Auth UID and Google account name/email are not copied to the public
repository or catalogue.

Version 4.0 does not implement comments or theme-update submissions.

**My submissions** (Community account → See my submissions, or the history
button in the community gallery) reads back the submissions this account has
sent, with the status of each: waiting for review, approved, published,
rejected, or being removed. For a published theme it also shows the public like
count already in the downloaded catalogue; no per-theme figure is requested
from Firebase.

From that screen you can **remove any of your own themes** without deleting
your account. It is a request rather than an instant delete, for the same
reason account deletion is: the catalogue is a set of files in this project's
Git repository, so the trusted publisher removes the file, the catalogue entry
and the theme's likes on its next run, normally within about a day, and then
deletes the submission record. Anyone who already installed the theme keeps
their own local copy. It reads only records whose
owner is your own Firebase Auth UID; Firestore rules refuse anyone else's. It
deliberately does not show who reviewed a submission — the reviewer's identity
is kept in a separate moderator-only record precisely so that showing you your
own outcomes never reveals it.

### Deleting your community account

**Settings → General → Community themes → Community account → Delete
account** deletes the account itself. Before it is submitted, the app asks the
one question it cannot answer for you — what should happen to the themes you
have already published:

- **Keep my published themes.** They stay in the public catalogue under the
  author credit they were published with, and the record linking them to your
  account is stripped of your Firebase Auth UID.
- **Delete my published themes too.** Their public profile files and catalogue
  entries are removed from this project's Git repository on the next publication
  run, together with every like recorded against them.

Under either choice, the deletion removes your Firebase Authentication
identity, your private submission-quota record, every private like document
created by that account, and any submission of yours that is not public — a
theme still waiting for review, or one that was rejected, is deleted in both
cases, because there is nothing published to keep.

The request is carried out by the same trusted publisher that publishes themes,
on its next scheduled run, normally within about a day. The app records only
your decision; it never deletes the public catalogue or the identity by itself,
because doing only the half an app can reach would destroy the account while
leaving its published content behind. For the same reason the request cannot be
edited or withdrawn from the app once confirmed, and the screen says so before
asking.

An account that exists only for likes, installs or reports — the silent
anonymous one described above — can be deleted the same way. It owns no themes,
so it is not asked the question; its identity and its private like, install and
report documents are all removed.

Two limits are worth stating plainly. Removing a public listing cannot erase
information already committed to Git history or copied into forks, clones,
caches, or third-party archives, and anyone who already installed one of your
themes keeps their own local copy on their own phone. **Remove from this
device**, listed beside it, is a different action: it only signs out locally and
deletes nothing. Uninstalling the app also removes local data but does not
retract a submission or a private reaction already stored in Firestore.

You can remove a single reaction at any time by tapping **Unlike** on that
theme's detail page, for as long as the app still holds the identifier that
created it. Install and report records cannot be removed individually; deleting
the community account removes them all. For a takedown request about someone else's theme, or help
identifying a community-theme record, email the address in [Contact](#contact);
those requests are handled manually.

## Streaming shortcut artwork (optional)

If you save a playlist/track shortcut and turn on **Fetch shortcut names and
artwork online** (Settings → Apps → Music apps & services — **off by
default**), Svartifoss sends that shortcut's public share link to the
corresponding streaming service's own public **oEmbed** endpoint (Spotify,
YouTube, SoundCloud, or Deezer). The answer carries the item's public title,
cover thumbnail and, where the service publishes it, its creator. If the
preview does not provide a creator or description, Svartifoss also reads the
standard Open Graph or JSON-LD metadata from that same public share page; it
does not log in, use cookies, render the service's private app UI, or call an
undocumented player endpoint. Those public details appear on the shortcut's
watch screen. The title fills in the shortcut's name when you add a link to
the Actions menu, and the thumbnail is shown on the phone, the watch menu,
and any button you assign it to. Each lookup is cached on-device with the
shortcut, including an unsupported link, until you explicitly refresh covers.

With the setting off, nothing is fetched on its own. The **Get name from
link** button in the Add to watch menu sheet makes the same single request —
the link, to that service's oEmbed endpoint, with no thumbnail download —
only when you tap it.

Only the link itself — already a public share URL you chose to save — is
sent; no account, API key, or other personal data is attached. This request
goes directly to the streaming service, not through any server of ours, and
is governed by that service's own privacy policy, not this one. Apple
Music, Amazon Music, and Tidal have no public oEmbed endpoint, so shortcuts
to those services always fall back to a cover drawn on the phone instead.

The same setting covers Spotify's Liked Songs collection, which has no oEmbed record because it is personal rather than public. When it is in use — as a built-in action in the Actions menu or as a saved link — Svartifoss downloads Spotify's own public cover image for the collection once, from Spotify's image server (`misc.scdn.co`), and caches it on-device. That request names a fixed image that is the same for every account; no link, account, or other personal data is sent with it. With the setting off, or if the download fails, this collection — like every shortcut without a fetched cover — is shown with a cover drawn on the phone itself, which involves no network access. YouTube Music's Liked Music uses a cover that is bundled with the app, so it involves no network access at all, whatever the setting.

**Song lists of YouTube playlists and albums.** The same setting lets the watch's shortcut screen list the songs of a saved YouTube Music (or YouTube) playlist or album. When you open such a shortcut on the watch, the phone asks YouTube's Data API (a Google service, `www.googleapis.com/youtube/v3/playlistItems`) for the playlist's items. It sends the **playlist's ID** - the part of the saved link after `list=` - together with the API key Svartifoss carries (or the one you entered under **YouTube Data API key**) and the app's package name and signing-certificate fingerprint, which Google uses to check that the key is used only by this app. The answer (each song's title, channel and video ID, up to 200 songs) is sent to the watch and kept in the phone's cache for at most 28 days: it is fresh for a day and is then looked up again when you next open the shortcut. It is never included in a settings backup. Only public and unlisted playlists can be listed; for a private playlist, Liked Music or any other service nothing is sent. With the setting off, nothing is looked up on its own: the shortcut screen offers **See songs**, and the same single request is made only when you tap it (a list already on the phone is shown without a new request). Svartifoss uses **YouTube API Services** for this, as for the cover lookup described under [Artwork looked up online](#artwork-online): by using it you also agree to be bound by the [YouTube Terms of Service](https://www.youtube.com/t/terms), and Google's handling of the request is described in the [Google Privacy Policy](https://policies.google.com/privacy). Like any web request, it shows Google your phone's IP address and which playlist was asked about. Svartifoss attaches no account and does not read your YouTube account, history or private playlists.

## Playback queue covers (optional)

Music apps publish the cover for each queue entry in one of two ways, and
neither is read unless you opt in.

**From your library.** Local players (Retro Music and similar) reference a
cover already stored on your device. Reading those needs Android's music and
audio permission, requested from the "Queue covers from your library" row in
Settings → Apps. This is a purely local read — no network access is involved
and nothing about your library is uploaded, transmitted to the watch beyond
the covers for the up-to-20 queue entries being displayed, or shared with
anyone. The same covers are what the phone's own playback-queue sheet draws;
that one stays on the phone and is never transmitted anywhere. Declining
leaves both queues working with blank thumbnails.

**From the internet.** Streaming clients publish a cover URL instead of an
image. **Fetch queue covers online** (Settings → Apps, and the Watch face
tab's Panels section) downloads each such cover once and caches it on the
phone, for the queue on the watch and the phone's own queue sheet alike. Only the cover URL the music app itself published is requested; no
account, API key, or other personal data is attached, and the request goes
directly to whatever host that app pointed at, not through any server of
ours.

This one is **on by default**, unlike the optional shortcut artwork above.
The reason is that a streaming app's queue has no other cover source at all,
so leaving it off produced a queue of permanently blank rows rather than a
degraded one. Turning it off is a single switch, and with it off remote
covers are skipped entirely and those entries show blank thumbnails — the
queue itself, and everything else in the app, keeps working offline.

The same switch also governs one request outside the queue. Some streaming
apps hand out a small thumbnail for the track *currently playing* — sized for
their own phone notification, sometimes only 100 pixels square — while the
same track information carries the address of the full-size cover. Because
the watch scales that image up to fill its screen, the small one arrives
visibly blurry. When this setting is on, and only when the supplied image is
smaller than the watch actually needs, the larger copy is fetched from that
same address and cached alongside the queue covers. It is the identical kind
of request, to the address the music app itself published, with nothing
attached and no server of ours involved. With the setting off, the small
image is used as-is.

## Track details

The **Metadata** watch face shows what the playing track actually is: album,
position on the record, credits, year, and for a track stored on your phone the
format, bitrate, sample rate, channels and file size.

Almost all of that needs no network at all. The album, artist, credits, genre,
year and track position come from the tags the playing app already publishes
about the current song, and the file details are read from the file on your
phone — which is why they appear only for local tracks, and only when the media
access described above has been granted. Nothing about either leaves your
devices.

One optional part does use the internet. **Look up track details online**
(Settings → Apps → Music apps & services) sends the **track name and the artist
name** to [MusicBrainz](https://musicbrainz.org), a free public music database,
to fill in details the playing app did not publish — the ISRC, the record label,
the release date and MusicBrainz's own catalogue ids. Nothing else is attached:
no identifier, no account, no listening history, and no record of which app was
playing. The request goes directly to MusicBrainz, not through any server of
ours, and is governed by that service's own terms rather than this policy.

This is **off by default**, unlike the lyrics lookup, and the difference is
deliberate: a lyric has no second source, while this one only ever *adds* rows
to a table that already stands on your player's own tags. Leaving it off costs a
few lines rather than the feature. Nothing is sent unless you both switch it on
**and** select the Metadata face — no other face requests it. Results are held
in memory only for as long as the phone app is running and are never written to
disk.

## Song lyrics

The watch has two lyrics surfaces: a screen you can put on any button, gesture
or menu slot, and the **Verse** watch face, which shows the line being sung on
the main player screen. Either one asks the **phone** to look the words up —
the watch never makes the request itself, since a watch paired over Bluetooth
has no internet connection of its own.

The phone sends the **track name, the artist name and the track's length** to
[LRCLIB](https://lrclib.net), a free public lyrics database, which matches on
exactly those three things and needs no account or API key. Nothing else is
attached: no identifier, no account, no listening history, and no record of
which app was playing. The request goes directly to LRCLIB, not through any
server of ours, and is governed by that service's own terms rather than this
policy.

Nothing is requested unless one of those two surfaces is in use. Opening the
lyrics screen looks up the current track; selecting the Verse face looks up each
track while that face stays selected, since its whole purpose is to follow the
words. Choose any other face and never open the lyrics screen, and no lookup
ever happens. Lyrics that come back are held **in memory only** for as long as
the phone app is running and are never written to disk; closing the app forgets
them.

This is **on by default**, for the same reason the queue covers above are: a
lyric has no second source, so switching it off does not degrade the screen, it
empties it. **Look up lyrics online** (Settings → Apps → Music apps & services)
turns it off, and both surfaces then simply report that lookups are
disabled. Everything else in the app keeps working offline.

## Artwork looked up online

Two of the three **Album art source** choices put a picture behind the player that is not on your phone: **Artist picture**, a photograph of the performer, and **Looked up online**, an album cover for a player that publishes none. The third, **From the music app**, is the default and looks nothing up for the face's picture. One lookup happens whatever the source: a cover is also looked up for a track whose app published **no cover at all**, as described below.

Nothing on your phone or in Android carries an artist photograph — MediaStore has never stored
artist images, the playing app publishes no field for one, and a music player that shows them
keeps them in its own private storage where no other app can read them — so those pictures have
to be looked up.

The **phone** does the lookup, never the watch, since a watch paired over Bluetooth has no
internet connection of its own. It sends the **artist name**, and for a cover the **track name**
as well, to [Deezer](https://www.deezer.com)'s public catalogue search, which needs no account and
no API key. Nothing else is attached: no identifier, no account, no listening history, and no
record of which app was playing. The request goes directly to Deezer, not through any server of
ours, and is governed by that service's own terms rather than this policy.

While the source is **From the music app**, nothing is looked up for the face's picture. When one of the other two is selected, each new artist (or each new track, for a cover) is looked up once and the result is cached on your phone, so an album playing through under **Artist picture** costs a single request. A record Deezer does not list is remembered as "no picture" for a week so the same name is not asked about again, and the player shows the artwork your music app published instead.

The one lookup that does not depend on the source is for a track whose app published **no cover at all** - no image and no address to fetch one from. YouTube is the case: a video or a live stream there carries a title and a channel name and nothing else. For such a track the phone looks in up to two places, in this order.

**First, YouTube.** The phone asks YouTube's Data API (a Google service, `www.googleapis.com/youtube/v3/search`) for that video's own thumbnail. It sends the **channel (or artist) name and the title**, reduced to plain letters and digits and cut to 120 characters, together with the API key that Svartifoss carries (or the one you entered under **YouTube Data API key**, see below) and the app's package name and signing-certificate fingerprint, which Google uses to check that the key is used only by this app. A video is used only if its channel and its title both match what was playing, word for word; its thumbnail is then downloaded from Google's image servers. Svartifoss uses **YouTube API Services** for this step. By using it you also agree to be bound by the [YouTube Terms of Service](https://www.youtube.com/t/terms), and Google's handling of the request is described in the [Google Privacy Policy](https://policies.google.com/privacy). Like any web request, it shows Google your phone's IP address and which title was asked about. Svartifoss attaches no account, no identifier of its own and no record of which app was playing, does not read your YouTube account, history or playlists, and the key identifies the app, not you.

**Then, if that finds nothing, Deezer.** The phone asks the same Deezer search described above for an album cover, sending the channel (or artist) name and the title, with anything in brackets and anything after a "|" removed. A result is used only if its artist matches the channel or both its artist and its track are named in the title, so a stream that merely mentions a band is not given that band's sleeve. When neither finds a match, which is the usual answer for a live stream, nothing more is sent and the watch shows what it would have shown without the lookup.

Each upload is looked up once. A thumbnail from YouTube is kept in the phone's cache for at most 28 days and is then looked up again if it is needed; a cover from Deezer stays until Android clears the cache; a definite "no match" is remembered for a week like the record above, and a lookup that failed for lack of a connection is not remembered at all.

This is **on by default**: a cover that is missing has no other source, so switching it off does not give you a cheaper version of anything - the watch shows what it showed before the lookup existed. **Online artwork** (Settings → Apps → Music apps & services) turns off both the face sources and both steps of this lookup. **YouTube Data API key**, in the same place, is optional: leave it empty to use the key included in the app, or paste your own to use that instead. A key you paste is stored only on your phone, is never sent to the watch and is never included in a settings backup. Cached pictures live in the phone's cache directory, are never included in a settings backup, and are removed whenever Android clears app caches or you clear the app's storage.

## Usage diagnostics

The phone app also includes **Google Analytics for Firebase**. It collects
Firebase's standard automatic app/session events and technical context such as
app version, device/OS class and an installation-scoped identifier. Svartifoss
does not attach an account, name, email, media metadata or message content to
these events and does not log custom Analytics events. This service is governed
by [Google's Privacy Policy](https://policies.google.com/privacy) and
[Firebase's privacy information](https://firebase.google.com/support/privacy).
The crash-reporting switch described above controls Crashlytics reports; it
does not control these separate automatic Analytics events.

## Tips in the Play Store build

The Google Play build of Svartifoss offers an optional **tip** (navigation drawer → Support → Support the developer). The GitHub build has no such option; its drawer links to external support pages instead, and this section applies only to the Play build.

A tip is sold through **Google Play Billing**, so the payment is handled entirely by Google Play under [Google's Privacy Policy](https://policies.google.com/privacy) and Google Play's terms: Svartifoss never sees your payment method, name or card details. After a purchase the app is told whether it succeeded, together with a purchase token and an order ID that Google Play uses to confirm and complete it; these stay on your phone, are used only to finish that purchase, and are not sent to us or to any server of ours. Google keeps your purchase history in your Google account, as it does for any other Play purchase, and refunds follow Google Play's refund policy.

A tip **unlocks nothing**. The Play build is a paid app, so every feature is already available to whoever bought it, and tipping or not changes nothing about what the app does. To decide whether to show the option, the Play build asks the Google Play Store app on your phone which tip amounts are on sale when the app is opened; Svartifoss attaches no account, name or identifier of its own to that request. If Google Play is not available on your phone, or no amounts are on sale, the option is simply not shown.

## Rating prompt in the Play Store build

The Google Play build of Svartifoss may ask you to rate the app. The GitHub build has no such prompt, and this section applies only to the Play build.

The prompt is **Google Play's own in-app review card**, shown over the app a few seconds after you open it, once you have used the app on a few different days and have set up notification access. The stars and the optional comment are typed into Google Play's card, not into Svartifoss, and Google Play posts them as a review on the app's Store listing under [Google's Privacy Policy](https://policies.google.com/privacy) and Google Play's terms. Svartifoss is not told whether the card appeared, whether you rated, or what you wrote, and nothing about it is sent to us or to any server of ours. Google Play decides whether the card is shown at all, you can dismiss it without rating, and you can delete a review at any time from your Google Play account.

All the app keeps is a few counters in private storage on your phone, used only to space the requests out: on how many different days you opened it, how many times it has asked, and when it last did. It asks at most three times for as long as the app is installed, at least 60 days apart, and a rating is never a condition of anything: the card changes nothing about what the app does.

## What we don't do

- We don't require an account to use playback controls, browse Community
  themes, or to like, install or report one. An optional Google sign-in is
  offered only when you explicitly submit a Community theme.
- We don't run our own backend server that your data passes through.
- We don't sell, rent, or share your data with advertisers or data brokers.
- We don't show ads.
- We don't read the content of unrelated notifications. From a media player's notification, only the cover with its title and artist, the buttons and the app's icon are used.
- We don't capture your watch's screen. The only images Svartifoss ever
  publishes are ones you picked yourself and attached to a Community theme
  submission.
- We don't gate any feature behind a payment. A tip in the Play build unlocks nothing, and the price of a store listing pays for a pre-built, automatically updated binary and nothing else.
- We don't make a rating a condition of anything. The Play build's rating prompt is Google Play's card, can be dismissed, and changes nothing about what the app does.

## Children's privacy

Svartifoss is not directed at children and does not knowingly collect
information from children.

## Open source

Svartifoss is free/libre and open-source software, licensed under the GPLv3.
"Free" here means freedom, not price: anyone can inspect, build, run and
redistribute the full source code — including everything described in this
policy — at no cost, at
[https://github.com/gabrielluizone/Svartifoss](https://github.com/gabrielluizone/Svartifoss).
Any price on a store listing pays only for the convenience of a pre-built,
automatically updated binary; it does not restrict the rights the GPLv3 grants.
The libraries the app links that are not themselves open source, and the
licensing that covers them, are described in
[LICENSING.md](https://github.com/gabrielluizone/Svartifoss/blob/master/LICENSING.md).

## Changes to this policy

If this policy changes, the updated version will be posted at this same
location with a new "Last updated" date.

## Contact

Questions about this policy or your data, including a Community-theme takedown
or removal request, can be sent to: **gabrielsvafoss@gmail.com**
