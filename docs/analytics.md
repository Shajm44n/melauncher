# Usage stats (opt-in)

Spaces can send anonymous usage stats so the next versions focus on what people use. It is **off** until the user
turns it on in **Settings › Help improve Spaces**, after a screen that says what is and isn't sent.

## What is sent

| Event | Properties | Tells you |
|---|---|---|
| `app_list_opened` | `style` (list, spiral, glass…) | which ways into apps get used |
| `app_opened` | `surface` (home, list, search), `style` | where people launch from |
| `search_used` | `target` (web) | whether web search is used |
| `pause_shown` | `outcome` (opened, cancelled) | whether the pause before distracting apps works |
| `space_switched` | `to` (preset id or `custom`), `how` (manual, rule) | which Spaces are used, by hand or automatically |
| `space_added` / `space_deleted` | `kind`, `theme` | which gallery Spaces people add |
| `theme_changed` / `open_apps_changed` | `space`, `theme` / `style` | which looks people pick |
| `rule_added` / `rule_toggled` / `rule_paused` | `space`, `trigger` (schedule, wifi, bluetooth), `on` | how automatic switching is used |
| `feature_changed` | `feature` (double_tap_lock, three_finger, notes_on_home, dock), `on` | feature adoption |
| `lock_used` | – | double-tap lock use |
| `daily_setup` | counts: spaces, custom Spaces, rules, themes, styles, features on | the shape of a typical setup, once a day |
| `crash` | exception type, the Spaces class it came from | crash hot spots |

Every event also carries the app version, the Android version and a random install ID (no person profile).

## What is never sent

Which apps are installed or opened, Space names, contacts, notification text, anything typed or searched,
Wi-Fi or Bluetooth names, location, account or device identifiers. This is enforced in code, not just promised:
`analytics/Privacy.kt` lets through only the events and keys above, and every text value must be a short lowercase
code (`^[a-z0-9_]{1,24}$`), so an app package or a name can't pass even by mistake. Crash messages are never kept.

## How it works

- Events wait in a small file on the phone (at most 500) and are sent about once a day, in one batch, when 20 are
  waiting or the oldest is 6 hours old, the next time the home screen opens.
- Users can see what's waiting, reset the ID, or turn sharing off; turning it off deletes what's waiting.
- Restoring a backup never turns sharing on (consent is kept outside the backed-up settings).
- The app now has the INTERNET permission; it is used only for this.

## Setting up PostHog

1. Create a free project at PostHog, choosing the **EU** region (free tier: 1 million events a month).
2. Copy the project API key (starts `phc_`). It is a write-only key, safe to ship in the app.
3. Build with it: add `spaces.analytics.key=phc_…` to `~/.gradle/gradle.properties`, or set
   `SPACES_ANALYTICS_KEY`. For the US region add `spaces.analytics.host=https://us.i.posthog.com`.
4. Builds without a key send nothing; Settings says "Sending isn't set up in this build".

Useful views to build: style use per Space (`app_list_opened` by `style`), launch surface split, Spaces added from
the gallery, rule triggers, pause outcomes, crash counts by `where` and app version.

## Google Play

- **Data safety form:** declare *App activity › App interactions*, *App info and performance › Crash logs* and
  *Diagnostics*, and *Device or other IDs* (the random ID). Collected, not shared, optional, sent encrypted, and
  users can ask for deletion (resetting the ID detaches past data). See
  [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469).
- **Prominent disclosure:** the screen before the switch is the in-app disclosure; nothing is collected before the
  user taps **Share**. See [User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311).
- The privacy policy must describe the same list.

## Installing from a file (Play Protect)

Play Protect blocks apps installed from a browser or file manager when they declare Accessibility or
notification-listener services (Google's fraud protection, now in most countries). Spaces uses both, for double-tap
lock and notifications on home. So there are two builds:

- `assembleDebug` / release: everything, for Play and for `adb install`.
- `assembleDirect` (`app-direct.apk`): the same app without those two services, for installing from a file.
  Settings says those two features come with the Play Store version.
