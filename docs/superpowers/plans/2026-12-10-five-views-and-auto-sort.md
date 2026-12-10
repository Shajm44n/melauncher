# Five views and apps sorted for you — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give the five built-in Spaces five distinct, restyled views (new Night view for Sleep, a Focus session ring) and fill each Space with apps chosen from the phone's usage data during first run.

**Architecture:** Pure sorting logic in `:core:model` (`AppSorter`) fed by an Android `UsageReader` in `:app`; first run gains a Usage-access step and a "Your apps, sorted" step that writes `Slot.Fixed` pins. A fifth `ThemeId.NIGHT` theme; Black text gains the Focus ring driven by `Space.focusMinutes` and the persisted `enteredAtMs`.

**Tech Stack:** Kotlin 2.5, Jetpack Compose, kotlinx-serialization, Robolectric 4.18 + Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-10-five-views-and-auto-sort-design.md`

## Global Constraints
- Only one new permission prompt: Usage access (`android.permission.PACKAGE_USAGE_STATS`, granted in Settings via `Settings.ACTION_USAGE_ACCESS_SETTINGS`); Skip always allowed.
- Slots: Work = Mon–Fri 9–18; Family = Mon–Fri 18–22 and Sat–Sun 9–22; Daily routine = 5–9 any day; Sleep = 22–5 any day. Window: last 7 days.
- Counts: Work 4, Family 4, Daily routine 4, Focus 3, Sleep 3.
- Focus preset `focusMinutes = 50`; every other preset 0 (no timer).
- No invented data on screen: alarm line only when the system has a next alarm.
- Old configs must load (new fields have defaults).

## Review Focus
- A phone with usage access but almost no history (new phone): Spaces with too few picks keep their role defaults — test `sparseUsageKeepsRoleDefaults` (Task 2).
- An app used in several slots is not pinned everywhere at once by accident: each Space ranks on its own slot, so duplicates across Spaces are allowed but never within one Space — test `noDuplicatesWithinASpace` (Task 2).
- Usage access revoked or reading throws: first run still finishes with defaults — test `readerWithoutAccessReturnsEmpty` (Task 3).
- Focus time already over when Home opens (phone was off): shows "Focus done", never a negative time — test `focusOverShowsDone` (Task 6).
- No previous Space recorded (Focus entered from first run): "end focus early" goes to the home Space — test `endFocusWithoutPreviousGoesHome` (Task 6).

---

### Task 1: Model — Night theme, Focus minutes, previous Space

**Files:** Modify `core/model/.../model/LauncherConfig.kt`, `Presets.kt`, `app/.../control/SpaceController.kt`, `app/.../ui/theme/HomeTheme.kt` (displayName/themeFor), `app/.../effects/WallpaperApplier.kt` (renderArt NIGHT → solid `#0B0706`), `app/.../ui/editor/SpaceEditorScreen.kt` if exhaustive `when`. Tests: `PresetsTest`, `SpaceControllerTest`.

**Interfaces — Produces:** `ThemeId.NIGHT`; `Space.focusMinutes: Int = 0`; `LauncherConfig.previousId: String? = null` (set by every successful switch to the id left); `ThemeId.NIGHT.displayName == "Night"`.

- [ ] Step 1: tests — `presetThemesMatchSpec` expects `[MONO, GLASS, ART, BLACK, NIGHT]`; `focusHasFiftyMinutes` (`focus.focusMinutes == 50`, others 0); `switchRemembersWhereYouCameFrom` (select focus from work → `previousId == "work"`).
- [ ] Step 2: run `./gradlew :core:model:test :app:testDebugUnitTest --tests '*SpaceControllerTest*'` → FAIL (compile).
- [ ] Step 3: implement; Night temporarily maps to `BlackTheme` in `themeFor` until Task 5.
- [ ] Step 4: same command → PASS. Step 5: commit.

### Task 2: AppSorter (pure)

