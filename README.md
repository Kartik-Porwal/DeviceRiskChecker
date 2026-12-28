# Device Risk Checker

An Android security library (`riskchecker`) and a Material 3 sample app (`samplehost`) written in **Java**. The library inspects device security settings and installed apps without `QUERY_ALL_PACKAGES`, computes a 0–100 risk score, and lets a host app search installed apps by friendly permission names.

## How to run

```bash
# 1. Build both modules and generate the AAR (riskchecker/build/outputs/aar/)
./gradlew assembleDebug

# 2. Run unit tests for permission mapping, risk scoring, and JSON serialization
./gradlew :riskchecker:testDebugUnitTest

# 3. Build and install the sample app on a connected device or emulator
./gradlew :samplehost:installDebug
```

## Project structure

- `settings.gradle.kts` — Registers the two Gradle modules (`:riskchecker` and `:samplehost`).
- `build.gradle.kts` — Root Gradle build script declaring the Android application and library plugins.
- `gradle.properties` — Shared Gradle JVM and AndroidX build flags.
- `gradle/libs.versions.toml` — Centralizes plugin and library versions (AGP 9.1.1, AndroidX, Material 3, JUnit, `org.json`).
- `gradle/wrapper/gradle-wrapper.properties` — Pins the Gradle wrapper to version `9.3.1`.
- `riskchecker/build.gradle.kts` — Library module configuration (`minSdk 26`, `compileSdk 36`, Java 17, `consumer-rules.pro`).
- `riskchecker/consumer-rules.pro` — R8/ProGuard keep rules preserving the library's public API when a host app enables minification.
- `riskchecker/src/main/AndroidManifest.xml` — Declares `<queries>` for Android 11+ package visibility (no `QUERY_ALL_PACKAGES`) and registers `RiskCheckerInitProvider`.
- `riskchecker/src/main/java/com/devicerisk/riskchecker/RiskChecker.java` — Public entry point exposing `scan(ScanCallback)`, `getAppsByPermissions(List<String>)`, `openAppSettings(String)`, and `observeAutoScan(ScanCallback)`.
- `riskchecker/src/main/java/com/devicerisk/riskchecker/ScanCallback.java` — Callback interface invoked on the main thread when a scan completes.
- `riskchecker/src/main/java/com/devicerisk/riskchecker/PermissionResult.java` — Immutable result holding matching `AppInfo` items and unrecognised `unknownLabels`.
- `riskchecker/src/main/java/com/devicerisk/riskchecker/AppInfo.java` — Immutable app model (`appName`, `packageName`, `icon`, `matchedLabels`, `isSystemApp`, and `grantedLabels`).
- `riskchecker/src/main/java/com/devicerisk/riskchecker/Finding.java` — Immutable security finding model (`id`, `severity`, `title`, `details`).
- `riskchecker/src/main/java/com/devicerisk/riskchecker/RiskReport.java` — Immutable scan report with `toJson()` implemented using Android's built-in `org.json`.
- `riskchecker/src/main/java/com/devicerisk/riskchecker/PermissionMapper.java` — Pure Java mapper that normalizes friendly names, accepts full `android.permission.*` names, tracks `unknownLabels`, and checks grant flags.
- `riskchecker/src/main/java/com/devicerisk/riskchecker/RiskScorer.java` — Pure Java scorer implementing `100 - 30*HIGH - 15*MEDIUM - 5*LOW`, clamped at `0`.
- `riskchecker/src/main/java/com/devicerisk/riskchecker/DeviceChecks.java` — Runs Developer Options, USB Debugging, Screen Lock, Accessibility Apps, Overlay Apps, plus bonus Root (`su`) and Emulator checks.
- `riskchecker/src/main/java/com/devicerisk/riskchecker/RiskCheckerInitProvider.java` — Non-exported `ContentProvider` that starts a background scan automatically when the host app process launches.
- `riskchecker/src/test/java/com/devicerisk/riskchecker/PermissionMapperTest.java` — Unit tests for friendly-name normalization, table mapping, full permissions, unknowns, duplicates, and grant flags.
- `riskchecker/src/test/java/com/devicerisk/riskchecker/RiskScorerAndReportTest.java` — Unit tests for the score formula, 0-floor clamping, and exact `toJson()` output.
- `samplehost/build.gradle.kts` — Sample app configuration (`minSdk 26`, `targetSdk 36`, `compileSdk 36`, ViewBinding, release R8 minification).
- `samplehost/proguard-rules.pro` — Host app ProGuard rules file (library rules are pulled automatically via `consumer-rules.pro`).
- `samplehost/src/main/AndroidManifest.xml` — Clean host manifest with no permissions, `<queries>`, or providers added for the library.
- `samplehost/src/main/java/com/devicerisk/samplehost/MainActivity.java` — Hosts the **Scan device** flow, auto-scan observer, JSON preview dialog, quick-fill chips, background permission search, and tap-to-open App Info.
- `samplehost/src/main/java/com/devicerisk/samplehost/FindingsAdapter.java` — Binds severity-colored (`HIGH`, `MEDIUM`, `LOW`) finding cards.
- `samplehost/src/main/java/com/devicerisk/samplehost/AppsAdapter.java` — Binds app icon, name, package name, `System` tag, and matched permissions with `(Granted)` / `(Requested)` status.
- `samplehost/src/main/res/layout/` — Material 3 XML layouts (`activity_main.xml`, `item_finding.xml`, `item_app_info.xml`).
- `samplehost/src/main/res/values/` — Color palette, strings, and Material 3 light theme.
- `samplehost/src/main/res/drawable/` & `mipmap-anydpi-v26/` — Adaptive launcher icon and badge/placeholder drawables.

