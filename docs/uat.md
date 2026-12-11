# Spaces — UAT checklist

Build: the debug APK from branch `claude/beautiful-feynman-mop4gq` (app ID `io.shah.spaceslauncher`).
Phone: Galaxy S23 Ultra (any Android 10+ phone works; the blur on Glass and Frosted needs Android 12+).

Mark each row **Pass**, **Fail** or **Blocked**, and note anything odd in the last column. Rows marked
*(phone)* depend on a real phone and were not covered by the automated tests.

## 0. Install and set as Home

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 0.1 | Install `spaces-direct.apk` from Files (allow "Install unknown apps" for your file manager). The full APK installs with `adb install`; from Files, Play Protect blocks it. | Spaces is installed; its icon is three frosted cards fanned out, the front one amber. *(phone)* | | |
| 0.2 | Long-press the Spaces icon with themed icons on (Android 13+). | The themed icon shows the same three cards in your theme colour. *(phone)* | | |
| 0.3 | Open Spaces; tap **Make Spaces your Home** and choose Spaces as the default home app. | Pressing Home now opens Spaces. *(phone)* | | |

## 1. First run

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 1.1 | Start first run. | "One phone, many Spaces." welcome, then **Pick your Spaces** with Work, Home, Daily routine, Focus and Sleep, each with a one-line description. | | |
| 1.2 | Untick one Space, continue. | Only the ticked Spaces are created. | | |
| 1.3 | On "Let Spaces learn which apps you use when", tap **Allow usage access** and allow it; or skip. | With access: "Your apps, sorted" shows apps picked per Space ("Sorting…" first). Without: the usual apps are used. | | |
| 1.4 | Tap **Looks good**. | Home opens in the first Space, with its own wallpaper and look. | | |

## 2. Home and moving between Spaces

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 2.1 | Tap the Space name at the top. | The Space picker opens as a two-column gallery: each card shows its Space's moving background, the current one is marked **Now**, every card has a pencil to edit it, plus a **Settings** pill. | | |
| 2.2 | Pick another Space. | Home changes look, apps, wallpaper (home and lock) and dock. | | |
| 2.3 | Swipe with three fingers left / right on home. | Moves to the next / previous Space. (Settings › Gestures can turn this off.) | | |
| 2.4 | Long-press the Space name. | That Space's settings (editor) open. | | |
| 2.5 | Tap a pinned app and a dock app. | They open. | | |
| 2.6 | In Work, read the chip under the date, then tap one of the apps it names (e.g. Instagram). | The chip names the apps that pause ("Instagram, YouTube +2 pause 3 s"); the app shows a countdown with Cancel and Open now. Tapping the chip opens Work's editor. | | |
| 2.7 | Enter Focus. | Black-text home with a timer ring; notifications held; "Focus done" when the timer ends, then you go back to where you were. | | |
| 2.8 | Check each built-in Space's look. | Work: Monochrome icons. Home: Hearth (warm). Daily routine: Art + clock. Focus: Black text. Sleep: Night (dim, warm). | | |

## 3. Ways to open apps (one per Space)

Where to set it: tap the Space name › **Edit** on a Space (or long-press the Space name, or Settings › Spaces ›
a Space) › **Open apps as**. Pick a style; the line below the chips says what it does.

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 3.1 | In Work, swipe up on home. | **A–Z list** with letters down the side; tap or drag a letter to jump. | | |
| 3.2 | In Home, swipe up. | **Drawer**: a sheet of big icons slides up over home; tap outside or pull the handle down to close. | | |
| 3.3 | In Daily routine, swipe up. | **Spiral**: home apps at the centre; drag round (or up/down) to wind out to more apps. | | |
| 3.4 | In Focus, swipe up. | **Search only**: the keyboard opens; "Type a name to open an app." | | |
| 3.5 | In Sleep, swipe up. | **Wheel**: one big name at a time; flick to turn, tap the centre one to open. | | |
| 3.6 | Add Drive (Settings › Add a Space), swipe up. | **Big tiles**: two large tiles per row. | | |
| 3.7 | Add Travel (or Lounge), swipe up. | **Glass**: frosted app cards over your blurred home; ✕ closes; typing filters. | | |
| 3.8 | In any style, type part of an app name. | Results show as a list; with web search on, a "Search the web for “…”" row appears. | | |
| 3.9 | Change a Space's style in Open apps as, go home, swipe up. | The new style is used for that Space only. | | |

