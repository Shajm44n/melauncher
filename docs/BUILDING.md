# Building Spaces

## One-time setup (Linux)

Needs JDK 21.

```bash
mkdir -p $HOME/android-sdk/cmdline-tools && cd $HOME/android-sdk
curl -sSLo clt.zip https://dl.google.com/android/repository/commandlinetools-linux-9862592_latest.zip
unzip -q clt.zip -d cmdline-tools && mv cmdline-tools/cmdline-tools cmdline-tools/latest && rm clt.zip
yes | cmdline-tools/latest/bin/sdkmanager --licenses
cmdline-tools/latest/bin/sdkmanager "platforms;android-37.2" "platforms;android-36" "build-tools;37.0.0" "platform-tools"
```

Then, in the repository root, create `local.properties` with `sdk.dir=/absolute/path/to/android-sdk`.

## Build and test

```bash
./gradlew test assembleDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

Robolectric's large test jars come from Google's mirror of Maven Central
(`maven-central.storage-download.googleapis.com`), because Maven Central limits
downloads of them per IP address.

## Install on the phone

With USB debugging on: `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
Or copy the APK to the phone, open it, and allow installs from that app.
Then press Home and choose **Spaces**, or go to Settings › Apps › Default apps › Home app.

## Screenshots

```bash
./gradlew :app:recordRoborazziDebug
```

They land in `app/build/outputs/roborazzi/`, drawn at Galaxy S23 Ultra size (412 × 884 dp).

## On-phone checklist

Do these on the phone after each build that changes behaviour. Each line should end the way it says.

1. **Set as Home.** Install, open Spaces, tap *Make Spaces your Home*, accept. Press Home: Spaces opens.
2. **First run.** Untick so that 3 Spaces are left (for example Work, Focus, Sleep), pick a look. It takes under a minute and asks for no permissions.
3. **Switch four ways.** Each one changes the home screen and its look:
   - tap the Space name at the top and pick another Space;
   - swipe sideways with three fingers on the home screen (left = next, right = previous); the tip about it shows once;
   - add the *Space* tile to Quick Settings (edit the panel), tap it; long-press it to open the picker;
   - long-press the Spaces icon in another launcher or the Edge panel, and pick a Space shortcut.
4. **Wallpaper.** After a switch, the home screen *and* the lock screen show the new Space's wallpaper. Switching back and forth does not flicker or slow down.
5. **Quiet.** Switch to Focus. Settings › Do Not Disturb asks for access the first time (the hint and the *Allow* row in Settings lead there). With access: DND turns on in Focus; leaving Focus turns it back to what it was. Turn DND off by hand while in Focus, then leave: it stays off.
6. **Held card.** Stay in Focus 10 minutes or more, leave: a card says how long notifications were held.
7. **Pause.** In Focus, add Instagram to *Pause before opening* (More options). Tapping it shows a 5-second pause with *Not now* and *Open*; *Open* works once the count reaches 0.
8. **Hidden apps.** Hide an app in a Space. It is gone from the app list; searching part of its name finds nothing; typing its full name finds it.
9. **Editor.** Long-press the Space name: change name, look, wallpaper (photo), apps; each change shows on Home at once.
10. **Backup.** Settings › Export backup, save the file. Settings › Apps › Spaces › Storage › Clear data. Open Spaces, go through first run, then Settings › Import backup: all Spaces, dock and photo wallpapers come back.
11. **Work profile / Secure Folder.** Apps from a work profile show up and open in their profile.
