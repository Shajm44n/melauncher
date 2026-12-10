# Stage 1: Core Spaces Launcher Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** An installable Android home-screen launcher with four themes, five built-in Spaces, a dock, several ways to switch Spaces, per-Space apps, wallpaper and quiet notifications, a pause screen, first run, an editor and backup.

**Architecture:** Three Gradle modules. `:core:model` (pure Kotlin) holds the data types, presets and app filtering. `:engine:switching` (pure Kotlin) holds the Space state machine. `:app` (Android, Compose) holds everything that touches the platform. Config is one serialisable `LauncherConfig` held in a DataStore JSON file. Themes implement a single `HomeTheme` interface and are chosen per Space.

**Tech Stack:** Kotlin 2.5.0, AGP 9.5.3, Gradle wrapper 9.9.3, JDK 21, Compose BOM 2026.12.00 (Material 3, material-icons-extended), kotlinx-serialization-json 1.13.0, DataStore 1.3.0, JUnit 4, Robolectric 4.18.1, Roborazzi 1.81.0 (Compose screenshots on the JVM). Dependency injection is a hand-written `AppContainer`, with no Hilt.

**Spec:** `docs/superpowers/specs/2026-12-10-spaces-launcher-design.md`

## Global Constraints

- minSdk 29, targetSdk 36, compileSdk 36. applicationId `io.shah.spaceslauncher`. The package root is the same. The app name (launcher label) is **Spaces**: `app_name = "Spaces"`. The repository stays `melauncher`.
- No permission prompts at first run, apart from the system "default Home" role dialog.
- Manifest permissions allowed in stage 1: `SET_WALLPAPER`, `ACCESS_NOTIFICATION_POLICY`, `QUERY_ALL_PACKAGES`, `VIBRATE`. No others. No `CALL_PHONE`, usage-stats, contacts or location permission.
- Built-in Spaces: Work, Family, Daily routine, Focus, Sleep. Home Space: Daily routine.
- Default dock: Phone, Messages, Camera, plus one user choice. Phone is always slot 1.
- Dock overrides: Sleep has Phone, Alarm, Audiobook. Focus has Phone and Timer. (Drive is stage 2.)
- Pause: 5 s in Focus and Sleep, 3 s elsewhere. It never blocks.
- A hidden app appears in search only when the query equals its label exactly (case-insensitive, trimmed).
- A role that resolves to no installed app leaves its slot empty. Never guess.
- The last remaining Space can't be deleted.
- There's no sideways one-finger swipe on home. The three-finger horizontal swipe works on home only.
- Screenshot size for checks: 412×884 dp, xxhdpi.
- Copy rule: say "Space", never "mode" or "profile". Use sentence case in the UI.

## Review Focus

1. **An app that's pinned, docked or hidden gets uninstalled:** its slot shows empty and nothing crashes. The config keeps the ref until the user edits it. Covered in Task 5 by `catalogDropsUninstalledAppFromResolvedSlots`.
2. **The user changes Do Not Disturb by hand while in a quiet Space:** on leaving, we restore the earlier filter only if the current filter is still the one we set. Covered in Task 10 by `leavingQuietSpaceDoesNotOverrideUserChange`.
3. **DND access is revoked after a quiet Space was set up:** switching still works, a hint shows once, and nothing crashes. Covered in Task 10 by `quietSpaceWithoutAccessSwitchesAndReportsHint`.
4. **An import file is corrupt, foreign or from a newer version:** it's rejected with a message, and the current config is unchanged. Covered in Task 4 by `importRejectsGarbageAndKeepsConfig` and `importRejectsNewerSchema`.
5. **Apps in a work profile or Samsung Secure Folder, and two apps with the same label:** an app is identified by package + activity + user, and launches in the right profile. Covered in Task 5 by `refsDistinguishSameComponentAcrossUsers`, and in Task 2 by `filterKeepsBothAppsWithSameLabel`.

---

## File structure

```
settings.gradle.kts, build.gradle.kts, gradle/libs.versions.toml, gradlew*
docs/BUILDING.md                         SDK setup + install on phone
core/model/src/main/kotlin/.../model/
  LauncherConfig.kt                      all config types (serialisable)
  Presets.kt                             built-in Spaces, roles, docks
  AppFilter.kt                           visible list + search rules
engine/switching/src/main/kotlin/.../switching/
  SpaceSwitcher.kt                       current Space state machine
app/src/main/
  AndroidManifest.xml
  kotlin/.../
    App.kt, AppContainer.kt, HomeActivity.kt
    data/ConfigStore.kt, data/Backup.kt
    apps/AppCatalog.kt, apps/RoleResolver.kt, apps/IconLoader.kt
    effects/SpaceEffects.kt, effects/WallpaperApplier.kt, effects/QuietNotifications.kt
    ui/HomeViewModel.kt, ui/HomeHost.kt, ui/common/*.kt (Dock, SpaceName, PauseOverlay, SpacePicker, HeldCard)
    ui/theme/HomeTheme.kt, ui/theme/glass/*, ui/theme/black/*, ui/theme/mono/*, ui/theme/art/*
    ui/firstrun/FirstRunScreen.kt
    ui/editor/SpaceEditorScreen.kt, ui/settings/SettingsScreen.kt
    system/SpaceTileService.kt, system/SpaceShortcuts.kt, system/SwitchSpaceReceiver.kt
  res/xml/backup_rules.xml, data_extraction_rules.xml
```

