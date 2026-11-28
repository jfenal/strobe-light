# Strobe Light Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A new, from-scratch Android app that blinks the torch LED at a frequency set by two sliders (whole Hz 1-100, hundredths of Hz 0-99), showing both the target and the measured actual blink rate.

**Architecture:** The frequency math, the drift-free toggle scheduling, and the measured-rate calculation are each pure Kotlin with no Android dependency, so they get real JUnit tests. The camera/thread plumbing that actually drives the torch (`StrobeEngine`) composes those pure pieces but can't be meaningfully unit-tested without Android framework or hardware, so it's verified by compiling + manual on-device check. The UI is a single stateless Composable screen fed by a small UI-state holder in `MainActivity`; orientation is locked to portrait so there's no configuration-change/retained-state problem to solve.

**Tech Stack:** Kotlin 2.4.21, Jetpack Compose (Compose BOM 2026.11.01), AGP 9.5.3, Gradle 9.9.3, Camera2 (`android.hardware.camera2`), JUnit4 for unit tests.

**Spec:** The design doc is the conversation itself (short-form design per superpowers:brainstorming, approved by the human partner); there is no separate spec file.

## Global Constraints

- New repo at `~/dev/gh/strobe-light`, standalone — no dependency on Simple-Commons, no jitpack.
- `applicationId` / root package: `org.fenal.strobelight`.
- `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`.
- Build tool versions: Gradle `9.9.3`, AGP `9.5.3` (built-in Kotlin, no separate `org.jetbrains.kotlin.android` plugin), Kotlin `2.4.21` via `org.jetbrains.kotlin.plugin.compose` for the Compose compiler, Compose BOM `androidx.compose:compose-bom:2026.11.01`, `androidx.activity:activity-compose:1.13.0`.
- Local build environment: JDK 17 at `/tmp/jdk17`, Android SDK at `/tmp/android-sdk` (already has `platform-tools` and `build-tools;34.0.0`/`33.0.1`; this plan's Task 1 adds `platforms;android-36` and `build-tools;36.0.0`). `local.properties` must point `sdk.dir` at `/tmp/android-sdk`.
- Verification commands used throughout: `JAVA_HOME=/tmp/jdk17 ./gradlew test --console=plain` (unit tests) and `JAVA_HOME=/tmp/jdk17 ./gradlew assembleDebug --console=plain` (full build).
- Orientation locked to portrait (`android:screenOrientation="portrait"` on the single activity) — this is the deliberate simplification that avoids needing a `ViewModel`/retained-state layer for the engine object.
- Duty cycle fixed at 50%, not user-configurable.
- Sliders keep working while the strobe is running (live retarget), no Start/Stop restart required to change frequency.
- No automated instrumentation/UI tests — out of scope per the approved design (manual check only, flash hardware isn't emulated).

## Review Focus

- Boundary slider values (`unitsHz=1, hundredthsHz=0` → 1.00 Hz; `unitsHz=100, hundredthsHz=99` → 100.99 Hz) must not divide by zero or overflow the period calculation — covered by `TargetFrequencyTest` boundary cases.
- Changing the target frequency mid-strobe must not produce one abnormally long or zero-length half-cycle when the scheduler re-anchors to the new period — covered by a `PhaseAnchor` unit test.
- CAMERA permission revoked in system settings while the app is backgrounded must be re-checked on resume and must stop the engine if lost mid-strobe, not just be checked once at launch — verified by code review of `MainActivity`'s lifecycle handling plus manual device test (revoke permission while strobing, confirm it stops).
- A device that enumerates a camera ID list but reports `FLASH_INFO_AVAILABLE = false` for all of them must show the no-flash message, never call `setTorchMode` and crash — covered by `MainActivity`'s camera-id-selection logic being written to return `null` rather than throw, plus manual device test.
- Backgrounding/closing the app while the torch is on must turn it off and stop the engine thread (`onPause`/`onStop`), not leave the LED stuck on — verified by code review + manual device test (start strobe, press Home, confirm LED turns off).

---

### Task 1: Scaffold the Gradle project

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts` (root), `gradle.properties`, `.gitignore`
- Create: `gradle/wrapper/gradle-wrapper.properties`, `gradle/libs.versions.toml`
- Create: `local.properties` (gitignored, points at `/tmp/android-sdk`)

**Interfaces:** None yet — pure build-config scaffolding, no app module.

- [ ] **Step 1: Install the extra SDK packages this project needs into the existing local SDK**

Run: `JAVA_HOME=/tmp/jdk17 /tmp/android-sdk/cmdline-tools/latest/bin/sdkmanager --sdk_root=/tmp/android-sdk "platforms;android-36" "build-tools;36.0.0"`

- [ ] **Step 2: Write `settings.gradle.kts`** — `pluginManagement { repositories { gradlePluginPortal(); google(); mavenCentral() } }`, `dependencyResolutionManagement { repositories { google(); mavenCentral() } }` (no jitpack), `rootProject.name = "strobe-light"`, `include(":app")`.
- [ ] **Step 3: Write `gradle/libs.versions.toml`** with `[versions]` for `kotlin = "2.4.21"`, `agp = "9.5.3"`, `composeBom = "2026.11.01"`, `activityCompose = "1.13.0"`; `[libraries]` `compose-bom = { module = "androidx.compose:compose-bom", version.ref = "composeBom" }`, `compose-ui`, `compose-ui-tooling-preview`, `compose-material3` (no version — BOM-managed), `activity-compose = { module = "androidx.activity:activity-compose", version.ref = "activityCompose" }`, `core-ktx = { module = "androidx.core:core-ktx", version = "1.19.1" }`, `junit = { module = "junit:junit", version = "4.13.2" }`; `[plugins]` `android-application = { id = "com.android.application", version.ref = "agp" }`, `kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }`.
- [ ] **Step 4: Write root `build.gradle.kts`** applying `alias(libs.plugins.android.application) apply false` and `alias(libs.plugins.kotlin.compose) apply false`.
- [ ] **Step 5: Write `gradle.properties`** with `android.useAndroidX=true`, `org.gradle.jvmargs=-Xmx2g`.
- [ ] **Step 6: Write `.gitignore`** covering `.gradle/`, `build/`, `local.properties`, `.idea/`, `*.iml`.
- [ ] **Step 7: Write `local.properties`** with `sdk.dir=/tmp/android-sdk`.
- [ ] **Step 8: Generate the Gradle wrapper**

Run: `JAVA_HOME=/tmp/jdk17 gradle wrapper --gradle-version 9.9.3` (use the system/existing Gradle from Task/plan context in the earlier Flashlight session if `gradle` isn't on PATH — fall back to writing `gradle/wrapper/gradle-wrapper.properties` by hand with `distributionUrl=https\://services.gradle.org/distributions/gradle-9.9.3-bin.zip` and running `gradle wrapper` once that resolves).

- [ ] **Step 9: Verify Gradle itself runs**

Run: `JAVA_HOME=/tmp/jdk17 ./gradlew --version`
Expected: reports Gradle 9.9.3

- [ ] **Step 10: Commit**

```bash
cd ~/dev/gh/strobe-light
git init
git add -A
git commit -m "chore: scaffold Gradle project"
```

### Task 2: Scaffold the app module with a placeholder screen

**Files:**
- Create: `app/build.gradle.kts`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/kotlin/org/fenal/strobelight/MainActivity.kt` (placeholder: a `ComponentActivity` with `setContent { Text("Strobe Light") }`, nothing else yet)
- Create: `app/src/main/res/values/strings.xml` (`app_name`), minimal `res/mipmap-anydpi-v26` default adaptive icon (use AGP's default template icon, not a custom one — "nothing fancy")

**Interfaces:** None consumed yet. Produces the `:app` module other tasks add to.

- [ ] **Step 1: Write `app/build.gradle.kts`** — plugins `com.android.application` + `org.jetbrains.kotlin.plugin.compose`; `android { namespace = "org.fenal.strobelight"; compileSdk = 36; defaultConfig { applicationId = "org.fenal.strobelight"; minSdk = 26; targetSdk = 36; versionCode = 1; versionName = "1.0" }; buildFeatures { compose = true } }`; dependencies: `implementation(platform(libs.compose.bom))`, `implementation(libs.compose.ui)`, `implementation(libs.compose.material3)`, `implementation(libs.compose.ui.tooling.preview)`, `implementation(libs.activity.compose)`, `implementation(libs.core.ktx)`, `testImplementation(libs.junit)`.
- [ ] **Step 2: Write `AndroidManifest.xml`** — `<uses-permission android:name="android.permission.CAMERA"/>`, `<uses-feature android:name="android.hardware.camera.flash" android:required="false"/>`, single `<activity android:name=".MainActivity" android:exported="true" android:screenOrientation="portrait">` with the launcher intent-filter.
- [ ] **Step 3: Write the placeholder `MainActivity.kt`**
- [ ] **Step 4: Write `strings.xml`** with `app_name = "Strobe Light"`
- [ ] **Step 5: Build**

Run: `JAVA_HOME=/tmp/jdk17 ./gradlew assembleDebug --console=plain`
Expected: `BUILD SUCCESSFUL`, produces `app/build/outputs/apk/debug/app-debug.apk`

- [ ] **Step 6: Commit**

### Task 3: `TargetFrequency` — pure frequency math

**Files:**
- Create: `app/src/main/kotlin/org/fenal/strobelight/TargetFrequency.kt`
- Test: `app/src/test/kotlin/org/fenal/strobelight/TargetFrequencyTest.kt`

**Interfaces:**
- Produces: `data class TargetFrequency(val unitsHz: Int, val hundredthsHz: Int)` with `val hz: Double` and `val halfPeriodNanos: Long`, consumed by `StrobeEngine` (Task 6) and `MainActivity` (Task 8).

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun `50 and 0 is exactly 50 hz`() {
    assertEquals(50.0, TargetFrequency(50, 0).hz, 0.0001)
}

@Test fun `50 and 37 is 50point37 hz`() {
    assertEquals(50.37, TargetFrequency(50, 37).hz, 0.0001)
}

@Test fun `lowest boundary 1 and 0 is 1 hz with a 500ms half period`() {
    val f = TargetFrequency(1, 0)
    assertEquals(1.0, f.hz, 0.0001)
    assertEquals(500_000_000L, f.halfPeriodNanos)
}

@Test fun `highest boundary 100 and 99 is 100point99 hz`() {
    assertEquals(100.99, TargetFrequency(100, 99).hz, 0.0001)
}

@Test(expected = IllegalArgumentException::class)
fun `unitsHz of 0 is rejected`() { TargetFrequency(0, 0) }

@Test(expected = IllegalArgumentException::class)
fun `unitsHz of 101 is rejected`() { TargetFrequency(101, 0) }

@Test(expected = IllegalArgumentException::class)
fun `hundredthsHz of 100 is rejected`() { TargetFrequency(50, 100) }
```

- [ ] **Step 2: Run to verify they fail** (class doesn't exist yet)

Run: `JAVA_HOME=/tmp/jdk17 ./gradlew test --console=plain`
Expected: FAIL — unresolved reference `TargetFrequency`

- [ ] **Step 3: Implement `TargetFrequency`**

`init` block validates `unitsHz in 1..100` and `hundredthsHz in 0..99` via `require`. `val hz: Double get() = unitsHz + hundredthsHz / 100.0`. `val halfPeriodNanos: Long get() = (1_000_000_000.0 / hz / 2).toLong()`.

- [ ] **Step 4: Run to verify they pass**

Run: `JAVA_HOME=/tmp/jdk17 ./gradlew test --console=plain`
Expected: PASS

- [ ] **Step 5: Commit**

### Task 4: `PhaseAnchor` — drift-free toggle scheduling

**Files:**
- Create: `app/src/main/kotlin/org/fenal/strobelight/PhaseAnchor.kt`
- Test: `app/src/test/kotlin/org/fenal/strobelight/PhaseAnchorTest.kt`

**Interfaces:**
- Consumes: nothing (takes raw nanosecond longs, no dependency on `TargetFrequency`, so it's trivially testable).
- Produces: `class PhaseAnchor(startNanos: Long, halfPeriodNanos: Long)` with `fun next(): Long` (advances and returns the next absolute deadline) and `fun retarget(nowNanos: Long, newHalfPeriodNanos: Long)` (re-anchors to a new period starting from `nowNanos`), consumed by `StrobeEngine` (Task 6).

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun `successive deadlines advance by exactly the half period`() {
    val anchor = PhaseAnchor(startNanos = 1000L, halfPeriodNanos = 500L)
    assertEquals(1500L, anchor.next())
    assertEquals(2000L, anchor.next())
    assertEquals(2500L, anchor.next())
}

@Test fun `retargeting starts a fresh anchor from now, not from the old deadline`() {
    val anchor = PhaseAnchor(startNanos = 1000L, halfPeriodNanos = 500L)
    anchor.next() // 1500
    anchor.retarget(nowNanos = 9000L, newHalfPeriodNanos = 100L)
    assertEquals(9100L, anchor.next())
    assertEquals(9200L, anchor.next())
}
```

- [ ] **Step 2: Run to verify they fail**

Run: `JAVA_HOME=/tmp/jdk17 ./gradlew test --console=plain`
Expected: FAIL — unresolved reference `PhaseAnchor`

- [ ] **Step 3: Implement `PhaseAnchor`** — holds a mutable `currentDeadline` (starts at `startNanos`) and `halfPeriodNanos`; `next()` does `currentDeadline += halfPeriodNanos; return currentDeadline`; `retarget(nowNanos, newHalfPeriodNanos)` sets `halfPeriodNanos = newHalfPeriodNanos; currentDeadline = nowNanos`.
- [ ] **Step 4: Run to verify they pass**
- [ ] **Step 5: Commit**

### Task 5: `MeasuredFrequencyTracker` — rolling actual-rate calculation

**Files:**
- Create: `app/src/main/kotlin/org/fenal/strobelight/MeasuredFrequencyTracker.kt`
- Test: `app/src/test/kotlin/org/fenal/strobelight/MeasuredFrequencyTrackerTest.kt`

**Interfaces:**
- Produces: `class MeasuredFrequencyTracker(windowSize: Int = 5)` with `fun recordCycleStart(nowNanos: Long)` and `fun measuredHz(): Double?` (null until at least 2 samples recorded), consumed by `StrobeEngine` (Task 6) and read by `MainActivity` (Task 8) for display.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun `fewer than two samples yields no measurement`() {
    val tracker = MeasuredFrequencyTracker()
    assertNull(tracker.measuredHz())
    tracker.recordCycleStart(0L)
    assertNull(tracker.measuredHz())
}

@Test fun `two samples 20ms apart measure as 50hz`() {
    val tracker = MeasuredFrequencyTracker()
    tracker.recordCycleStart(0L)
    tracker.recordCycleStart(20_000_000L)
    assertEquals(50.0, tracker.measuredHz()!!, 0.001)
}

@Test fun `older samples are evicted beyond the window size`() {
    val tracker = MeasuredFrequencyTracker(windowSize = 2)
    tracker.recordCycleStart(0L)
    tracker.recordCycleStart(20_000_000L)
    tracker.recordCycleStart(40_000_000L)
    // only the last two samples (20ms, 40ms) remain -> still 50hz, but proves eviction via a non-50hz third jump:
    tracker.recordCycleStart(140_000_000L)
    assertEquals(10.0, tracker.measuredHz()!!, 0.001)
}
```

- [ ] **Step 2: Run to verify they fail**
- [ ] **Step 3: Implement `MeasuredFrequencyTracker`** using an `ArrayDeque<Long>` capped at `windowSize`; `measuredHz()` returns `(size - 1) / ((last - first) / 1e9)`.
- [ ] **Step 4: Run to verify they pass**
- [ ] **Step 5: Commit**

### Task 6: `StrobeEngine` — the camera/thread plumbing

**Files:**
- Create: `app/src/main/kotlin/org/fenal/strobelight/StrobeEngine.kt`

**Interfaces:**
- Consumes: `TargetFrequency.halfPeriodNanos` (Task 3), `PhaseAnchor.next()`/`retarget()` (Task 4), `MeasuredFrequencyTracker.recordCycleStart()`/`measuredHz()` (Task 5), `android.hardware.camera2.CameraManager.setTorchMode(cameraId, enabled)`.
- Produces: `class StrobeEngine(private val cameraManager: CameraManager, private val cameraId: String, private val onMeasuredHz: (Double?) -> Unit)` with `fun start(initial: TargetFrequency)`, `fun retarget(target: TargetFrequency)`, `fun stop()` — consumed by `MainActivity` (Task 8).

No unit test here — this class only does something observable through real camera hardware and a real thread, which this environment can't exercise. Verified by: compiling cleanly, a code-review pass against the Review Focus items above, and the manual on-device check in Task 9.

- [ ] **Step 1: Implement `StrobeEngine`** — an `@Volatile` `currentTarget: TargetFrequency` field updated by `retarget()`; a single background `Thread` started by `start()` that loops while a `@Volatile running` flag is true: read `currentTarget`, if it changed since the last iteration call `phaseAnchor.retarget(System.nanoTime(), currentTarget.halfPeriodNanos)`; set torch on, `tracker.recordCycleStart(System.nanoTime())`, call `onMeasuredHz(tracker.measuredHz())`, sleep until `phaseAnchor.next()` (busy-wait or `LockSupport.parkNanos` on the remaining nanos, clamped to >= 0); set torch off; sleep until `phaseAnchor.next()` again. `stop()` sets `running = false`, calls `cameraManager.setTorchMode(cameraId, false)`, and joins the thread with a short timeout so the LED is guaranteed off before `stop()` returns.
- [ ] **Step 2: Build**

Run: `JAVA_HOME=/tmp/jdk17 ./gradlew assembleDebug --console=plain`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Commit**

### Task 7: Compose UI

**Files:**
- Create: `app/src/main/kotlin/org/fenal/strobelight/StrobeUiState.kt`
- Create: `app/src/main/kotlin/org/fenal/strobelight/ui/StrobeScreen.kt`
- Create: `app/src/main/kotlin/org/fenal/strobelight/ui/theme/Theme.kt` (default Material3 `lightColorScheme`/`darkColorScheme`, no custom branding)

**Interfaces:**
- Produces: `data class StrobeUiState(val unitsHz: Int, val hundredthsHz: Int, val measuredHz: Double?, val isRunning: Boolean, val permissionGranted: Boolean, val torchAvailable: Boolean)` and `@Composable fun StrobeScreen(state: StrobeUiState, onUnitsChange: (Int) -> Unit, onHundredthsChange: (Int) -> Unit, onStartStopClick: () -> Unit, onRequestPermission: () -> Unit)`, consumed by `MainActivity` (Task 8). `StrobeScreen` is pure UI — no camera or threading code — so it's previewable and easy to eyeball without a device.

- [ ] **Step 1: Write `StrobeUiState`**
- [ ] **Step 2: Write `StrobeScreen`** — when `!permissionGranted`: a message plus a "Grant camera permission" button calling `onRequestPermission`. When `permissionGranted && !torchAvailable`: a plain "This device has no flash" message, no controls. Otherwise: a `Slider` for `unitsHz` (`valueRange = 1f..100f`, `steps` for integer stops, `onValueChange` calling `onUnitsChange`), a `Slider` for `hundredthsHz` (`valueRange = 0f..99f`), a `Text` showing the target frequency (`"%.2f Hz".format(unitsHz + hundredthsHz / 100.0)`), a `Text` showing `state.measuredHz?.let { "Measured: %.2f Hz".format(it) } ?: "Measured: --"`, and a `Button` toggling label "Start"/"Stop" calling `onStartStopClick`.
- [ ] **Step 3: Write a `@Preview` composable** rendering `StrobeScreen` with a fixed sample `StrobeUiState`, to sanity-check layout without a device.
- [ ] **Step 4: Write `Theme.kt`**
- [ ] **Step 5: Build**

Run: `JAVA_HOME=/tmp/jdk17 ./gradlew assembleDebug --console=plain`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 6: Commit**

### Task 8: Wire `MainActivity`

**Files:**
- Modify: `app/src/main/kotlin/org/fenal/strobelight/MainActivity.kt` (replace the Task 2 placeholder)

**Interfaces:**
- Consumes: `StrobeEngine` (Task 6), `StrobeUiState`/`StrobeScreen` (Task 7), `TargetFrequency` (Task 3).
- Produces: the finished app entry point — nothing else depends on it.

- [ ] **Step 1: Implement camera-id selection** — a private function `findFlashCameraId(cameraManager: CameraManager): String?` iterating `cameraManager.cameraIdList`, returning the first id whose `CameraCharacteristics.FLASH_INFO_AVAILABLE == true`, or `null` if none (covers the Review Focus no-flash case — never throws).
- [ ] **Step 2: Implement permission handling** — `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` wired to a `mutableStateOf(ContextCompat.checkSelfPermission(...) == PERMISSION_GRANTED)`; re-check the permission in `onResume()` (via `LocalLifecycleOwner` `DisposableEffect` observing `Lifecycle.Event.ON_RESUME`) and, if it was revoked while the engine was running, call `engine.stop()` and update state (covers the Review Focus permission-revoked case).
- [ ] **Step 3: Hold slider state** with `rememberSaveable { mutableStateOf(50) }` / `mutableStateOf(0)` for `unitsHz`/`hundredthsHz` (defaults to 50.00 Hz), and `mutableStateOf<Double?>(null)` for `measuredHz`, `mutableStateOf(false)` for `isRunning`.
- [ ] **Step 4: Construct `StrobeEngine`** once `findFlashCameraId` returns non-null, using `(getSystemService(CAMERA_SERVICE) as CameraManager)`; wire `onStartStopClick` to call `engine.start(TargetFrequency(unitsHz, hundredthsHz))` / `engine.stop()` and flip `isRunning`; wire slider `onChange` callbacks to also call `engine.retarget(...)` when `isRunning` is true.
- [ ] **Step 5: Override `onPause()`** to call `engine.stop()` and set `isRunning = false` if running (covers the Review Focus backgrounding case) — restarting is left to the user pressing Start again, deliberately simple.
- [ ] **Step 6: `setContent { StrobeScreenTheme { StrobeScreen(...) } }`** wiring all the above into the `StrobeUiState`.
- [ ] **Step 7: Build**

Run: `JAVA_HOME=/tmp/jdk17 ./gradlew assembleDebug --console=plain`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 8: Commit**

```bash
git add -A
git commit -m "feat: wire MainActivity to the strobe engine and UI"
```

### Task 9: Full verification and manual on-device check

- [ ] **Step 1: Run the full unit test suite**

Run: `JAVA_HOME=/tmp/jdk17 ./gradlew test --console=plain`
Expected: all `TargetFrequencyTest`, `PhaseAnchorTest`, `MeasuredFrequencyTrackerTest` cases pass

- [ ] **Step 2: Full release-shape build**

Run: `JAVA_HOME=/tmp/jdk17 ./gradlew assembleDebug --console=plain`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Check for a connected device**

Run: `adb devices`
If a device is listed: `adb install -r app/build/outputs/apk/debug/app-debug.apk`, then manually: grant the camera permission, confirm the torch blinks, drag both sliders while running and confirm the rate changes live, press Home and confirm the LED turns off, reopen and confirm it still works.
If no device is listed: skip installing here and tell the human partner to run the same `adb install` command from their own machine with the S24 or S21 connected, plus the manual checks above.

- [ ] **Step 4: Commit** (only if Step 1-3 required fixes)