## 4. Frosted glass home (new)

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 4.1 | Settings › Add a Space › **Lounge**. | Lounge home: warm lamp-lit blur behind frosted cards. | | |
| 4.2 | Look at the cards. | Space name pill and round search button; a big time and date with an "of the day" ring and a daylight curve with a dot at now; an Alarm card (next alarm or "No alarm set"); a notifications count card; Favourites (Music, Photos, Chat, Video call if installed); a frosted dock. | | |
| 4.3 | With notifications on home allowed (section 7), get a notification. | A **Latest** card lists it. | | |
| 4.4 | In any Space's editor, set Look to **Frosted**. | That Space uses the frosted dashboard. | | |

## 5. Editing a Space

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 5.1 | Name, Look (theme) and Wallpaper (Theme art / Choose a photo…). | Changes show straight away; a photo becomes the home and lock wallpaper. *(phone for wallpaper)* | | |
| 5.2 | Apps on the home screen: **Add an app**, remove one. | Home updates. | | |
| 5.3 | Hidden apps: **Hide an app**. | It disappears from this Space's app list and search only. | | |
| 5.4 | **Pause before opening** (no need for More options): remove one listed app, tap **Pause WhatsApp too**, set **Pause length**. | The list shows exactly what pauses; the removed app opens at once, WhatsApp now pauses for that many seconds, and the home chip updates. | | |
| 5.5 | Dock for this Space: **Use the usual dock** off, **Add to dock**. | This Space gets its own dock. | | |
| 5.6 | Icons: **Icon pack** (needs a Nova/ADW-style pack installed), **Change an app's icon**. | Icons change in this Space only; apps the pack lacks keep the theme icons. *(phone)* | | |
| 5.7 | Search: bar at top / bottom / swipe up only; **Offer web search**. | The home search bar moves or hides; web search row shows or not. | | |
| 5.8 | Preferred apps: pick a browser, mail, music, maps or camera. | Opening that role from this Space uses the chosen app. | | |
| 5.9 | **Delete this Space** (not the last one). | It is removed, with its rules. | | |

## 6. Sound and quiet

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 6.1 | Settings › Do Not Disturb › **Allow Do Not Disturb access**. | System page opens; after allowing, the row says "Access allowed". *(phone)* | | |
| 6.2 | Enter Focus or Sleep. | Do Not Disturb turns on; leaving puts the old setting back. A "what you missed" card appears after ≥10 min. *(phone)* | | |
| 6.3 | Editor › Who gets through when quiet. | Chosen people / apps still get through. *(phone)* | | |
| 6.4 | Editor › Sound: set Silent or Vibrate **without** DND access. | Row "Needs Do Not Disturb access to change the ringer." with Allow. | | |
| 6.5 | Set Silent with access; enter and leave the Space. | Phone goes silent, then back to its earlier mode. *(phone)* | | |
| 6.6 | Pick a **Ringtone** without "Modify system settings". | Row "Not applied · allow “Modify system settings”" with Allow (no surprise jump to system settings). | | |

## 7. Notifications on home

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 7.1 | Settings › Notifications on home › **Show notifications and badges**, then **Allow notification access**. | The latest three show on home in the Space's style; app icons get badges. *(phone)* | | |
| 7.2 | Editor › Notifications on home off for one Space. | That Space shows none. | | |
| 7.3 | Hide or pause an app in a Space. | Its notifications stay out of that Space's feed. | | |

## 8. Automatic switching

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 8.1 | Editor › Switch automatically: turn on the suggested schedule (e.g. Work weekdays 9:00–17:30). | Allow notifications when asked. The rule shows On. | | |
| 8.2 | **Add a schedule** with days and times; wait for the start. | 5 min before (Settings › Heads-up: Off/5/10/15), a heads-up "Switching to X at 9:00" with **Skip today** / **Later**; at the start, home switches and a banner "Switched to X · reason" with **Undo** appears. *(phone)* | | |
| 8.3 | Tap **Undo** on the banner. | You go back to the Space you were in. | | |
| 8.4 | Tap **Skip today** on a heads-up, then open Settings › Automatic switching. | The rule row says "Skipped today"; no switch today. *(phone)* | | |
| 8.5 | Tap **Later**. | Row says "Starts at 9:15 today"; the switch happens 15 min later. *(phone)* | | |
| 8.6 | **Add a Bluetooth device** (allow Nearby devices); connect it. | Switches to that Space; disconnecting brings you back. *(phone)* | | |
| 8.7 | Deny Nearby devices twice, then tap Allow again. | The app's settings page opens so you can allow it there. *(phone)* | | |
| 8.8 | **Add a Wi-Fi network** without precise location. | The dialog explains, says to choose "Precise", not "Approximate"; once allowed, the current network fills in. The rule row says "needs precise location" until then. | | |
| 8.9 | Settings › Automatic switching: use the switch, ↑ and ↓ on rows. | Rules turn on/off and change priority; the higher rule wins when two overlap. New device and Wi-Fi rules start above schedules. | | |
| 8.10 | Move to another Space yourself while a rule is active; let the rule end. | You are **not** moved back (your choice holds). | | |
| 8.11 | Banner or "what you missed" card on screen. | It pushes home down; the Space name and search stay visible. | | |

