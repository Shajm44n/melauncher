# Spaces: a launcher for Android (repo: melauncher)

Date: 2026-12-10 · Status: revised after user review, awaiting approval

## 1. Intent

A home-screen launcher for Android, first used on a Samsung Galaxy S23 Ultra and later released on the Play Store for anyone.

There are two reasons for it:

- **Look and feel:** a home screen that looks distinctive, which the phone's stock launcher doesn't give.
- **Less distraction:** a calm home screen that doesn't pull you into opening apps out of habit.

The central idea is **Spaces**: a different home for every part of your day (Work, Family, Sleep and so on), each with its own look, apps, wallpaper, icons and notification rules.

**Priority rule:** when "feeling different" and "pulling at you less" conflict, **pulling less wins**.

**App name:** Spaces. **Application ID:** `io.shah.spaceslauncher`, which is permanent once it is on the Play Store.

**Promise to users:** "a different home for every part of your day". Not "a different phone": the notification shade, settings, keyboard and the apps themselves stay as they are, and we say so.

## 2. Goals, non-goals, anti-goals

**Goals**
- Setup in **under one minute** with good defaults. Deeper options exist only for people who go looking for them.
- Four complete visual themes, any of which can be applied to any Space.
- Five Spaces built in, a few optional ones, and Spaces the user creates.
- Switching by hand, by schedule, by Bluetooth device and, optionally, by Wi-Fi. Every automatic switch is visible and can be undone.
- Per-Space notification rules from the first release.
- As few permissions as possible, each asked for only when the feature that needs it is turned on.
- Works on any Android 10+ phone, and is tuned for the S23 Ultra.

**Non-goals**
- iOS.
- Restyling the notification shade, settings, keyboard or lock-screen clock.
- Anything sold as a "secure", parental or guest lock.
- Choosing a SIM per Space.
- Hard app limits or usage tracking.
- Widgets from other apps in the first release.

**Anti-goals (a failure even if it works)**
- Setup or customisation that becomes a new way to fiddle with the phone.
- Losing muscle memory for essential apps.
- A Space changing without the user being able to see why and undo it.
- Being slower than the stock launcher: home must appear instantly after the Home button.
- A wall of permission prompts on first run.
- Features that look broken because Android only lets them half-work.

## 3. Constraints and platform limits

| Topic | What Android allows | Decision |
|---|---|---|
| Scope of change | A launcher owns home, app list and wallpaper only | Change those plus DND and wallpaper. Say plainly what stays the same. |
| Default SIM | System apps only | **Dropped.** |
| Hard limits | Only launches from our launcher can be controlled | **No limits.** Instead, an optional *pause* when a flagged app is opened from home (5.2). We describe it as a pause, not a block. |
| Kids/guest | Real lock-down needs MDM | **Removed.** |
| Notification rules | DND can let through people, conversations and alarms, but not chosen apps | A Space's rule is DND on or off plus which people get through. The themed feed (stage 2) shows held apps only in the "missed" summary. |
| Wi-Fi trigger | Reading the Wi-Fi name needs location permission | **Optional, advanced.** Schedule and Bluetooth triggers need no location. |
| Samsung Modes | No public API | Optional bridge: the user adds our "Switch to Space X" action to a Samsung Routine. We complement Samsung's Modes, not compete with them. Needs testing on the S23 Ultra. |

Platform: minSdk 29 (Android 10), targetSdk = latest stable. Blur uses `RenderEffect` on 12+, with a translucent fallback below that.

## 4. Approaches considered

| Approach | Trade-off | Decision |
|---|---|---|
| **Native Kotlin + Jetpack Compose, from scratch** | Full access to launcher, wallpaper, notification and connectivity APIs. Smoothest blur and motion, standard Play route. Slower to reach the first home screen. | **Chosen by the user** |
| Flutter | Its main benefit, iOS, doesn't apply. Launcher features need native code anyway. Heavier at startup. | Rejected |
| Fork an open-source launcher (e.g. Lawnchair) | Fastest start, but inherits its architecture and look, and the GPL licence obliges the code to be open source. | Rejected |

## 5. Product design

### 5.1 First run (under 60 seconds)