**Files:** Create `core/model/.../model/AppSorter.kt`; Test `core/model/.../model/AppSorterTest.kt`.

**Interfaces — Produces:**
```kotlin
enum class UsageSlot { WORK, FAMILY, MORNING, NIGHT }
enum class AppKind { PRODUCTIVITY, SOCIAL, VIDEO, GAME, AUDIO, CLOCK, OTHER }
data class AppUsage(val app: AppRef, val kind: AppKind, val minutes: Map<UsageSlot, Int>)
object AppSorter {
    fun slotOf(dayOfWeek: java.time.DayOfWeek, hour: Int): UsageSlot   // every hour has a slot
    fun picks(usage: List<AppUsage>): Map<String, List<AppRef>>          // keys "work","family","routine","focus","sleep"; a key is absent when it has < 2 picks
}
```
Rules: Work = top 4 by WORK minutes excluding SOCIAL/VIDEO/GAME; Focus = top 3 of Work's ranking with kind PRODUCTIVITY; Family = top 4 by FAMILY; Routine = top 4 by MORNING; Sleep = top 3 by NIGHT with kind AUDIO or CLOCK. Ties by AppRef.pkg. Apps with 0 minutes in a slot never rank there.

- [ ] Step 1: tests — `slotsFollowTheClock` (Mon 10 → WORK, Mon 19 → FAMILY, Sat 11 → FAMILY, Tue 6 → MORNING, Sun 23 → NIGHT, Wed 3 → NIGHT, Mon 8 → MORNING); `workSkipsSocialAndRanksByMinutes`; `focusTakesProductivityOnly`; `sleepTakesAudioAndClockOnly`; `sparseUsageKeepsRoleDefaults` (one app only → no "work" key); `noDuplicatesWithinASpace`.
- [ ] Step 2: `./gradlew :core:model:test --tests '*AppSorterTest*'` → FAIL. Step 3: implement. Step 4: PASS. Step 5: commit.

### Task 3: UsageReader (Android)

**Files:** Create `app/.../apps/UsageReader.kt`; Modify `AndroidManifest.xml` (permission, `tools:ignore="ProtectedPermissions"`); Test `app/.../apps/UsageReaderTest.kt`.

**Interfaces — Consumes:** Task 2 types. **Produces:**
```kotlin
class UsageReader(context: Context, private val clock: () -> Long = System::currentTimeMillis) {
    fun hasAccess(): Boolean            // AppOpsManager OPSTR_GET_USAGE_STATS == MODE_ALLOWED
    fun read(apps: List<InstalledApp>): List<AppUsage>   // empty without access or on error
}
fun kindOf(category: Int, pkg: String): AppKind   // ApplicationInfo.CATEGORY_* → kind; clock packages → CLOCK
```
Approach: `queryEvents(now - 7d, now)`, pair `ACTIVITY_RESUMED`/`ACTIVITY_PAUSED` per package, split each span by hour into slots via `AppSorter.slotOf` in the device time zone.

- [ ] Step 1: tests (Robolectric, `ShadowUsageStatsManager.addEvent`, `ShadowAppOpsManager`): `minutesLandInTheirSlot` (Mon 10:00–10:30 → WORK 30); `readerWithoutAccessReturnsEmpty`; `kindFollowsCategory` (CATEGORY_SOCIAL → SOCIAL, CATEGORY_PRODUCTIVITY → PRODUCTIVITY, CATEGORY_AUDIO → AUDIO).
- [ ] Step 2–4: run `--tests '*UsageReaderTest*'` FAIL → implement → PASS. Step 5: commit.

### Task 4: First run — Usage access and "Your apps, sorted"

**Files:** Modify `ui/firstrun/FirstRunScreen.kt`, `HomeActivity.kt`, `core/.../Presets.kt`; Tests `FirstRunTest`, `PresetsTest`.