## 9. Settings

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 9.1 | Spaces: **Add a Space** › gallery (Detox, Drive, Travel, Workout, Lounge, Blank Space). | Each adds once; "Added" afterwards. | | |
| 9.2 | Home Space: pick one; start Focus straight after first run and tap End. | The chosen Space is marked "Home Space"; ending Focus with nowhere earlier to go back to lands there. | | |
| 9.3 | Dock: **Show the dock**, slot 4. | The usual dock changes in every Space that uses it. | | |
| 9.4 | Suggestions (needs usage access; after a few days of use). | Tips about which apps to pin or move per Space appear; apply or dismiss each; "Nothing to change right now" when none. The picker shows how many wait. | | |
| 9.5 | Gestures › **Double-tap to lock** on. | An explanation first ("only to lock the screen… doesn't read the screen…"), then **Open Accessibility**; turn on "Spaces: double-tap to lock" (Samsung: Installed apps). | | |
| 9.6 | Double-tap empty space on home. | The phone locks; fingerprint / face unlock still work. Taps on apps still open them. *(phone)* | | |
| 9.7 | Double-tap with the service turned off. | A message says what to turn on and Accessibility settings open. *(phone)* | | |
| 9.8 | Backup: **Export backup**, change something, **Import backup**. | Everything (Spaces, dock, wallpaper photos) comes back as it was. | | |
| 9.9 | Import a file that isn't a backup. | An error; nothing changes. | | |
| 9.10 | About. | The Spaces logo, version, and Developer: Shajmaan Sharafudheen. | | |

## 10. General

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 10.1 | Install or uninstall an app. | Lists update without restarting. *(phone)* | | |
| 10.2 | Reboot the phone. | Rules, alarms and Bluetooth state come back; no crash. *(phone)* | | |
| 10.3 | Turn on large font / display size. | Text stays readable; nothing important is cut off. *(phone)* | | |
| 10.4 | Use the phone a full day across Spaces. | No crashes, no unexpected switches, battery normal. *(phone)* | | |

## 12. Living backgrounds (new)

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 12.1 | Open each Space and watch the home screen for 10 seconds. | The background drifts slowly: Work's silk lines, Home's fireflies blink over the lit windows, Routine's clouds, Focus's stars turn, Sleep's mist, Lounge's bokeh. Text stays readable. *(phone)* | | |
| 12.2 | Tilt the phone left/right and forward/back. | Layers shift by different amounts (depth); still again when you hold it still. *(phone)* | | |
| 12.3 | Daily routine at different times (morning, noon, evening, night). | Sky colours, sun or moon position and stars match the time. *(phone)* | | |
| 12.4 | Settings › Look › turn off **Moving backgrounds**. | Backgrounds stop moving and ignore tilt. | | |
| 12.5 | Android Settings › Accessibility › Remove animations on. | Backgrounds stay still. *(phone)* | | |
| 12.6 | Leave home open with the screen on for 30 min, then check battery use for Spaces. | Small; nothing runs while another app is open or the screen is off. *(phone)* | | |
| 12.7 | Switch Space, then lock the phone. | The lock screen shows a still of that Space's scene. *(phone)* | | |

## 11. Usage stats (new)

| # | Steps | Expected | Result | Notes |
|---|---|---|---|---|
| 11.1 | Settings › Help improve Spaces › turn on **Share anonymous usage stats**. | A screen first lists what's sent and what's never sent; **Not now** leaves it off. | | |
| 11.2 | Tap **Share**, use the phone a bit, then **See what's waiting to be sent**. | Events like `app_opened · surface=home, style=list`; no app names anywhere. | | |
| 11.3 | Tap **Reset my analytics ID**. | The waiting list is empty. | | |
| 11.4 | Turn sharing off, then on again. | What was waiting is gone. | | |
| 11.5 | In this build (no key). | "Sending isn't set up in this build · Nothing leaves your phone". | | |
| 11.6 | Direct build: Settings › Gestures. | Says double-tap lock and notifications on home are in the Play Store version; no Notifications on home section. | | |

## 13. Home, photos and widgets (new)