---

### Task 1: Project skeleton that builds

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, the Gradle wrapper (9.9.3), `core/model/build.gradle.kts`, `engine/switching/build.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/kotlin/io/shah/spaceslauncher/HomeActivity.kt`, `docs/BUILDING.md`, `.gitignore`
- Test: `app/src/test/kotlin/.../HomeActivityTest.kt`

**Interfaces:**
- Produces: module paths `:core:model`, `:engine:switching`, `:app`; `HomeActivity` registered with `MAIN` + `HOME` + `DEFAULT` categories, `launchMode="singleTask"`, `stateNotNeeded="true"`, `excludeFromRecents="true"`, and a wallpaper-showing theme (`android:windowShowWallpaper=true`, transparent window background).

- [ ] **Step 1: Install the Android SDK in the container.** Download cmdline-tools from dl.google.com into `$HOME/android-sdk`, then run `sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"`. Write the same commands to `docs/BUILDING.md`, along with "install on phone: `adb install app/build/outputs/apk/debug/app-debug.apk`, or copy the APK to the phone and open it". Expected: `sdkmanager --list_installed` shows all three.
- [ ] **Step 2: Write the failing test** `homeActivityIsResolvedAsHome` (Robolectric). It queries `PackageManager.queryIntentActivities(Intent(ACTION_MAIN).addCategory(CATEGORY_HOME), 0)` and asserts a result whose `activityInfo.name` ends with `HomeActivity`.
- [ ] **Step 3: Run** `./gradlew :app:testDebugUnitTest`. Expected: a FAIL, or a compile error before the scaffold exists.
- [ ] **Step 4: Create the modules, version catalog and manifest.** `HomeActivity` shows `Text("Spaces")` for now. The JVM modules use `kotlin("jvm")` + serialization. `:app` depends on both.
- [ ] **Step 5: Run** `./gradlew test assembleDebug`. Expected: BUILD SUCCESSFUL, and `app/build/outputs/apk/debug/app-debug.apk` exists.
- [ ] **Step 6: Commit** "Scaffold launcher project".

### Task 2: Config model, presets and app filtering (`:core:model`)

**Files:**
- Create: `core/model/src/main/kotlin/io/shah/spaceslauncher/model/LauncherConfig.kt`, `Presets.kt`, `AppFilter.kt`
- Test: `core/model/src/test/kotlin/.../PresetsTest.kt`, `AppFilterTest.kt`, `ConfigJsonTest.kt`

**Interfaces:**
- Produces (all `@Serializable`):
  - `enum class ThemeId { GLASS, BLACK, MONO, ART }`
  - `enum class Role { PHONE, MESSAGES, CAMERA, MAIL, CALENDAR, CHAT, DOCS, PHOTOS, VIDEO_CALL, ALARM, TIMER, FITNESS, MUSIC, NEWS, AUDIOBOOK, BROWSER, MAPS }`
  - `data class AppRef(val pkg: String, val activity: String, val userSerial: Long = 0)`
  - `sealed interface Slot { data class ForRole(val role: Role) : Slot; data class Fixed(val app: AppRef) : Slot }`
  - `sealed interface WallpaperSpec { data object ThemeArt : WallpaperSpec; data class Photo(val fileName: String) : WallpaperSpec }`
  - `data class QuietRule(val enabled: Boolean = false, val allow: Allow = Allow.STARRED) { enum class Allow { NONE, STARRED, REPEAT_CALLERS } }`
  - `data class Space(val id: String, val name: String, val theme: ThemeId, val wallpaper: WallpaperSpec, val pinned: List<Slot>, val dockOverride: List<Slot>? = null, val hidden: Set<AppRef> = emptySet(), val hiddenRoles: Set<RoleGroup> = emptySet(), val hiddenAllExceptPinned: Boolean = false, val pauseApps: Set<AppRef> = emptySet(), val pauseRoles: Set<RoleGroup> = emptySet(), val pauseSeconds: Int = 3, val quiet: QuietRule = QuietRule(), val iconOverrides: Map<String, String> = emptyMap())`
  - `enum class RoleGroup { SOCIAL, WORK_MAIL }`. These are resolved to packages in `:app` (Task 5).
  - `data class LauncherConfig(val schema: Int = 1, val spaces: List<Space>, val currentId: String, val homeSpaceId: String, val dock: List<Slot>, val dockEnabled: Boolean = true, val threeFingerSwipe: Boolean = true, val firstRunDone: Boolean = false, val gestureHintShown: Boolean = false)`
  - `object Presets { fun builtIn(): List<Space>; fun defaultDock(userChoice: Slot? = null): List<Slot>; fun initialConfig(chosen: Set<String>, theme: ThemeId): LauncherConfig; const val HOME_SPACE_ID = "routine" }`
  - `object AppFilter { fun <T> visible(all: List<T>, space: Space, pinnedResolved: Set<AppRef>, hiddenPackages: Set<String>, ref: (T) -> AppRef): List<T>; fun <T> search(all: List<T>, space: Space, query: String, hiddenPackages: Set<String>, label: (T) -> String, ref: (T) -> AppRef): List<T> }`. `hiddenPackages` is `space.hiddenRoles` already resolved to packages by the caller (Task 5). An app is hidden if it's in `space.hidden`, its package is in `hiddenPackages`, or `hiddenAllExceptPinned` is set and it isn't pinned.
  - `fun Space.effectiveDock(config: LauncherConfig): List<Slot>` returns `dockOverride ?: config.dock`, with slot 1 forced to `ForRole(PHONE)`.