**Interfaces — Consumes:** `AppSorter.picks`, `UsageReader`. **Produces:**
- `Presets.initialConfig(chosen: Set<String>, theme: ThemeId? = null, picks: Map<String, List<AppRef>> = emptyMap())` — a chosen Space with picks gets `pinned = picks.map(Slot::Fixed)`.
- `FirstRunScreen(onRequestHome, hasUsageAccess: () -> Boolean, onRequestUsage: () -> Unit, sortApps: () -> Map<String, List<InstalledApp>>, onFinish: (Set<String>, Map<String, List<AppRef>>) -> Unit)`. Steps "1 of 4"…"4 of 4": Home → Pick your Spaces → "Let Spaces learn which apps you use when" (buttons "Allow usage access", "Skip"; returning with access advances) → "Your apps, sorted" (per chosen Space: name, slot note — "weekdays 9–6", "evenings and weekends", "mornings", "your 3 work tools", "after 10 pm" — and app chips; a Space with no picks shows "Usual apps"; body "From when you used them this past week. Change them any time in each Space's settings."; button "Looks good").

- [ ] Step 1: tests — `initialConfigPinsPicks`; FirstRunTest `skippingUsageStillFinishes` (Skip → "Usual apps" shown → Looks good → finished with empty picks); `sortedStepShowsPicks` (sortApps returns work → [Slack] → chip "Slack" under "Work"; finish carries it); keep `noPermissionIntentsLaunched` adjusted to 1 home + 0 usage requests when skipping.
- [ ] Step 2–4: FAIL → implement → PASS (record `firstrun_*` shots). Step 5: commit.

### Task 5: Night view (Sleep)

**Files:** Create `ui/theme/night/NightTheme.kt`; Modify `HomeTheme.kt` (`ThemeId.NIGHT -> NightTheme`), `HomeUiState.kt` (`nextAlarmMs: Long? = null`), `HomeViewModel.kt` (ctor `nextAlarm: () -> Long? = { null }`, read on each state build), `HomeActivity.kt` (`AlarmManager.nextAlarmClock?.triggerTime`); Test `ui/theme/NightThemeTest.kt`.

Look (from mockup): bg `#0B0706`, ink `#D39A62`, muted `#9E7A5C`, tile `#1A100C`; clock hour and minute stacked, serif light 168 sp; "Alarm H:MM · X h Y min of sleep"; quiet line "Quiet until morning. Calls from starred contacts still ring." (STARRED) / "…Repeat callers still ring." / "…Only alarms." ; up to 3 pinned apps as tiles with glyph + label; dock phone only; per-Space search honoured; tap-to-close on open search.

- [ ] Step 1: tests — `alarmLineShowsTimeAndSleepLeft` (now 22:48, alarm 06:45 → "Alarm 6:45 · 7 h 57 min of sleep"); `noAlarmNoLine`; `tilesShowPinnedApps`; plus `SearchCloseTest`/`SpaceSearchTest` gain NIGHT automatically via `ThemeId.entries`.
- [ ] Step 2–4: FAIL → implement → PASS (shot `night_sleep`). Step 5: commit.

### Task 6: Focus session in Black text

**Files:** Modify `HomeUiState.kt` (`focus: FocusState? = null`, `data class FocusState(val totalMs: Long, val leftMs: Long, val endsAtMs: Long, val backTo: String?)`), `HomeViewModel.kt` (build from `space.focusMinutes`, `config.enteredAtMs`, clock; tick every 30 s while present; `onEndFocus()` → `controller.select(config.previousId ?: config.homeSpaceId)`), `HomeActions` (`onEndFocus()`), `BlackTheme.kt` (ring + texts), `Screens.kt` NoActions, `FirstRunScreen` InertActions; Tests `HomeViewModelTest`, `TextThemesScreenshotTest`.

Copy: "24:12" + "left · ends 11:30"; "Notifications are held. Everything else is resting until the timer ends." when quiet; link "end focus early"; when left ≤ 0: "Focus done" and "back to <previous Space name>".