1. "Set Spaces as Home" (the system dialog).
2. **Pick your Spaces:** Work, Family, Daily routine, Focus and Sleep are pre-ticked, and the user can untick any.
3. **Pick a look:** four large previews of the themes, one tap. It applies to all Spaces, and each can be changed later.
4. Done. **No other permission prompts at first run.**

Pinned apps are filled automatically by role (mail, calendar, messaging and so on) from installed apps. A role that doesn't resolve stays empty, never guessed.

### 5.2 Spaces

**Built in:** Work, Family, Daily routine, Focus, Sleep.
**Optional (from "Add a Space"):** Detox, Drive, Travel, Workout.
**Custom:** create, duplicate, edit or delete. The last remaining Space can't be deleted.

**Basic settings (one screen):** name, theme, wallpaper, pinned apps, "quiet notifications" on/off.
**More options (collapsed):** icon pack and per-app icons, hidden apps, pause apps, which people get through, preferred app per role (browser, mail, music, maps, camera), triggers.

- **Dock:** 4 slots, the same in every Space by default (Phone, Messages, Camera and one user choice). This is the muscle-memory anchor. The user can turn it off.
  - **Per-Space dock override** (under More options). Quiet Spaces ship with their own dock, because pulling less wins: **Sleep** has Phone, Alarm and Audiobook; **Focus** has Phone and the Focus timer; **Drive** has Phone, Maps and Music.
  - **Phone is always the first slot** in every dock, default or override, so it never moves.
- **Hidden apps:** not in the Space's app list or suggestions. Typing the full name in search still finds them, which makes opening one a deliberate act.
- **Pause apps:** opening one from home shows a short breathing pause (default 5 s in Focus and Sleep, 3 s elsewhere), then it opens. Nothing is ever blocked.

| Space | Default theme | Pinned roles | Pause / hidden | Suggested trigger |
|---|---|---|---|---|
| Work | Monochrome | mail, calendar, chat, docs | social pauses | weekdays 9–18 |
| Family | Glass | messaging, photos, video call | work mail hidden | weekday evenings, weekends |
| Daily routine | Art + clock | alarm, fitness, music, news | none | weekdays 6–9 |
| Focus | Black text | 3 user-chosen apps | everything else hidden | manual, with a timer |
| Sleep | Black text, warm and dim | alarm, audiobook | social pauses | 22:00–07:00 |
| Detox | Black text | maps only (plus dock) | everything else hidden | manual |
| Drive | big-button Black text | maps, music | everything else hidden | car Bluetooth |
| Travel | Glass | maps, wallet/tickets, translate | none | manual (Wi-Fi optional) |
| Workout | Art + clock | timer, music, fitness | social pauses | earbuds Bluetooth |

### 5.3 Selecting and switching Spaces

Selection was changed after review. **There's no sideways swipe on home**, because it clashes with Android's back gesture.

- **Space name at the top of home:** tap it to open a sheet of Space cards with a theme preview each. Tap a card to switch.
- **Quick Settings tile "Space":** switch from anywhere via the pull-down shade. Tapping it cycles Spaces, and a long press opens the picker.
- **Home-screen shortcut:** long-press the launcher's icon to see the Spaces as shortcuts.
- **Three-finger swipe (home screen only):** left or right moves to the next or previous Space, with haptic feedback and the Space name fading in. It's horizontal, so it doesn't clash with three-finger-down screenshot gestures on other phones. It's on by default, with a one-time hint after first run, and can be turned off. It does not work inside other apps, because that would need an accessibility service, which the Play Store restricts. Must be tested against One UI's gestures and accessibility settings on the S23 Ultra.
- The switch animates as a full-screen cross-fade between themes.

**Automatic switching:**
- Triggers: schedule; Bluetooth device connected; Focus timer ending. Optional: Wi-Fi network (asks for location only when added) and the Samsung Routine bridge.
- **Heads-up** before a scheduled switch: a quiet notification 5 minutes before (adjustable, or off), with *Skip today* and *Later (15 min)* buttons.
- **After any automatic switch:** a small banner, for example "Switched to Work · weekday schedule · Undo".
- **When a rule ends:** return to the Space you were in before the rule started. If there's none, use the user's **home Space** (default: Daily routine).
- **Precedence:** a manual switch holds until the next trigger event. When several rules match, the one highest in the user's priority list wins.

### 5.4 Notifications per Space

