# Spaces

A home-screen launcher for Android, built first for a Galaxy S23 Ultra. One phone, many **Spaces**: Work, Family,
Daily routine, Focus and Sleep each get their own look, their own apps on the home screen, their own wallpaper (home and
lock) and, for Focus and Sleep, Do Not Disturb. The aim is a phone that looks the way you want and pulls at you less.

| Glass | Black text | Monochrome icons | Art + clock |
|---|---|---|---|
| ![Glass](docs/screenshots/glass_home.jpg) | ![Black text](docs/screenshots/black_home.jpg) | ![Monochrome icons](docs/screenshots/mono_home.jpg) | ![Art + clock](docs/screenshots/art_home.jpg) |

| Pick a Space | Pause before a distracting app |
|---|---|
| ![Space picker](docs/screenshots/shared_picker.jpg) | ![Pause](docs/screenshots/shared_pause.jpg) |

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