## What works and what does not

**How the app works:**
1. **Automatic & manual device scan:** When `samplehost` starts, `RiskCheckerInitProvider` triggers a background scan via `RiskChecker` without the app calling `scan()`. `MainActivity` observes the result with `RiskChecker.observeAutoScan(...)` and displays the score (0–100), risk badge, timestamp, and color-coded findings. Tapping **Scan device** runs a fresh scan on a background thread and updates the UI on the main thread, while **View JSON** shows the exact `RiskReport.toJson()` payload.
2. **Permission search:** Entering comma-separated friendly names (e.g. `Camera, sms, Camra`) or full `android.permission.*` names and tapping **Search** runs `getAppsByPermissions(...)` on a background executor. Known names are normalized to canonical labels (ignoring case and extra spaces), unknown names appear in a `"Not recognised: ..."` banner, and matching apps show their icon, package name, `System` badge if applicable, and `(Granted)` / `(Requested)` status. Tapping any app calls `openAppSettings(...)` to open its system App Info screen.

**What works:**
- All Part A and Part B requirements, all rules (R1–R8), and all 5 bonus items (unit tests, `consumer-rules.pro`, granted vs. requested badges, `DEVICE_ROOTED` and `RUNNING_ON_EMULATOR` LOW checks, and `RiskCheckerInitProvider` startup auto-scan).
- Verified `./gradlew assembleDebug` (generates `riskchecker/build/outputs/aar/riskchecker-debug.aar`) and `:riskchecker:testDebugUnitTest`.

**Limitations:**
- On a stock Android Emulator with no third-party apps installed, almost all visible apps matching permissions are pre-installed system apps, so `System` appears on all of them unless user apps are installed or tested on a physical phone.

## How AI helped

- **Tools I used:** Antigravity (AI coding assistant)
- **Two prompts I used (paste them as you typed them):**
  1. `"Build the :riskchecker Android library module in Java first with RiskChecker, ScanCallback, models, PermissionMapper, RiskScorer, and DeviceChecks, plus unit tests for mapping and scoring."`
  2. `"Now build :samplehost in Java using Material 3 to display the scan score, color-coded findings, background permission search with Granted/Requested status, and tap-to-open App Info."`
