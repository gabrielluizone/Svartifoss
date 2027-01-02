# Languages and bugs backlog

Snapshot taken on 2026-12-24 from Play Console and the Firebase Console, to be worked through later. Shares are percentages of active users. Re-check the consoles before acting, because an item may have been fixed since.

| Source | Period | Covers |
| --- | --- | --- |
| Firebase Analytics, demographic details | 2026-09-25 to 2026-12-23 | Play and GitHub builds |
| Play Console statistics, installed audience | 2026-11-26 to 2026-12-23 | Play installs only |
| Firebase Crashlytics | last 90 days | Phone crashes, ANRs and non-fatals, plus watch exceptions forwarded by the phone |
| Play Console Android vitals | last 60 days | User-perceived crashes and ANRs, including watch native crashes |

## Languages

**No device language seen in this period is missing from the app.** Every language Analytics reports is among the 45 in `AppLocales.SUPPORTED`. The work that is left is translating new and reworded text, not adding a language.

| Device language | Share |
| --- | --- |
| English | 70% |
| Portuguese | 5% |
| Spanish | 4% |
| Russian, Italian | 3% each |
| Chinese, French, German | 2% each |
| Korean, Turkish, Polish, Ukrainian | about 1% each |
| Czech, Hungarian, Japanese, Vietnamese, Arabic, Greek, Indonesian, Norwegian, Romanian, Slovak, Swedish | under 1% each |

Analytics reports the base language only, so Portuguese covers both `pt-BR` and `pt-PT`, and Chinese covers both scripts. The Play Console list by locale agrees: its named locales are all supported, and about a tenth of Play installs are grouped as "All other languages", which it does not break down.

The largest countries are the United States (23%), Brazil (9%), India (6%), Germany (5%), Russia (4%), Romania (3%), France and Italy (3% each). About 17% of users have no country set.

### Possible future languages (low priority)

Some users are in countries with a language the app does not have. None of them reported that language on their device, so there is no demand to act on yet.

- Catalan (users in Spain and Andorra)
- Latvian, Lithuanian, Slovenian
- Urdu (Pakistan)
- Kannada, Malayalam, Gujarati, Punjabi (India; Hindi, Bengali, Tamil, Telugu and Marathi are already supported)

## Translation backlog

As decided for 5.0, new text is written only in `values/` (English) and translated in one pass before the release. All 44 other locales are in the same state. These counts grow as 5.0 work goes on.

### Strings that exist only in English

About 128 entries on the phone and 25 on the watch.

- Phone: setup check (`setup_*`), music apps check (`music_apps_*`), track buttons (`track_buttons_*`, `setting_track_buttons*`), shared controls, the switch that lets the music app decide (`player_controls_*`), hand gestures (`pinch_*`, `arm_*`), pause off wrist and asleep (`setting_pause_*`), watch audio output (`setting_watch_audio_output*`), unfinished items (`unfinished_*`), saved shortcuts (`shortcut_*`), True Black (`setting_true_black*`), colors from the wallpaper (`setting_system_colors*`), the look now and after a reset (`face_update_*`, `look_change_*`, `reset_appearance_nothing`), and a few new entries in the guide, Home (`home_element_*`) and online lookups.
- Watch: first-run hints (`hint_*`), pinch calibration test (`pinch_cal_*`), the open players and audio output menus.
- Both: the names of the new layouts (`scene_*`), once in `common`.

Arrays whose items are all `@string/` references need no translation of their own.

### Reworded English strings with outdated translations

These changed in English after 4.4.4, and the translations still carry the old text. Nothing flags them, so they are listed here.