| # | Do this | Expect | Pass? | Notes |
|---|---|---|---|---|
| 13.1 | After updating, open the picker. | The Space once called Family is now **Home**, in the warm **Hearth** look. A name or look you had changed stays as you left it. | | |
| 13.2 | Open Home with no photos, at different times (or change the phone's time). | "Good morning/afternoon/evening/night", the time and date, a dashed **Add photos of your people** frame, and a real photo for the time of day: sunrise (5–11), a sunny meadow (11–16), a riverside house at golden hour (16–18:30), dusk over homes (18:30–20:30), a moonlit balcony (night). It goes on the lock screen too. | | |
| 13.2b | Open **Work** at different times. | Home's drawn sky behind Work, following the hour: dawn, a bright blue day over green hills, golden evening, dusk, then moon, stars, lit windows and fireflies; light words, frosted tiles. Edit Work › Look › turn off **Home's sky**: back to the paper look. (Edit Home › turn off **Real photos for the time of day** shows the same drawn sky on Home.) | | |
| 13.2c | In Work, lock the phone at, say, 13:xx, then again after 19:00 (or change the phone's time and turn the screen off and on). | The lock screen shows the same sky as Work's home for that hour (day, then dusk or night); on Home, the same real photo as its home. It catches up each time the screen goes off. Settings › About shows the build (0.2.N). | | |
| 13.3 | Tap **Add photos of your people**, pick several photos. | Android's photo picker (no storage permission asked). The photos fill the screen, each drifting and zooming slowly for about 9 s, then fading into the next. The frame disappears. *(phone)* | | |
| 13.4 | Edit Home › Photos of your people. | Thumbnails; ✕ removes one; tapping one moves it first and marks it **Lock screen**; up to 12. The lock screen shows the first photo. | | |
| 13.4b | With photos on Home, tap the round photos button (top right); also try Settings › Look › **Photos for Home**. | Both open the Home editor scrolled to its photos, where you can add more (up to 12), remove or reorder them. Settings shows how many there are. | | |
| 13.5 | Edit Home › Widgets › **Add a widget**, pick a clock or weather widget. | Widgets listed by app with a preview and grid size. Android may ask once to allow Spaces to create widgets; some widgets ask their own question. The widget appears on Home. *(phone)* | | |
| 13.6 | In the editor, tap the widget's size (Small/Medium/Large), move it up, remove it. | Home follows each change; a removed widget is gone for good. Up to 4 per Space. | | |
| 13.7 | Give Work (Monochrome), Glass, Art or Frosted a widget; then switch a Space to Black text or Night. | Widgets show in the first four; Black text and Night show none and the editor says "Not in this look". | | |

## Known limits (by design)

- A launcher controls the home screen, app list and wallpaper; the notification shade, settings and keyboard stay the phone's own.
- App pauses and hidden apps apply to launches from Spaces, not from notifications or other apps.
- The phone-wide default SIM, browser, SMS and dialer can only be changed by the user in system settings.
- Samsung Modes and Routines have no public API; not connected yet.

## Recent apps, search and memory (v0.2.7x)

- Open the app list: the last 6 apps you opened show in a "Recent" strip above the A–Z list (List, Drawer, Glass, Search). Open an app from the strip; it moves to the front. A launch that fails isn't remembered.
- Drawer: apps are grouped under A, B, C… headings (accented names such as Épices sit under E).
- Tap the search bar on any home: the app list opens **with the keyboard up**. Swipe up: list opens without the keyboard.
- Type a name and press the keyboard's Search key: an exact app name opens that app; no match searches the web; several words search the web. With web search off and no match, nothing happens.
- Going home or closing the list hides the keyboard.
- Low-memory phones (Android's low-RAM flag, or a heap class under 192 MB): moving backgrounds are off, photos decode lighter, the icon cache is 4 MB (8 MB otherwise).
- Check memory yourself: `adb shell dumpsys meminfo io.shah.spaceslauncher` (PSS total). Not measured in the build container.
- The direct APK is now shrunk (R8) and not debuggable: about 6 MB instead of 71 MB. Not run on a device from the container, so check that Spaces, widgets and photos still work.

## Not yet fixed (small)

Missed-notification counts can count an updated notification twice · Undo after "Focus done" restarts Focus ·
a manual and an automatic switch at the same second can race · the icon-pack list doesn't refresh until restart ·
nothing in the app says notification permission is missing · Focus ring can show 0:00 · day chips and the banner's
Undo are under 48 dp · schedule dialog title · deleting a rule has no confirmation · turning on a rule that is
already "active now" gives no feedback · the Ringtone row still shows for Silent · feed may show a package name
for apps it can't name · no "Find icon packs on Google Play" link.