- **One thing the AI got wrong, and how I found and fixed it:**
  - Running `:riskchecker:testDebugUnitTest` failed to compile `RiskScorerAndReportTest.java` because the AI called `JSONObject.keySet()` and omitted `throws JSONException` (Android's `android.jar` `org.json` stub only provides `keys()` as `Iterator<String>` and declares `JSONException` as a checked exception). I fixed it with a `keysOf(JSONObject)` helper using `obj.keys()` and `throws JSONException`. Also, on the emulator, `RecyclerView` inside `NestedScrollView` intercepted vertical scroll gestures and `RiskCheckerInitProvider` finished on a background thread after `MainActivity.onCreate()`, leaving the initial score at `-- / 100`.
- **One part I wrote or changed myself without AI:**
  - In `MainActivity.java` and `activity_main.xml`, I switched `rvFindings` and `rvApps` to vertical `LinearLayout` containers (`llFindings` and `llApps`) inside `NestedScrollView`, added `ViewCompat.setOnApplyWindowInsetsListener` system-bar padding on `toolbar` and `nestedScrollView` for `targetSdk 36` edge-to-edge mode, and wired `RiskChecker.observeAutoScan(...)` in `onCreate()` / `onDestroy()` so the startup scan populates the UI automatically.

## Questions

1. **Which apps can your library NOT see on Android 11 and newer, and why?**
   Android 11 (API 30+) enforces package visibility filtering, so without `QUERY_ALL_PACKAGES` an app only sees packages matching `<queries>` in its merged manifest (plus a small set of default system packages). Because `riskchecker/src/main/AndroidManifest.xml` queries `MAIN`/`LAUNCHER`, `AccessibilityService`, `IMAGE_CAPTURE`, `DIAL`, `SENDTO (smsto)`, and `APPLICATION_DETAILS_SETTINGS`, the library **cannot** see headless/background-only apps, helper plugins, or third-party services that do not declare a launcher activity or any of those intent filters.

2. **Which of your checks could give a false alarm on a normal person's phone? Why?**
   - **`DEVELOPER_OPTIONS_ON` / `USB_DEBUGGING_ON`**: Power users or developers who enabled Developer options for animation speed or ADB debugging trigger MEDIUM findings even on a normal personal device.
   - **`OVERLAY_APPS`**: Many everyday apps (WhatsApp, Messenger, Truecaller, screen recorders, blue-light filters) declare `SYSTEM_ALERT_WINDOW` in their manifest even when the user has never granted them overlay access, so checking requested permissions can flag benign apps.
   - **`ACCESSIBILITY_APPS`**: Legitimate accessibility tools (TalkBack alternatives, password managers, voice/automation assistants) trigger a HIGH finding.
   - **`DEVICE_ROOTED` / `RUNNING_ON_EMULATOR` (bonus)**: `su` path checks can false-positive on custom/userdebug builds, and `RUNNING_ON_EMULATOR` always triggers during emulator testing.

3. **If one check throws an exception, what happens in your code? Point to the lines.**
   Each check runs inside `runCheckSafely(...)` in [RiskChecker.java](riskchecker/src/main/java/com/devicerisk/riskchecker/RiskChecker.java):
   - `runScanInternal()` (lines **168–189**) invokes `addFindingIfPresent(...)` for each of the 7 checks independently, then calculates the score.
   - `addFindingIfPresent(...)` (lines **191–196**) delegates to `runCheckSafely(...)` and appends any non-null finding to `findings`.
   - `runCheckSafely(...)` (lines **198–212**) wraps `check.run()` in `try` (line **199**) and `catch (Exception e)` (line **201**). If a check throws, it returns a `Finding` with id `"CHECK_FAILED"`, severity `"LOW"`, title `"Security check failed"`, and `details` containing the check name and exception reason (lines **206–211**), while all remaining checks still run and the main-thread callback still fires.

## Video
* https://drive.google.com/file/d/18b6wnM6BhEloKJeDMti42cfSlHxJr-YC/view?usp=sharing