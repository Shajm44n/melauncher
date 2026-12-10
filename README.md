<img src="docs/logo.png" alt="Spaces logo" width="96" align="right">

# Spaces

A home-screen launcher for Android, built first for a Galaxy S23 Ultra. One phone, many **Spaces**: Work, Home,
Daily routine, Focus and Sleep each get their own look, their own apps on the home screen, their own wallpaper (home and
lock) and, for Focus and Sleep, Do Not Disturb. The aim is a phone that looks the way you want and pulls at you less.

| Work | Home | Daily routine | Focus | Sleep |
|---|---|---|---|---|
| ![Work](docs/screenshots/work_afternoon.jpg) | ![Home](docs/screenshots/home_afternoon.jpg) | ![Daily routine](docs/screenshots/routine_view.jpg) | ![Focus](docs/screenshots/focus_view.jpg) | ![Sleep](docs/screenshots/sleep_view.jpg) |

| Pick a Space | Suggestions from your app use | Pause before a distracting app |
|---|---|---|
| ![Space picker](docs/screenshots/picker_tips.jpg) | ![Suggestions](docs/screenshots/suggestions.jpg) | ![Pause](docs/screenshots/shared_pause.jpg) |

| More Spaces | Notifications on home | What you missed |
|---|---|---|
| ![Space gallery](docs/screenshots/space_gallery.jpg) | ![Notification feed](docs/screenshots/notes_feed.jpg) | ![Held summary](docs/screenshots/held_summary.jpg) |

| Switch automatically | Rule priority and heads-up | After an automatic switch |
|---|---|---|
| ![Rules in the editor](docs/screenshots/editor_rules.jpg) | ![Rules in Settings](docs/screenshots/settings_rules.jpg) | ![Banner with Undo](docs/screenshots/auto_banner.jpg) |

| Each Space opens apps its own way |
|---|
| ![Seven ways to open apps](docs/screenshots/app-access.jpg) |

| Frosted home (Lounge) | Glass app screen | Double-tap to lock | Sound that needs access says so |
|---|---|---|---|
| ![Frosted](docs/screenshots/frost_home.jpg) | ![Glass](docs/screenshots/access_glass.jpg) | ![Lock disclosure](docs/screenshots/lock_disclosure.jpg) | ![Sound access](docs/screenshots/sound_access.jpg) |

## New: a different way into your apps in every Space

Swipe up on home and each Space opens its apps in a style that suits it. You can change it in the Space's settings under **Open apps as**.

- **A–Z list** (Work): every app by name, with letters down the side to jump.
- **Drawer** (Home): a sheet of big icons slides up over home.
- **Spiral** (Daily routine): home apps at the centre; wind the spiral to see more.
- **Search only** (Focus, Detox): nothing to browse; type a name to open an app.
- **Wheel** (Sleep, Workout): one big name at a time; flick to turn, tap to open.
- **Big tiles** (Drive): two large tiles per row, easy to hit.
- **Glass** (Travel): frosted, translucent cards float over your blurred home screen (the blur needs Android 12 or later).

**Frosted** (new look, used by the new **Lounge** Space in the gallery): a dashboard of frosted cards over a warm, lamp-lit blur. It shows the time, how much of the day has gone, the next alarm, waiting notifications, favourites and the dock. Any Space can use it under Look.

**Double-tap to lock** (Settings > Gestures, off by default): double-tap empty space on home to lock the phone. Android only lets a home screen do this through an Accessibility service, so Spaces includes one whose only job is to lock the screen. It reads nothing, and fingerprint and face unlock keep working.

## New: stage 3, automatic switching

- **Rules per Space:** a schedule (days, start, end, past midnight too), a Bluetooth device connecting (your car, your earbuds), or a Wi-Fi network (optional; Android only shows network names to apps with precise location).
- **Suggested rules, off until you say so:** Sleep every night 22:00–6:00, Work on weekdays 9:00–17:30, Home on weekday evenings, Daily routine in the morning. One switch turns each on.
- **You stay in charge:** a Space you pick yourself holds until the next rule starts or ends. When a rule ends you go back to where you were, unless you moved in the meantime. When rules overlap, the one higher in Settings wins.
- **Heads-up:** a quiet notification 5 minutes before a scheduled switch (or 10, 15, or off), with *Skip today* and *Later (15 min)*.
- **Banner with Undo** after every automatic switch. Focus sessions now end on their own and take you back.

## New: stage 2, your Spaces your way

- **Space gallery:** add Detox, Drive, Travel or Workout, each with its own look and apps, or start blank.
- **Preferred apps:** pick which browser, mail, music, maps or camera app each Space opens.
- **Notifications on home** (optional, needs notification access): the latest three in the Space's own style, badges on icons, and a detailed "what you missed" when you leave a quiet Space. Apps hidden or paused in a Space stay out of its feed.
- **Sound per Space:** ring, vibrate or silent, and its own ringtone (Focus vibrates, Sleep is silent; your setting comes back when you leave).
- **Icon packs:** any Nova- or ADW-style icon pack, per Space; apps the pack doesn't cover keep the Space's own icons.

## Five views, sorted apps, suggestions