- [ ] Step 1: tests — `focusCountsDownFromEntry`; `focusOverShowsDone` (leftMs == 0, never negative); `endFocusGoesBack`; `endFocusWithoutPreviousGoesHome`; UI `blackFocusShowsRing` (text "end focus early").
- [ ] Step 2–4: FAIL → implement → PASS. Step 5: commit.

### Task 7: Restyle Work, Family, Routine

**Files:** `MonoTheme.kt`, `GlassTheme.kt`, `ArtTheme.kt`, shared `ui/common/SearchBits.kt` (`SearchGlyph(color)`); Tests `IconThemesScreenshotTest`, `TextThemesScreenshotTest`.

- Mono: clock left-aligned 68 sp light; chip "Social apps pause N s" when `space.pauseRoles` contains SOCIAL (N = pauseSeconds); tiles 60 dp, radius 18, `#F7F6F3` on `#ECEAE5`; search pill with glyph.
- Glass: Space name in a glass pill; chip "Work mail hidden" when `hiddenRoles` has WORK_MAIL; pinned apps as a 2-column grid of glass tiles (glyph + 17 sp label, 92 dp tall); search with glyph.
- Art: search pill with glyph.

- [ ] Step 1: tests — `monoShowsPauseChip` ("Social apps pause 3 s"); `glassShowsHiddenMailChip` ("Work mail hidden"); `glassTilesShowPinned` ("Photos" displayed).
- [ ] Step 2–4: FAIL → implement → PASS; re-record all shots and look at each. Step 5: commit.

### Task 7b: Usage learner and suggestions

**Files:** Create `core/model/.../UsageLearner.kt`; Modify `LauncherConfig.kt` (`visits: List<SpaceVisit> = emptyList()`, `dismissedTips: Set<String> = emptySet()`), `SpaceController.kt` (append a visit on switch, prune to 14 days / 300), `apps/UsageReader.kt` (`spans(apps): List<UsageSpan>`), `ui/settings/SettingsViewModel.kt` + `SettingsScreen.kt` (Suggestions section), `ui/common/Overlays.kt` SpacePicker (`suggestions: Int` line), `HomeUiState` (`suggestionCount`); Tests `core/model/.../UsageLearnerTest.kt`, `UsageReaderTest` (spans), `SettingsViewModelTest` (apply/dismiss), a screenshot of Settings with suggestions.

**Interfaces:** `data class SpaceVisit(spaceId: String, atMs: Long)`; `data class UsageSpan(app: AppRef, kind: AppKind, startMs: Long, endMs: Long)`; `enum class TipKind { PIN, UNPIN, PAUSE }`; `data class Suggestion(kind, spaceId, spaceName, app: AppRef, appLabel, title, detail) { val id = "${kind.name.lowercase()}:$spaceId:${app.pkg}" }`; `UsageLearner.suggest(config, spans, labels: (AppRef) -> String, resolve: (Slot) -> AppRef?, now, zone): List<Suggestion>`; `UsageLearner.apply(config, s): LauncherConfig`.

Tests: pinSuggestedForFrequentApp, noPinWhenSeldom, noPinWhenFull, unpinSuggestedForUnusedPin, noUnpinWithoutEnoughTimeInSpace, pauseSuggestedForHeavySocial, dismissedNeverReturns, spanCountsForSpaceOnScreen, fallbackToTimeSlotBeforeFirstVisit, applyPinAddsFixedSlot, applyUnpinRemovesSlot, applyPauseAddsPauseApp, atMostFive; controller logsVisitOnSwitch, visitsPrunedTo14Days.

### Task 8: Ship
- [ ] `./gradlew test :app:recordRoborazziDebug assembleDebug lint` → BUILD SUCCESSFUL, 0 lint errors; update README screenshots; push; send the APK and screenshots.