- [ ] **Step 1: Write failing tests.**
  - `builtInHasFiveSpacesInOrder`: the ids are `["work","family","routine","focus","sleep"]` and the names are `["Work","Family","Daily routine","Focus","Sleep"]`.
  - `presetThemesMatchSpec`: themes are MONO, GLASS, ART, BLACK, BLACK.
  - `presetPinnedRoles`: work = MAIL, CALENDAR, CHAT, DOCS; family = MESSAGES, PHOTOS, VIDEO_CALL; routine = ALARM, FITNESS, MUSIC, NEWS; focus = empty (the user picks 3); sleep = ALARM, AUDIOBOOK.
  - `quietAndPauseDefaults`: focus and sleep have `quiet.enabled == true` and `pauseSeconds == 5`; the others have false and 3. Work and sleep have `pauseRoles == setOf(SOCIAL)`. Family has `hiddenRoles == setOf(WORK_MAIL)`. Focus has `hiddenAllExceptPinned == true`.
  - `dockOverrides`: sleep = PHONE, ALARM, AUDIOBOOK; focus = PHONE, TIMER; the others are null. `defaultDock()` = PHONE, MESSAGES, CAMERA.
  - `effectiveDockAlwaysStartsWithPhone`: with config dock `[CAMERA, PHONE]`, the result's first slot is `ForRole(PHONE)` and there's no second PHONE.
  - `initialConfigKeepsOnlyChosenAndAppliesTheme`: `initialConfig(setOf("work","sleep"), ThemeId.GLASS)` gives 2 Spaces, both GLASS, with `currentId == "work"`. `homeSpaceId` is `"routine"` if chosen, otherwise the first chosen.
  - `initialConfigRejectsEmptyChoice`: throws `IllegalArgumentException`.
  - `searchFindsHiddenOnlyOnExactLabel`: hidden app "Instagram". Query "insta" doesn't find it; query "  instagram " finds it.
  - `searchMatchesVisibleBySubstring`: "cal" finds "Calendar" and "Calculator", sorted by label.
  - `visibleExcludesHiddenAndHonoursHiddenAllExceptPinned`.
  - `filterKeepsBothAppsWithSameLabel`: two refs that differ only by `userSerial` both stay.
  - `configRoundTripsThroughJson`: the built-in config encodes and decodes to an equal value. Unknown keys are ignored (`Json { ignoreUnknownKeys = true }` exposed as `ConfigJson.format`).
- [ ] **Step 2: Run** `./gradlew :core:model:test`. Expected: FAIL (unresolved references).
- [ ] **Step 3: Implement the types, `Presets`, `AppFilter`, `effectiveDock` and `object ConfigJson { val format: Json }`.** Search sorts by `label.lowercase()`.
- [ ] **Step 4: Run** `./gradlew :core:model:test`. Expected: PASS.
- [ ] **Step 5: Commit** "Add config model, presets and app filtering".

### Task 3: Space switching engine (`:engine:switching`)

**Files:**
- Create: `engine/switching/src/main/kotlin/io/shah/spaceslauncher/switching/SpaceSwitcher.kt`
- Test: `engine/switching/src/test/kotlin/.../SpaceSwitcherTest.kt`

**Interfaces:**
- Consumes: `LauncherConfig`, `Space` (Task 2).
- Produces: `object SpaceSwitcher { fun select(c: LauncherConfig, id: String): LauncherConfig; fun next(c: LauncherConfig): LauncherConfig; fun previous(c: LauncherConfig): LauncherConfig; fun delete(c: LauncherConfig, id: String): LauncherConfig; fun current(c: LauncherConfig): Space }`, and `class LastSpaceException : IllegalStateException`. Stage 3 adds the rules; keep this API stable.

- [ ] **Step 1: Write failing tests.**
  - `selectUnknownIdIsNoOp`.
  - `nextWrapsAround`: spaces [a, b, c] with current c; `next` gives a. `previous` from a gives c.
  - `nextWithOneSpaceIsNoOp`.
  - `deleteCurrentMovesToHomeSpace`: if the deleted Space is the home Space, the first remaining Space becomes both current and home.
  - `deleteLastSpaceThrows`: throws `LastSpaceException`.
  - `currentFallsBackWhenIdMissing`: with a stale `currentId`, `current` returns the home Space, or the first Space if the home Space is gone too.