- **Five Spaces, five views.** Work is clean monochrome with a chip naming the apps that pause (tap it to change them); Home is warm and photo-led (below), with work mail hidden; Daily routine is the art clock; Focus is a countdown ring ("end focus early" takes you back); Sleep is a dim amber bedside clock with your next alarm and how much sleep is left.
- **Apps sorted for you.** First run asks once for Usage access and fills each Space with the apps you actually use at that time of day. Skip it and each Space keeps its usual apps.
- **It keeps learning.** Spaces looks at the last week of app use and at which Space was on screen, then suggests small changes: pin an app you open often, unpin one you never open there, or add a pause before an app that eats time. Apply or dismiss in Settings. Nothing leaves your phone.

## What it does (stage 1)

- **Four looks**, any of them for any Space: Glass, Black text (Sleep turns it warm and dim), Monochrome icons, and Art + clock (a generated landscape that follows the time of day).
- **Five Spaces** to start with, each editable: name, look, wallpaper (theme art or your photo), apps on the home screen, hidden apps, apps that make you pause first, a dock for that Space, icon overrides.
- **Switching:** tap the Space name, swipe sideways with three fingers, the Quick Settings tile, or the launcher-icon shortcuts.
- **Less pull:** a short pause (5 s in Focus and Sleep, 3 s elsewhere) before flagged apps open; it never blocks. Hidden apps only show up when you type their full name. Quiet Spaces turn on Do Not Disturb and put your previous setting back when you leave.
- **Quick setup:** three steps, under a minute, no permission prompts. Settings stay short; more lives under *More options*.
- **Backup:** export and import everything, photos included, as one file.

What a launcher can't change: the notification shade, system settings and the keyboard stay the phone's own. Pauses apply to apps opened from Spaces, not from notifications.

## New: Home, your people's photos, and widgets

| Morning | Afternoon | Evening | Dusk | Night |
|---|---|---|---|---|
| ![](docs/screenshots/home_morning.jpg) | ![](docs/screenshots/home_afternoon.jpg) | ![](docs/screenshots/home_evening.jpg) | ![](docs/screenshots/home_dusk.jpg) | ![](docs/screenshots/home_night.jpg) |

Work borrows Home's drawn sky, which follows the hour:

| Morning | Afternoon | Evening | Dusk | Night |
|---|---|---|---|---|
| ![](docs/screenshots/work_morning.jpg) | ![](docs/screenshots/work_afternoon.jpg) | ![](docs/screenshots/work_evening.jpg) | ![](docs/screenshots/work_dusk.jpg) | ![](docs/screenshots/work_night.jpg) |

| Home | With a widget | Widgets in the editor | Adding a widget |
|---|---|---|---|
| ![Home](docs/screenshots/home_hearth.jpg) | ![Widget](docs/screenshots/home_widget.jpg) | ![Editor](docs/screenshots/editor_widgets.jpg) | ![Picker](docs/screenshots/widget_picker.jpg) |

- **Family is now Home**, so it fits everyone: the people who feel like home, whoever they are. An existing Space keeps any name you gave it.
- **Hearth look:** a greeting for the time of day, warm frosted cards, people apps as big round buttons. Pick up to 12 photos of your people and they fill the screen, each drifting and zooming slowly, then fading into the next; the first one goes on the lock screen. Until you add some, Home shows a **real photo for the time of day**: sunrise in the morning, a sunny meadow in the afternoon, a riverside house at golden hour, dusk over homes, a moonlit balcony at night (CC0 photos, [credits](docs/photo-credits.md)); turn that off for Home's drawn sky.
- **Home's drawn sky follows the hour:** dawn, a bright day over green hills, golden evening, dusk, then a moon, stars, lit windows and fireflies. **Work** wears it too (the words turn light over it); turn it off in Work's editor, under Look, for the paper look. The lock screen shows the same sky or photo as home, redrawn each time the screen goes off once the hour has moved on.
- **Widgets in any lively look** (Hearth, Glass, Monochrome, Art, Frosted): up to 4 per Space, Small, Medium or Large, in the free space above your apps. Black text and Night stay widget-free on purpose.

## New: living backgrounds

![Live backgrounds](docs/screenshots/live-backgrounds.jpg)

Every Space has a background that moves slowly and shifts in layers when you tilt the phone: Work is a light
holographic flow with silk lines, Home is golden hour with lit windows and fireflies (Glass keeps its liquid bubbles), Daily routine is the real sky right
now (the sun or moon where it is, clouds, stars at night), Focus a quiet turning starfield, Sleep warm moonlight and
mist, Lounge drifting amber bokeh. It runs only while home is on screen (about 30 frames a second), stays still when
Android's "Remove animations" is on, and can be turned off in Settings › Look › Moving backgrounds. The lock screen
gets a still of the same scene.

## Usage stats (opt-in)

Off until the user turns it on in Settings › Help improve Spaces. Sends which features and styles get used, never
which apps, names or anything typed; anonymous, through PostHog (EU). Details and Play Data safety answers:
[docs/analytics.md](docs/analytics.md).

## Testing

The full UAT checklist is in [docs/uat.md](docs/uat.md).

## Install

Download `app-direct.apk`, open it on the phone, allow the install, then press Home and choose **Spaces**.
Google Play Protect blocks `app-debug.apk` when opened from a file, because it declares Accessibility (double-tap
lock) and notification access; the direct build leaves those two out. Install `app-debug.apk` with `adb install`
for everything.
Building it yourself, the on-phone checklist and the screenshots: see [docs/BUILDING.md](docs/BUILDING.md).

Design: [docs/superpowers/specs/2026-12-10-spaces-launcher-design.md](docs/superpowers/specs/2026-12-10-spaces-launcher-design.md).
