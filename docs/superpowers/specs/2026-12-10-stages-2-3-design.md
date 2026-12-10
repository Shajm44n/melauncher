# Stages 2 and 3: notifications, icons, gallery, automatic switching

Builds on `2026-12-10-spaces-launcher-design.md` §5.2–5.6 and §7. That spec is the authority; this file records the
builder's calls for the parts it leaves open. User request (2026-12-10): "build stage 2 and stage 3".

Out, as the main spec already decided: a SIM per Space (system apps only), hard app limits, kids/guest lock.

## Stage 2

**S2.1 Optional Spaces gallery.** "Add a Space" in Settings opens a gallery: Detox, Drive, Travel, Workout, plus
"Blank" and "Copy <current>". Presets follow §5.2's table. New roles: WALLET, TRANSLATE. A Space already added is shown
as added and can't be added twice.

**S2.2 Preferred app per role.** `Space.roleApps: Map<Role, AppRef>`. Under More options → "Preferred apps": Browser,
Mail, Music, Maps, Camera. A role slot (pinned or dock) in that Space opens the preferred app; web search in that Space
opens the preferred browser. "Usual app" clears it.

**S2.3 Notification access, feed and badges.** One `NotificationListenerService` feeds an in-process hub (the active
notifications: app, title, text, time, key). Asked for only when the user turns on the feed or badges (one setting in
Settings → Notifications, "Show notifications on home"). Per Space, `Space.feed` (on for Work, Family, Daily routine,
off for Focus and Sleep). The feed shows up to 3 recent notifications from apps that aren't hidden or paused in that
Space, styled by the theme; tapping one opens it. Badges: a count dot on pinned and dock apps, styled by the theme.
Only shown with access; nothing is stored on disk.

**S2.4 Detailed missed summary.** While a quiet Space is on, the hub counts notifications per app. On leaving, the
held card adds the top three: "WhatsApp 7 · Gmail 3 · Slack 2". Falls back to today's card without access.

**S2.5 Sound per Space.** `Space.sound: SoundRule(mode: KEEP | RING | VIBRATE | SILENT, ringtone: String? = null)`.
On entering, set the ringer mode (needs DND access, already asked for quiet Spaces) and, if set, the ringtone (needs
"Modify system settings", asked only when a ringtone is chosen); on leaving, put both back. Defaults: Focus VIBRATE,
Sleep SILENT, others KEEP.

**S2.6 Third-party icon packs.** Installed ADW/Nova-format packs are found by their intent actions
(`org.adw.launcher.THEMES`, `com.novalauncher.THEME`); `appfilter.xml` is read from the pack's `res/xml` or `assets`.
`Space.iconPack: String?`. With a pack, the Space shows the pack's icon for each app it covers and its own theme's icon
for the rest. Under More options → Icons → "Icon pack".

Wider first-party icon coverage is art work, deferred (ledgered).

## Stage 3

**S3.1 Rules.** `Rule(id, spaceId, trigger, enabled)`; `trigger` is `Schedule(days, startMinute, endMinute)` (may cross
midnight), `Bluetooth(address, name)` or `Wifi(ssid)`. `LauncherConfig.rules` in priority order (first wins).
Built-in Spaces get their suggested rule from §5.2, **off**: the user turns each on with one switch.

**S3.2 Rule engine (pure, `engine:switching`).** Active rules = enabled rules whose trigger holds now. A switch happens
only when the active set changes (a trigger event); a manual switch holds until then (§5.3). On an event: the first
active rule by priority wins, and we switch to its Space, remembering where we came from (`returnTo`), unless already
there. When the last active rule ends: back to `returnTo`, else the home Space — but only if the user is still in the
ended rule's Space (a manual move during the rule is respected). Also gives the next time a schedule starts or ends.
"Skip today" and "Later (15 min)" suppress one rule's start.

**S3.3 Schedule triggers.** AlarmManager (inexact, allowed while idle) at the next change and at the heads-up time;
re-armed on boot, time change and every config change. No exact-alarm permission.

**S3.4 Heads-up.** A quiet notification `headsUpMinutes` (default 5; 0 = off; Settings) before a scheduled switch:
"Work in 5 min · weekday schedule", buttons Skip today / Later (15 min). Needs notification permission (13+), asked
when the first schedule rule is turned on.

**S3.5 Bluetooth trigger.** Manifest receiver for ACL connected/disconnected; connected addresses kept in prefs.
The editor lists paired devices (needs "Nearby devices" on 12+, asked when adding one).

**S3.6 Wi-Fi trigger (optional, advanced).** Needs precise location, asked when adding one; the editor offers the
current network's name. Checked on network changes while the launcher runs.

**S3.7 Banner and undo.** After any automatic switch, home shows "Switched to Work · weekday schedule · Undo" for 10
minutes or until dismissed. Undo goes back and counts as a manual switch.

**S3.8 Focus timer ending.** When a Focus session ends, an alarm switches back to the previous Space (banner: "Focus
done · back to Work · Undo").

**S3.9 Editor and Settings.** Editor → "Switch automatically": the Space's rules with on/off switches, add schedule
(days, start, end), Bluetooth device, Wi-Fi network; delete. Settings → "Automatic switching": rule priority (move up
or down) and heads-up time (Off, 5, 10, 15 min).
