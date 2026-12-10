# Spaces

A home-screen launcher for Android, built first for a Galaxy S23 Ultra. One phone, many **Spaces**: Work, Family,
Daily routine, Focus and Sleep each get their own look, their own apps on the home screen, their own wallpaper (home and
lock) and, for Focus and Sleep, Do Not Disturb. The aim is a phone that looks the way you want and pulls at you less.

| Work | Family | Daily routine | Focus | Sleep |
|---|---|---|---|---|
| ![Work](docs/screenshots/work_view.jpg) | ![Family](docs/screenshots/family_view.jpg) | ![Daily routine](docs/screenshots/routine_view.jpg) | ![Focus](docs/screenshots/focus_view.jpg) | ![Sleep](docs/screenshots/sleep_view.jpg) |

| Pick a Space | Suggestions from your app use | Pause before a distracting app |
|---|---|---|
| ![Space picker](docs/screenshots/picker_tips.jpg) | ![Suggestions](docs/screenshots/suggestions.jpg) | ![Pause](docs/screenshots/shared_pause.jpg) |

## New: five views, sorted apps, suggestions

- **Five Spaces, five views.** Work is clean monochrome with a "Social apps pause" chip; Family is frosted glass with big tiles and work mail hidden; Daily routine is the art clock; Focus is a countdown ring ("end focus early" takes you back); Sleep is a dim amber bedside clock with your next alarm and how much sleep is left.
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

## Install

Download `app-debug.apk`, open it on the phone, allow the install, then press Home and choose **Spaces**.
Building it yourself, the on-phone checklist and the screenshots: see [docs/BUILDING.md](docs/BUILDING.md).

Design: [docs/superpowers/specs/2026-12-10-spaces-launcher-design.md](docs/superpowers/specs/2026-12-10-spaces-launcher-design.md).