Stage 1:
- **Quiet notifications:** DND on or off for the Space, plus who gets through (starred contacts, repeat callers or none). Needs DND access, asked the first time the user turns it on.
- **Missed summary:** on leaving a quiet Space, a card on home lists how many notifications arrived (system count only, without a listener).

Stage 2 (optional, behind notification access):
- A themed notification feed on home, and badges styled per theme.
- A detailed "missed while in Focus" summary.
- Per-Space notification sound and vibration, using the notification volume and pattern. Ringtone change needs WRITE_SETTINGS, so it is optional and advanced.

### 5.5 Icon packs

- A first-party pack per theme. The first release covers about 40 common apps; the rest are handled by fallback. Coverage grows to about 150.
- Fallback: the app's monochrome or adaptive layer, masked and tinted to the theme.
- Third-party ADW/Nova `appfilter.xml` packs and Android 13+ themed icons (stage 2).
- Per-app override under "More options".

### 5.6 Permissions

| Permission | When it's asked | Feature |
|---|---|---|
| Default Home role | First run | Everything |
| DND access | When "quiet notifications" is first turned on | Notification rules |
| Bluetooth connect (12+) | When a Bluetooth trigger is added | Drive/Workout triggers |
| Notification listener | When the feed or badges are turned on (stage 2) | Feed, badges, detailed summary |
| Location | Only when a Wi-Fi trigger is added | Wi-Fi trigger |
| WRITE_SETTINGS | Only when a per-Space ringtone is set | Ringtone |

No usage-stats permission, no CALL_PHONE, no contacts permission (calls go through the dialer).

### 5.7 Backup

Spaces, themes, dock and rules export to a single file and import from one. Android's auto-backup is also enabled, so they follow the user to a new phone.

## 6. Technical design

Single-activity launcher (`CATEGORY_HOME`), Kotlin, Jetpack Compose, coroutines/Flow, Hilt, Room for Spaces and rules, DataStore for preferences.

Modules:
- `app`: the HOME activity, navigation and first run.
- `core:model`: pure Kotlin, unit-tested.
- `core:data`: Room, presets, role resolution, backup.
- `core:apps`: `LauncherApps`, launch, package changes, icon cache.
- `core:icons`: the icon-pack engine.
- `feature:themes`: a `HomeTheme` interface with four implementations: Home, AppList, Search, SpacePicker and Pause composables.
- `feature:spaces`: the Space editor, gallery and priorities.
- `engine:switching`: a pure-Kotlin state machine covering manual hold, rule precedence, return-to-previous and the home Space. Unit-tested.
- `engine:triggers`: schedule (AlarmManager), Bluetooth, and the optional Wi-Fi and Samsung bridge.
- `engine:policy`: DND, wallpaper, notification listener.
- QS tile service and app shortcuts in `app`.

## 7. Stages (each one installable on the phone)

1. **Core:** first run; the four themes with first-party icons (about 40 apps) and fallback; the five built-in Spaces; the dock; Space picker, QS tile and shortcuts; per-Space pinned and hidden apps and wallpaper; the pause screen; quiet notifications (DND) with the simple missed count; basic and more-options editor; backup.
2. **Notifications & icons:** themed feed, badges, detailed summary, per-Space sounds, third-party icon packs, wider icon coverage, optional Spaces gallery.
3. **Automatic:** schedule and Bluetooth triggers, heads-up and undo, the Focus timer, the optional Wi-Fi trigger.
4. **Release:** the Samsung Routine bridge, Play listing and policy declarations, and polishing on other phones.

## 8. Calls made by the designer (check these)

- Heads-up **5 min** before a scheduled switch, not 30.
- When a rule ends: **back to the previous Space**, else the home Space (Daily routine).
- **Hidden apps can still be found** by typing the full name in search.
- The pause is never a block. **5 s** in Focus and Sleep, **3 s** elsewhere.
- **Dock of 4**, the same in every Space by default. Sleep, Focus and Drive override it with a calmer dock, and Phone always stays in slot 1.
- The Wi-Fi trigger is optional and advanced, so the core needs no location permission.
- The quiet-notification rule lets people through, not apps, because of the Android limit.
- **Notification rules move into stage 1; automatic switching moves to stage 3.**

## 9. Left to the builder

The art generator and palettes; animation curves; icon drawing; the list of apps for icon coverage; test structure; internal module boundaries.