- `mobile/.../values/strings.xml`: `dev_export_defaults_description`, `tutorial_taps_desc`, `tutorial_quick_panel_desc`, `tutorial_gestures_desc`, `tutorial_buttons_desc`, `tutorial_rotary_desc`, `tutorial_swipe_up_title`, `tutorial_swipe_up_desc`, `tutorial_shortcuts_desc`, `tutorial_yt_music_desc`, `hand_gestures_hint`, `hand_gestures_hint_unsupported`, `hand_gestures_hint_ready`, `preview_verse_current`, `setting_lyrics_enabled_description`, `setting_pause_on_swipe_exit_description`, `setting_rotating_crown_off_period_description`, `setting_disable_ambient_physical_double_click_description`, `setting_close_timeout_description`, `setting_wear_close_on_idle_description`, `setting_wear_hide_from_recents_description`, `setting_wear_shortcut_details_description`, `setting_enable_notifications_description`, `setting_shortcut_artwork_description`, `setting_queue_remote_artwork_description`, `setting_announcements_description`, `setting_metadata_lookup_description`, `setting_online_artwork_description`
- `mobile/.../values/pinch_settings.xml`: `pinch_settings_title`, `pinch_settings_intro`, `pinch_experimental_description`, `pinch_gesture_note`, `pinch_controls_calibrated`
- `mobile/.../values/watch_themes_strings.xml`: `online_theme_intro`
- `wear/.../values/pinch_calibration.xml`: `pinch_cal_saved`, `pinch_cal_saved_active`

## Bugs

Over 90 days Crashlytics shows 98% crash-free users and 99.3% crash-free sessions.

A watch exception forwarded to Crashlytics is filed under the version of the **phone** app, so a fixed watch bug keeps appearing under newer versions while the watch is still on an older one.

### Open, to fix

| Priority | Problem | Seen in | Notes |
| --- | --- | --- | --- |
| Medium | `ForegroundServiceDidNotStartInTimeException` for `MusicService` | 4.0 to 4.4 | Crash. The service read files and set up its listeners before showing its notification. From 5.0 the notification comes first. Watch whether the reports stop. |
| Low | Watch: `Could not copy bitmap to parcel blob`, and `OutOfMemoryError` in `Bitmap.nativeCreate` | 4.4.2 | One event each. |

### Fixed, waiting for users to update

| Problem | Fixed in |
| --- | --- |
| Watch: `Service not registered: SysUiTileUpdateRequester` (the most frequent issue in both consoles) and `OutOfMemoryError: pthread_create` from the same Tile requester | 4.4.1 (`TileUpdateRequests`). The Play watch app gets it with 4.4.4. |
| Restoring a backup failed with `IOException: Unsafe internal file path`, because the export carried Firebase's own files | The next release |
| Watch self-update failed with `FileNotFoundException` on `cache/wear-update.apk`. Sending an update again abandons the one still waiting to be confirmed, and the answer to that deleted the file just received | The next release |
| `ForegroundServiceStartNotAllowedException` in `NotificationService.onListenerConnected` | 4.4.3 |
| ANR in `MobvoiPinchInput.register` (TicWatch, 4.3.1): the sensor service held `registerListener`, and the main thread with it | 5.0 (`SensorCalls`: the watch starts and stops its pinch, arm and wrist sensors on a thread of their own) |
| `ApiException 17` and interrupted-transfer reports filling Crashlytics | 4.4.1 |

### No action planned

- `NoSuchFieldError` in `ControlsFragment` and `NoSuchMethodError: TextView.setLineHeight` (4.0 to 4.2): the signature of devices that report a newer Android version than they run.
- `NullPointerException` in Play Billing's `ProxyBillingActivity`: inside the library. Check whether a newer Billing release fixes it.
- Watch native crashes on Pixel Watch 4 with Android 17: two in `libminikin.so` (font preparation), one in the GPU driver (`libllvm-glnext.so`), and two `SIGSEGV` without a stack. Watch them; if the font crashes grow, look at the variable font path.
- ANR in `QueueArtworkResolver.remoteArtworkEnabled` (4.4.3, one event). Nothing to move off the main thread: the app has the settings file in memory before any service starts (`SvartifossApp.onCreate` reads it, and did in 4.4.3), so the call is a lookup. The report names where the main thread was when it was sampled, not what held it.
- ANRs with an unknown cause or a single occurrence (`nativePollOnce`, Firebase component discovery, class initialisation), and two binder ANRs in `MusicService` from 4.1.
- Old reports from versions before 3.0, and handled non-fatals such as `BadParcelableException`.