- [ ] **Step 2: Run** `./gradlew :engine:switching:test`. Expected: FAIL.
- [ ] **Step 3: Implement** the pure functions over `config.copy(...)`.
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** "Add Space switching engine".

### Task 4: Config store and backup

**Files:**
- Create: `app/src/main/kotlin/.../data/ConfigStore.kt`, `data/Backup.kt`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`. Modify the manifest to add `android:fullBackupContent` and `android:dataExtractionRules`.
- Test: `app/src/test/kotlin/.../data/ConfigStoreTest.kt`, `BackupTest.kt`

**Interfaces:**
- Produces:
  - `class ConfigStore(context: Context) { val config: Flow<LauncherConfig?>; suspend fun update(transform: (LauncherConfig) -> LauncherConfig); suspend fun replace(config: LauncherConfig) }`. Null means first run hasn't been done. It's backed by `DataStore<LauncherConfig?>` with a JSON serializer in the file `config.json`.
  - `object Backup { fun export(config: LauncherConfig, photos: File, out: OutputStream); fun import(input: InputStream, photos: File): Result<LauncherConfig> }`. The format is a zip holding `config.json` and `photos/*`. Import fails with `BackupError.NotABackup`, `BackupError.NewerVersion` or `BackupError.Invalid` (no Spaces, or `currentId` not in Spaces).
  - The auto-backup rules include `files/datastore/config.json` and `files/wallpapers/`.

- [ ] **Step 1: Write failing tests.** `updatePersistsAcrossStoreInstances`, `exportImportRoundTrip` (config plus a wallpaper photo file), `importRejectsGarbageAndKeepsConfig` (random bytes give `NotABackup`, and the store still emits the old config), `importRejectsNewerSchema` (`schema = 99` gives `NewerVersion`), `importRejectsInvalidConfig`.
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*data*'`. Expected: FAIL.
- [ ] **Step 3: Implement.** On import, write photos to a temp directory, validate, then move them. Nothing is written to the store until validation passes.
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** "Add config store and backup".

### Task 5: Installed apps, roles and role groups

**Files:**
- Create: `app/src/main/kotlin/.../apps/AppCatalog.kt`, `apps/RoleResolver.kt`
- Test: `app/src/test/kotlin/.../apps/AppCatalogTest.kt`, `RoleResolverTest.kt`

**Interfaces:**
- Produces:
  - `data class InstalledApp(val ref: AppRef, val label: String, val user: UserHandle)`
  - `class AppCatalog(context: Context) { val apps: StateFlow<List<InstalledApp>>; fun launch(ref: AppRef, sourceBounds: Rect?): Boolean; fun resolve(slot: Slot, roles: RoleResolver): InstalledApp? }`. It uses `LauncherApps.getActivityList(null, user)` for every `UserManager.userProfiles`, and refreshes on `LauncherApps.Callback`. `userSerial` = `UserManager.getSerialNumberForUser`.
  - `class RoleResolver(context: Context, catalog: AppCatalog) { fun appFor(role: Role): InstalledApp?; fun packagesFor(group: RoleGroup): Set<String> }`
  - Role intents: PHONE `ACTION_DIAL`; MESSAGES `ACTION_SENDTO smsto:`; CAMERA `MediaStore.ACTION_IMAGE_CAPTURE`; MAIL `ACTION_SENDTO mailto:`; CALENDAR `CATEGORY_APP_CALENDAR`; BROWSER `ACTION_VIEW https://`; MAPS `ACTION_VIEW geo:0,0`; ALARM `AlarmClock.ACTION_SHOW_ALARMS`; TIMER `AlarmClock.ACTION_SET_TIMER`; MUSIC `CATEGORY_APP_MUSIC`; PHOTOS `CATEGORY_APP_GALLERY`. CHAT, DOCS, VIDEO_CALL, FITNESS, NEWS and AUDIOBOOK use an ordered package list in `RoleResolver`, for example CHAT → `com.whatsapp, org.telegram.messenger, com.google.android.apps.messaging`. The first installed package wins; none installed gives null.
  - RoleGroup SOCIAL → the installed subset of `com.instagram.android, com.facebook.katana, com.zhiliaoapp.musically, com.twitter.android, com.snapchat.android, com.google.android.youtube, com.reddit.frontpage`. WORK_MAIL → `com.microsoft.office.outlook, com.google.android.gm` only if MAIL isn't resolved to one of them, otherwise that one.
  - The default handler is preferred, through `resolveActivity(..., MATCH_DEFAULT_ONLY)`, before taking the first match.

- [ ] **Step 1: Write failing tests** (Robolectric, `ShadowLauncherApps` / `ShadowPackageManager`): `roleResolvesToDefaultHandler`, `roleWithNoAppReturnsNull` (AUDIOBOOK with nothing installed), `socialGroupContainsOnlyInstalled`, `catalogDropsUninstalledAppFromResolvedSlots` (remove the package, emit, `resolve(Fixed(ref))` returns null), `refsDistinguishSameComponentAcrossUsers`.
- [ ] **Step 2: Run.** Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** "Add app catalog and role resolution".

### Task 6: Icons

**Files:**
- Create: `app/src/main/kotlin/.../apps/IconLoader.kt`
- Test: `app/src/test/kotlin/.../apps/IconLoaderTest.kt`

**Interfaces:**
- Produces: `enum class IconStyle { MONO_LINE, FULL }`, `class IconLoader(context: Context, catalog: AppCatalog) { suspend fun load(app: InstalledApp, style: IconStyle, sizePx: Int): ImageBitmap }`, and `fun roleGlyph(role: Role): ImageVector` (Material Symbols outlined, from material-icons-extended).
- MONO_LINE order: (1) the role glyph if the app is a resolved role app; (2) on API 33+, `AdaptiveIconDrawable.monochrome`; (3) the full icon through a greyscale `ColorMatrix` (saturation 0) at 85% contrast. Results go in an LRU cache keyed by ref + style + size, holding at most 200 entries.
- **Designer's call, which narrows spec 5.5:** the stage 1 "first-party pack" is the role glyph set plus the monochrome-layer pipeline. Only Monochrome and the dock draw icons; the other themes are text-first.

- [ ] **Step 1: Write failing tests:** `monoUsesRoleGlyphForRoleApp`, `monoFallsBackToGreyscaleWhenNoMonochromeLayer` (every pixel has r == g == b ± 2), `cacheReturnsSameInstance`.
- [ ] **Step 2: Run.** Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** "Add icon loader".

### Task 7: Home state, theme contract, shared components and screenshot harness

**Files:**
- Create: `ui/HomeViewModel.kt`, `ui/HomeHost.kt`, `ui/theme/HomeTheme.kt`, `ui/common/Dock.kt`, `ui/common/SpaceName.kt`, `ui/common/SpacePicker.kt`, `ui/common/PauseOverlay.kt`, `ui/common/HeldCard.kt`, `AppContainer.kt`, `App.kt`. Modify `HomeActivity.kt`.
- Test: `app/src/test/kotlin/.../ui/HomeViewModelTest.kt`, `ui/ScreenshotRule.kt`

**Interfaces:**
- Consumes: Tasks 2–6.
- Produces:
  - `data class HomeUiState(val space: Space, val spaces: List<Space>, val pinned: List<InstalledApp?>, val dock: List<InstalledApp?>, val allApps: List<InstalledApp>, val query: String, val results: List<InstalledApp>, val pause: PauseState?, val held: HeldSummary?, val pickerOpen: Boolean, val hint: String?)`
  - `data class PauseState(val app: InstalledApp, val secondsLeft: Int)` and `data class HeldSummary(val spaceName: String, val minutes: Int)`
  - `class HomeViewModel(store, catalog, roles, effects: SpaceEffects, clock: () -> Long)` with `state: StateFlow<HomeUiState>` and `onAppTap(app)`, `onPauseCancel()`, `onPauseOpenNow()`, `onQuery(q)`, `onSelectSpace(id)`, `onNextSpace()`, `onPreviousSpace()`, `onOpenPicker()`, `onDismissHeld()`, `onHome()` (clears query, closes the picker and overlays).
  - `interface HomeTheme { @Composable fun Home(state: HomeUiState, actions: HomeActions); val tokens: ThemeTokens }`. `ThemeTokens(background: Color?, ink: Color, muted: Color, accent: Color, panel: Color, displayFont: FontFamily, bodyFont: FontFamily, iconStyle: IconStyle?)`. `HomeActions` is an interface that mirrors the ViewModel's `on*` methods. `fun themeFor(id: ThemeId): HomeTheme`.
  - Shared components take `ThemeTokens`, so the picker, pause screen and held card look native in every theme. **Designer's call:** these share one layout styled by the theme's tokens, rather than four separate layouts.
  - `ScreenshotRule`: Roborazzi with `@Config(qualifiers = "w412dp-h884dp-xxhdpi")`. It writes to `app/build/outputs/roborazzi/`. Fake `InstalledApp`s use labels Phone, Messages, Camera, Mail, Calendar, Chat, Photos, Music, Maps, Instagram.
- Behaviour pinned by tests: tapping an app in the Space's `pauseApps` or `pauseRoles` shows a pause with `pauseSeconds` and counts down once a second. "Open now" is enabled only at 0. Cancel launches nothing. Non-pause apps launch at once. When a Space has no pinned slots (Focus out of the box), home shows "Choose up to 3 apps for Focus" (with the Space's name), which opens the editor (Task 13). This is the action `onChooseApps()`.

- [ ] **Step 1: Write failing tests:** `pauseAppStartsCountdownWithSpaceSeconds` (focus gives 5), `pauseOpenOnlyAfterCountdown`, `pauseCancelLaunchesNothing`, `normalAppLaunchesImmediately`, `hiddenAppAppearsOnlyForExactSearch` (through the ViewModel), `unresolvedRoleLeavesNullSlot`, `onHomeClearsSearchAndPicker`, `emptyPinnedShowsChooseApps`, `pauseRoleAppliesToSocialPackages` (Instagram in Work pauses 3 s). Use a fake `SpaceEffects` and a test dispatcher.
- [ ] **Step 2: Run.** Expected: FAIL.
- [ ] **Step 3: Implement.** `HomeHost` takes the state, picks `themeFor(state.space.theme)`, and lays the PauseOverlay, SpacePicker and HeldCard over it. `HomeActivity.onNewIntent` with `CATEGORY_HOME` calls `onHome()`. A temporary theme renders a plain list until Tasks 8 and 9 land.
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** "Add home state, theme contract and shared components".

### Task 8: Glass and Black text themes

**Files:**
- Create: `ui/theme/glass/GlassTheme.kt`, `ui/theme/black/BlackTheme.kt`
- Test: `app/src/test/kotlin/.../ui/theme/TextThemesScreenshotTest.kt`

**Interfaces:**
- Consumes: `HomeTheme`, `HomeUiState`, `HomeActions` and the shared components (Task 7). Wallpaper bitmap: `WallpaperApplier.currentBitmap(space): ImageBitmap?` (Task 10). Until Task 10 lands, take it as a parameter of the composable.
- Visual targets are the mockups (sections 01 and 02) at https://claude.ai/artifact/MmU3VBBxxGcT9YEWYavwnG. Builders without access should follow spec 5.1.
- **Glass:** draws its own copy of the Space wallpaper (it can't read the system wallpaper). Panels use `Modifier.blur(22.dp)` over a cropped wallpaper region on API 31+, and fall back to `panel = white @ 16%` with no blur. Home shows the clock (Inter Light 68sp), date, the pinned list in a glass panel, the dock row and "Swipe up to search". Swipe up opens the search field with the keyboard and results in a glass panel.
- **Black:** `background = #000000`, ink `#EDEDED`, muted `#8A8A8A`. Lowercase app names at 34sp, a clock at 44sp, and "all apps →" at the bottom right. The all-apps list has letter headers. Pause apps are shown dimmed (`#5C5C5C`) with a small "pause" tag. **Sleep variant:** when `space.id == "sleep"`, ink is `#E8B892` (warm) at 80% alpha.

- [ ] **Step 1: Write failing screenshot tests:** `glassHome`, `glassSearch`, `blackHome`, `blackAllApps`, `blackSleepWarm`. Each records a Roborazzi image and asserts that a node with text "Messages" (Glass) or "messages" (Black) is displayed.
- [ ] **Step 2: Run** `./gradlew :app:recordRoborazziDebug`. Expected: FAIL (no themes).
- [ ] **Step 3: Implement both themes.**
- [ ] **Step 4: Run** `recordRoborazziDebug` and open the five PNGs. Expected: PASS, and the images match the mockups' layout.
- [ ] **Step 5: Commit** "Add Glass and Black text themes".

### Task 9: Monochrome and Art + clock themes

**Files:**
- Create: `ui/theme/mono/MonoTheme.kt`, `ui/theme/art/ArtTheme.kt`, `ui/theme/art/ArtGenerator.kt`
- Test: `.../ui/theme/IconThemesScreenshotTest.kt`, `.../ui/theme/art/ArtGeneratorTest.kt`

**Interfaces:**
- Produces: `object ArtGenerator { fun palette(hourOfDay: Int): ArtPalette; fun draw(scope: DrawScope, palette: ArtPalette, seed: Long) }` and `data class ArtPalette(val sky: List<Color>, val sun: Color, val lines: List<Color>, val ground: List<Color>)`. It's deterministic for the same seed and hour. Hours fall into four bands: 5–10 dawn, 10–17 day, 17–21 dusk, 21–5 night. `WallpaperApplier` uses the same generator to render the ThemeArt wallpaper.
- **Mono:** background `#E9E7E2`→`#D8D5CE`, a 4-column grid of 58dp rounded tiles (radius 18dp) with icons from `IconLoader` (MONO_LINE), and a clock with the date centred. While pressed, a tile fills accent `#2F7D5B` and its icon turns white. There's a search pill at the bottom.
- **Art:** full-bleed `ArtGenerator`, a serif clock at 92sp (bundle `Fraunces`, OFL, from Google Fonts as `res/font/fraunces.ttf`; if it can't be downloaded, use `FontFamily.Serif`) and the date in tracked capitals. Swipe up opens a sheet at 86% opacity with the app list.

- [ ] **Step 1: Write failing tests:** `paletteBandsByHour` (hours 6, 12, 19 and 23 give four distinct palettes; 6 and 7 give the same), `drawIsDeterministic` (draw twice to an `ImageBitmap` and compare pixels), screenshots `monoHome`, `monoPressed`, `artHome`, `artSheet`.
- [ ] **Step 2: Run.** Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `recordRoborazziDebug` and inspect. Expected: PASS.
- [ ] **Step 5: Commit** "Add Monochrome and Art themes".

### Task 10: Effects when the Space changes: wallpaper, quiet notifications, held summary

**Files:**
- Create: `effects/SpaceEffects.kt`, `effects/WallpaperApplier.kt`, `effects/QuietNotifications.kt`
- Test: `.../effects/QuietNotificationsTest.kt`, `WallpaperApplierTest.kt`, `SpaceEffectsTest.kt`

**Interfaces:**
- Produces:
  - `interface SpaceEffects { suspend fun onEnter(space: Space): EffectResult; suspend fun onLeave(space: Space, enteredAtMs: Long): HeldSummary? }` and `data class EffectResult(val hint: String?)`
  - `class WallpaperApplier(context) { suspend fun apply(space: Space); fun currentBitmap(space: Space): ImageBitmap? }`. `apply` renders ThemeArt (through `ArtGenerator`, at screen size) or decodes `files/wallpapers/<fileName>`. It sets both `FLAG_SYSTEM` and `FLAG_LOCK`, and skips the call if a hash of the source matches the last applied one (stored in SharedPreferences `fx`). It runs on `Dispatchers.Default`.
  - `class QuietNotifications(context) { fun hasAccess(): Boolean; fun requestAccessIntent(): Intent; fun enter(rule: QuietRule): Boolean; fun leave() }`. `enter` saves the current interruption filter as `prevFilter` and sets `INTERRUPTION_FILTER_PRIORITY` with a policy for calls and messages from the `allow` senders, alarms always allowed. It records `ourFilter`. `leave` restores `prevFilter` only if `currentInterruptionFilter == ourFilter`, and always clears the saved state.
  - `HeldSummary` comes back from `onLeave` when the Space was quiet and was entered at least 10 minutes earlier. The card text reads "You were in Focus for 1 h 20 min. Notifications were held. Pull down to see them." **Designer's call, correcting spec 5.4:** a count of other apps' notifications isn't possible without notification access, which is stage 2. So stage 1 shows the time spent and a pointer to the shade.

- [ ] **Step 1: Write failing tests** (Robolectric `ShadowNotificationManager`, `ShadowWallpaperManager`):
  - `enterSetsPriorityAndRemembersPrevious`
  - `leaveRestoresPrevious`
  - `leavingQuietSpaceDoesNotOverrideUserChange`: after `enter`, the user sets `INTERRUPTION_FILTER_ALL` by hand; `leave` keeps ALL
  - `quietSpaceWithoutAccessSwitchesAndReportsHint`: `onEnter` returns the hint "Allow Do Not Disturb access to keep Focus quiet" and throws nothing
  - `wallpaperSkipsWhenUnchanged`: two applies of the same Space make one `setBitmap` call
  - `wallpaperSetsHomeAndLock`
  - `heldSummaryOnlyAfterTenMinutes`
- [ ] **Step 2: Run.** Expected: FAIL.
- [ ] **Step 3: Implement**, and wire it into `HomeViewModel.onSelectSpace` / `onNext` / `onPrevious`. The order is `onLeave(old)` → persist the new current → `onEnter(new)`. A switch fires effects only when the id changes.
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** "Apply wallpaper and quiet notifications on Space change".

### Task 11: Ways to switch: picker, three-finger swipe, Quick Settings tile, shortcuts, intent

**Files:**
- Create: `system/SpaceTileService.kt`, `system/SpaceShortcuts.kt`, `system/SwitchSpaceReceiver.kt`, `ui/common/ThreeFingerSwipe.kt`. Modify the manifest, `HomeHost.kt` and `HomeViewModel.kt`.
- Test: `.../ui/common/ThreeFingerSwipeTest.kt`, `.../system/SwitchSpaceReceiverTest.kt`, `.../system/SpaceShortcutsTest.kt`

**Interfaces:**
- Produces:
  - `fun Modifier.threeFingerSwipe(enabled: Boolean, onLeft: () -> Unit, onRight: () -> Unit): Modifier`. It fires when exactly 3 pointers are down and their mean horizontal travel is ≥ 80dp, with horizontal travel more than twice the vertical. On a fire it calls `HapticFeedbackType.LongPress`. Left = next, right = previous.
  - The intent action `io.shah.spaceslauncher.action.SWITCH_SPACE` with extra `space_id: String`, handled by `SwitchSpaceReceiver` (exported, guarded by a signature-level custom permission in stage 1; opened up for the Samsung bridge in stage 4). It's also handled by `HomeActivity` for shortcuts.
  - `SpaceShortcuts.publish(context, spaces)` publishes one dynamic shortcut per Space (max 4, current first), each using the intent above. It's called whenever the config's Spaces change.
  - `SpaceTileService`: the label is "Space" and the subtitle is the current Space name. A tap calls `SpaceSwitcher.next`; a long press opens `HomeActivity` with `open_picker=true`.
  - The Space name at the top of each theme is a `SpaceName` composable; tapping it opens the `SpacePicker` sheet, which shows a card per Space with its theme tokens.
  - After the first run, the hint "Tip: swipe with three fingers to change Space" shows once, and `gestureHintShown` is then set.

- [ ] **Step 1: Write failing tests:** `threeFingerLeftCallsNext` (compose test injecting three pointers moving -120dp), `twoFingersDoNothing`, `mostlyVerticalDoesNothing`, `disabledDoesNothing`, `receiverSwitchesToKnownSpace`, `receiverIgnoresUnknownId`, `shortcutsPublishedForSpacesMaxFour`.
- [ ] **Step 2: Run.** Expected: FAIL.
- [ ] **Step 3: Implement**, and register the tile (`android.service.quicksettings.action.QS_TILE`, permission `BIND_QUICK_SETTINGS_TILE`) and the receiver in the manifest.
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** "Add Space picker, three-finger swipe, tile and shortcuts".

### Task 12: First run

**Files:**
- Create: `ui/firstrun/FirstRunScreen.kt`. Modify `HomeActivity.kt`.
- Test: `.../ui/firstrun/FirstRunTest.kt`

**Interfaces:**
- Consumes: `Presets.initialConfig` (Task 2), `ConfigStore.replace` (Task 4), `themeFor` tokens (Task 7).
- Shown when `ConfigStore.config` emits null. There are three steps:
  1. "Make Spaces your Home". The button calls `RoleManager.createRequestRoleIntent(ROLE_HOME)`, and "Skip" is allowed.
  2. "Pick your Spaces": five checkboxes, all ticked. "Next" is disabled when none are ticked.
  3. "Pick a look": four preview cards, each rendering that theme's `Home` at a small scale with fake data. Tapping one saves `initialConfig(chosen, theme)` with `firstRunDone = true`.
- No permission requests appear in this flow.

- [ ] **Step 1: Write failing tests:** `nextDisabledWithNoSpaces`, `finishingSavesChosenSpacesAndTheme` (untick Sleep, choose Black; the saved config has 4 Spaces, all BLACK), `noPermissionIntentsLaunched` (only the ROLE_HOME intent is started).
- [ ] **Step 2: Run.** Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** "Add first run".

### Task 13: Space editor and settings (including backup and DND access)

**Files:**
- Create: `ui/editor/SpaceEditorScreen.kt`, `ui/editor/SpaceEditorViewModel.kt`, `ui/settings/SettingsScreen.kt`
- Test: `.../ui/editor/SpaceEditorViewModelTest.kt`

**Interfaces:**
- Opened from a long press on the Space name and from the picker's "Edit" action. Settings are opened from the picker footer.
- **Basic (always visible):** name, theme (4 chips), wallpaper (Theme art, or a photo via `PickVisualMedia`, copied to `files/wallpapers/<uuid>.jpg` and downscaled to at most 2× screen size), pinned apps (reorder, add, remove, max 8), "Quiet notifications" switch.
- **More options (collapsed):** hidden apps; pause apps and pause seconds (1–10); who gets through (none, starred, repeat callers); dock for this Space (use the default or a custom one); icon override per app (choose a role glyph).
- Turning on Quiet without access shows an inline row: "Needs Do Not Disturb access. Allow". The button opens `requestAccessIntent()`.
- **Settings:** default dock (choose slot 4), dock on/off, three-finger swipe on/off, home Space, Add Space (blank or duplicate the current one), delete a Space (confirm; a `LastSpaceException` shows "Keep at least one Space"), Export backup (`CreateDocument("application/zip")`), Import backup (`OpenDocument`). An import error shows its message and changes nothing.
- `class SpaceEditorViewModel(store, spaceId)` with `rename`, `setTheme`, `setWallpaper`, `movePinned(from, to)`, `addPinned(slot)`, `removePinned(index)`, `toggleHidden(ref)`, `togglePause(ref)`, `setPauseSeconds(n)`, `setQuiet(enabled)`, `setAllow(a)`, `setDockOverride(list?)`, `delete()`. Each one updates through `ConfigStore.update`.

- [ ] **Step 1: Write failing tests:** `renameTrimsAndRejectsBlank`, `pinnedMaxEight`, `pauseSecondsClampedOneToTen`, `deleteLastShowsError`, `setDockOverrideNullRestoresDefault`, `dockOverrideKeepsPhoneFirst`.
- [ ] **Step 2: Run.** Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** "Add Space editor and settings".

### Task 14: Whole-app check and debug APK

**Files:**
- Modify: `docs/BUILDING.md` (on-phone test checklist), `README.md` (create: what it is, a screenshot of each theme, the install steps)
- Test: everything

- [ ] **Step 1: Run** `./gradlew test :app:recordRoborazziDebug assembleDebug lint`. Expected: BUILD SUCCESSFUL, no lint errors (warnings allowed), and 13 screenshots in `app/build/outputs/roborazzi/`.
- [ ] **Step 2: Inspect every screenshot by eye.** Text must not be clipped, the dock must show Phone first, and the Sleep variant must be warm. Fix anything wrong and re-run.
- [ ] **Step 3: Write the on-phone checklist** in `docs/BUILDING.md`: set as Home; pick 3 Spaces; switch with each of the four methods (name tap, three-finger swipe, QS tile, long-press shortcut); confirm the wallpaper changes on home and lock; check that Focus turns DND on and leaving restores it; check that Instagram pauses 5 s in Focus; check that hidden apps are found only by exact search; export, wipe app data, import.
- [ ] **Step 4: Commit** "Add README and phone checklist", and push the branch.
- [ ] **Step 5: Send the user** the debug APK and the theme screenshots.
