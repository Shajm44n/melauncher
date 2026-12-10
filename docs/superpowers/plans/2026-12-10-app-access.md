# Per-Space app access Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans (inline, as chosen earlier).

**Goal:** Each Space opens its apps in its own style (list, drawer, spiral, search only, wheel, tiles).
**Spec:** docs/superpowers/specs/2026-12-10-app-access-design.md

## Global Constraints
- Same toolchain as stages 2–3; minSdk 29. No new dependencies.
- Touch targets ≥ 48 dp; every app reachable by typing its name (except WHEEL, which lists every visible app).

## Review Focus
- A Space with 0 or 1 visible apps → every style shows an empty/one-item state without crashing → test per style.
- 300 installed apps → spiral and wheel stay responsive (only visible items composed) → spiral test with 300 apps.
- Query typed → results list replaces the style; clearing it brings the style back → test.
- Back/Home closes any style → existing onHome tests.
- Upgrade: configs without `appAccess` get the Space's default → model test.

### Task A1: Model, defaults, editor
Files: `LauncherConfig.kt` (`enum AppAccess`, `Space.appAccess`), `Presets.kt` (`accessFor(space)`), editor
(`setAppAccess`, "Open apps as"). Tests: `PresetsTest.accessDefaults`, `missingFieldGetsDefault`,
`SpaceEditorViewModelTest.setAppAccess`.

### Task A2: The six views
Files: `ui/access/AppAccessView.kt` (+ one file per style), `HomeHost.kt` draws it when the drawer is open; themes stop
drawing their own drawers. Tests: `AppAccessTest` (one per style: shows apps, tap opens, query shows results;
spiralWithManyApps; wheelSnapsAndOpens; listRailJumps), screenshots `access_<style>`.

### Task A3: Ship
`./gradlew test :app:recordRoborazziDebug assembleDebug lint`, README, push, send APK and screenshots.
