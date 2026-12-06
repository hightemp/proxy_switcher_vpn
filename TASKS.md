# Proxy Switcher VPN Tasks

Status legend: `pending`, `in_progress`, `done`, `blocked`.

Execution rule: keep each task small. Before changing code, read `AGENTS.md`, `PRD.md`, and only the relevant task section. Treat `/home/hightemp/Projects/proxy_switcher/proxy_switcher` as read-only.

## Phase 0: Repository Bootstrap From Reference Project

### ✅ TASK-000: Document Current Baseline

- Status: done
- Goal: Capture the current new repository state before copying patterns from the reference project.
- Context files to inspect:
  - `settings.gradle.kts`
  - `build.gradle.kts`
  - `app/build.gradle.kts`
  - `gradle/libs.versions.toml`
  - `app/src/main/AndroidManifest.xml`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/AGENTS.md`
- Files likely to create/change:
  - `TASKS.md`
- Implementation notes:
  - Record that the new app currently contains a minimal Compose Android template.
  - Do not implement app code in this task.
  - Baseline captured on 2026-06-05: the new app is a minimal Android Compose template with one `MainActivity`, Material theme files, launcher resources, default unit/instrumented example tests, namespace/application id `com.hightemp.proxy_switcher_vpn`, minSdk 24, compileSdk/targetSdk 34, AGP 8.7.2, Kotlin 2.0.0, and no Hilt/Room/Navigation/VPN code yet.
  - Baseline smoke command `./gradlew assembleDebug` was run and failed before code changes in `:app:checkDebugAarMetadata` because current AndroidX versions in the template require compileSdk 35/36 and AGP 8.9.1+ while the project is on compileSdk 34 and AGP 8.7.2. This is left for TASK-010 build stack alignment.
- Acceptance criteria:
  - Baseline notes are added to the task status or implementation notes.
  - No application code is changed.
- Test/smoke commands:
  - `./gradlew assembleDebug`
- Dependencies:
  - none
- Estimated risk: low

### ✅ TASK-001: Compare Reference Project Structure

- Status: done
- Goal: Identify the minimal reference files/patterns to copy or adapt.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/build.gradle.kts`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/gradle/libs.versions.toml`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/MainActivity.kt`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/ui/screens/HomeScreen.kt`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/data/local/ProxyEntity.kt`
- Files likely to create/change:
  - `TASKS.md`
- Implementation notes:
  - Use targeted file reads. Do not scan the whole reference project unless needed.
  - List concrete files to adapt in later phases.
  - Reference comparison completed on 2026-06-05 with targeted reads only.
  - Build stack to adapt in TASK-010: `/home/hightemp/Projects/proxy_switcher/proxy_switcher/gradle/libs.versions.toml` -> `gradle/libs.versions.toml`, and `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/build.gradle.kts` -> `app/build.gradle.kts`, keeping this app's namespace/application id and avoiding release signing scope until TASK-181.
  - App/Hilt wiring to adapt in TASK-011/TASK-030: `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/ProxySwitcherApp.kt` -> `app/src/main/java/com/hightemp/proxy_switcher_vpn/ProxySwitcherVpnApp.kt`; `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/MainActivity.kt` -> `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`.
  - Data patterns to adapt in TASK-020..TASK-022: reference `data/local/ProxyEntity.kt`, `ProxyDao.kt`, `AppDatabase.kt`, and `data/repository/ProxyRepository.kt` -> matching `com.hightemp.proxy_switcher_vpn` package paths.
  - UI patterns to adapt later: reference `HomeScreen.kt`, `ProxyListScreen.kt`, `AddEditProxyScreen.kt`, and `LogsScreen.kt` -> matching VPN screens. Do not copy `SystemProxyScreen.kt` as behavior; use it only as a layout reference for TASK-151 VPN diagnostics.
  - Foreground service reference to inspect later: `ProxyService.kt` may inform notification/lifecycle style, but its local proxy server and system proxy management must not be copied into VPN implementation.
- Acceptance criteria:
  - Later phases reference concrete source and destination files.
  - Reference project remains unchanged.
- Test/smoke commands:
  - none
- Dependencies:
  - TASK-000
- Estimated risk: low

## Phase 1: Branding/Package Rename/Project Setup

### ✅ TASK-010: Align Build Stack With Reference

- Status: done
- Goal: Add the reference app stack to the new project without changing app behavior.
- Context files to inspect:
  - `app/build.gradle.kts`
  - `gradle/libs.versions.toml`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/build.gradle.kts`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/gradle/libs.versions.toml`
- Files likely to create/change:
  - `app/build.gradle.kts`
  - `gradle/libs.versions.toml`
- Implementation notes:
  - Add Hilt, KSP, Room, Navigation Compose, Material icons.
  - Keep namespace/applicationId as `com.hightemp.proxy_switcher_vpn`.
  - Keep minSdk 24.
  - Completed on 2026-06-05: added Hilt, KSP, Room, Navigation Compose, and Material icons dependencies/plugins; aligned AndroidX versions with the reference stack to avoid the baseline AAR metadata failure; kept namespace/applicationId `com.hightemp.proxy_switcher_vpn` and minSdk 24.
  - Smoke command `./gradlew assembleDebug` passed.
- Acceptance criteria:
  - Gradle sync/build succeeds.
  - Hilt, Room, and Navigation dependencies are available.
- Test/smoke commands:
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-001
- Estimated risk: medium

### ✅ TASK-011: Add Application Class And Manifest Wiring

- Status: done
- Goal: Add Hilt application setup and required baseline manifest declarations.
- Context files to inspect:
  - `app/src/main/AndroidManifest.xml`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/AndroidManifest.xml`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/ProxySwitcherApp.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ProxySwitcherVpnApp.kt`
  - `app/src/main/AndroidManifest.xml`
- Implementation notes:
  - Use `@HiltAndroidApp`.
  - Do not add VPN service implementation yet beyond manifest placeholders required by later tasks.
  - Completed on 2026-06-05: added `ProxySwitcherVpnApp` with `@HiltAndroidApp`, wired it via `android:name`, and added baseline `INTERNET`, `FOREGROUND_SERVICE`, and `POST_NOTIFICATIONS` permissions without introducing VPN service code.
  - Smoke command `./gradlew assembleDebug` passed.
- Acceptance criteria:
  - App launches with Hilt application class.
  - No VPN code is implemented early.
- Test/smoke commands:
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-010
- Estimated risk: low

### ✅ TASK-012: Establish Package Structure

- Status: done
- Goal: Create package directories matching the reference architecture.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/AGENTS.md`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/local/`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/repository/`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/di/`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/`
- Implementation notes:
  - Add directories as part of real files in later tasks if empty directories are not tracked.
  - Do not create placeholder code with no consumer unless needed for build.
  - Completed on 2026-06-05: package layout is established as the destination map for upcoming real files. Empty directories are intentionally not tracked; `data/local`, `data/repository`, `di`, `data/settings`, `vpn/*`, `service`, `ui/screens`, `ui/viewmodel`, and `utils` will be created by their implementation tasks.
  - No placeholder code or broad reference copy was added.
- Acceptance criteria:
  - Future task file locations are clear.
  - No broad copy of reference code.
- Test/smoke commands:
  - none
- Dependencies:
  - TASK-010
- Estimated risk: low

## Phase 2: Data Model And Proxy Storage

### ✅ TASK-020: Implement Proxy Entity And DAO

- Status: done
- Goal: Store SOCKS5/HTTP/HTTPS proxies in Room.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/data/local/ProxyEntity.kt`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/data/local/ProxyDao.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/local/ProxyEntity.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/local/ProxyDao.kt`
- Implementation notes:
  - Include `ProxyType.HTTP`, `ProxyType.HTTPS`, `ProxyType.SOCKS5`.
  - Include optional auth fields.
  - Decide whether password is stored encrypted now or represented through a secure storage abstraction.
  - Completed on 2026-06-05: added `ProxyEntity`, `ProxyType`, and `ProxyDao` under `data/local`. Password storage remains a local Room field for now because no safer storage abstraction exists yet; the entity overrides `toString()` to redact username/password and avoid accidental credential logging.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed.
- Acceptance criteria:
  - Room entity and DAO compile.
  - DAO supports Flow list reads, id lookup, insert, update, delete.
  - Passwords are not logged by tests or toString usage.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-010
- Estimated risk: medium

### ✅ TASK-021: Implement AppDatabase And DI Module

- Status: done
- Goal: Provide Room database and DAO through Hilt.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/data/local/AppDatabase.kt`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/di/DatabaseModule.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/local/AppDatabase.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/di/DatabaseModule.kt`
- Implementation notes:
  - Use database name specific to this app, such as `proxy_switcher_vpn.db`.
  - Start at schema version 1.
  - Completed on 2026-06-05: added Room `AppDatabase` version 1 and Hilt `DatabaseModule` that provides `AppDatabase` and `ProxyDao` with database name `proxy_switcher_vpn.db`.
  - Smoke command `./gradlew assembleDebug` passed.
- Acceptance criteria:
  - Hilt can provide database and DAO.
  - Build succeeds with KSP.
- Test/smoke commands:
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-020
- Estimated risk: low

### ✅ TASK-022: Implement Proxy Repository

- Status: done
- Goal: Provide a thin repository layer around the DAO.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/data/repository/ProxyRepository.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/repository/ProxyRepository.kt`
- Implementation notes:
  - Keep style close to the reference repository.
  - Add selected proxy persistence only if this task remains small; otherwise defer to TASK-023.
  - Completed on 2026-06-05: added injectable `ProxyRepository` as a thin wrapper around `ProxyDao`; selected proxy persistence remains deferred to TASK-023.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Repository exposes proxy list Flow and CRUD methods.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-021
- Estimated risk: low

### ✅ TASK-023: Add App Settings Storage

- Status: done
- Goal: Persist selected proxy and privacy/logging settings.
- Context files to inspect:
  - `PRD.md`
  - reference project settings approach if one exists.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/settings/AppSettings.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/settings/SettingsRepository.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/di/SettingsModule.kt`
- Implementation notes:
  - Use DataStore unless the reference project has a safer established pattern.
  - Store selected proxy id, domain logging enabled, and privacy disclosure state.
  - Completed on 2026-06-05: reference app only has service-local `SharedPreferences`, so this app uses Preferences DataStore. Added `AppSettings`, `SettingsRepository`, and `SettingsModule`; selected proxy id is persisted, detailed domain/destination logging defaults off, and enabling it is gated by privacy disclosure acceptance.
  - Added unit tests for default privacy state, disclosure-gated sensitive logging, and repository recreation over the same settings store.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed.
- Acceptance criteria:
  - Settings are observable as Flow.
  - Selected proxy survives process restart.
  - Domain/destination logging defaults to disabled until disclosure is handled.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-022
- Estimated risk: medium

## Phase 3: VPN Permission And Foreground Service Skeleton

### ✅ TASK-030: Add VPN Permission Flow Contract

- Status: done
- Goal: Model the `VpnService.prepare()` permission flow without starting a real VPN yet.
- Context files to inspect:
  - `PRD.md` section 20.
  - Android `VpnService` documentation.
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/ui/screens/HomeScreen.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
- Implementation notes:
  - Use Activity Result API for VPN permission intent.
  - Keep UI state independent from real engine.
  - Completed on 2026-06-05: added `VpnViewModel` permission state and wired `MainActivity` to `VpnService.prepare()` with `ActivityResultContracts.StartActivityForResult`. The START VPN action requests permission when Android returns a permission intent, records permission results in UI state, and does not start a TUN, service, or sing-box engine.
  - Smoke command `./gradlew assembleDebug` passed.
- Acceptance criteria:
  - START action requests VPN permission when needed.
  - UI receives permission result.
  - No real TUN or sing-box start yet.
- Test/smoke commands:
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-023
- Estimated risk: medium

### ✅ TASK-031: Create Foreground Service Skeleton

- Status: done
- Goal: Add a foreground service shell for future VPN lifecycle.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/service/ProxyService.kt`
  - `app/src/main/AndroidManifest.xml`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnForegroundService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnRuntimeState.kt`
  - `app/src/main/AndroidManifest.xml`
- Implementation notes:
  - Start foreground notification promptly.
  - Add `ACTION_START`, `ACTION_STOP`, status broadcast or StateFlow bridge.
  - Do not implement TUN setup yet.
  - Completed on 2026-06-05: added `VpnForegroundService` with `ACTION_START`, `ACTION_STOP`, notification channel, persistent foreground notification, notification stop action, manifest declaration, and `VpnRuntimeState` StateFlow bridge. `MainActivity` starts the service only after VPN permission is granted and can send stop. No TUN or sing-box setup is implemented in this task.
  - Smoke command `./gradlew assembleDebug` passed.
  - Manual start/stop service smoke was not run because `adb devices` reported no connected device/emulator.
- Acceptance criteria:
  - Service starts and stops.
  - Notification appears.
  - Runtime state updates.
- Test/smoke commands:
  - `./gradlew assembleDebug`
  - Manual: start/stop service from UI on a device/emulator.
- Dependencies:
  - TASK-030
- Estimated risk: medium

### ✅ TASK-032: Add VpnService Subclass Skeleton

- Status: done
- Goal: Introduce the Android `VpnService` component without a full packet/core pipeline.
- Context files to inspect:
  - Android `VpnService` documentation.
  - `app/src/main/AndroidManifest.xml`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - `app/src/main/AndroidManifest.xml`
- Implementation notes:
  - Declare service with `android.permission.BIND_VPN_SERVICE`.
  - Keep lifecycle minimal and observable.
  - Decide whether this class also owns foreground notification or delegates to service abstraction.
  - Completed on 2026-06-05: added inert `ProxyVpnService` subclass with revoke handling and declared it in the manifest with `android.permission.BIND_VPN_SERVICE` and the `android.net.VpnService` intent filter. Foreground notification remains delegated to `VpnForegroundService` from TASK-031; no TUN setup is implemented.
  - Smoke command `./gradlew assembleDebug` passed.
  - Manual VPN permission dialog smoke was not run because `adb devices` reported no connected device/emulator.
- Acceptance criteria:
  - Android recognizes the VPN service.
  - Permission flow can target this service.
- Test/smoke commands:
  - `./gradlew assembleDebug`
  - Manual: Android VPN permission dialog appears.
- Dependencies:
  - TASK-031
- Estimated risk: medium

## Phase 4: VPN Engine Abstraction

### ✅ TASK-040: Define Engine Interfaces And Fake Engine

- Status: done
- Goal: Create testable engine interfaces before native/sing-box integration.
- Context files to inspect:
  - `PRD.md` sections 9, 10, 17, 18.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/engine/VpnEngine.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/engine/VpnEngineState.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/engine/FakeVpnEngine.kt`
- Implementation notes:
  - Model start, stop, status Flow, logs Flow, counters Flow, and last error.
  - Include selected proxy and generated config in start request.
  - Completed on 2026-06-05: added `VpnEngine`, `VpnEngineStartRequest`, command result types, state/log/counter models, redacted `SelectedProxySummary`, and `FakeVpnEngine` with running/stopped/error simulation.
  - Added unit tests for successful start, stop/reset, configured start failure, runtime error, and credential redaction from fake engine logs.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Fake engine can simulate running, stopped, and error states.
  - Unit tests cover state transitions.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-032
- Estimated risk: low

### ✅ TASK-041: Define TUN Session Model

- Status: done
- Goal: Model Android TUN configuration and lifecycle independent from sing-box.
- Context files to inspect:
  - Android `VpnService.Builder` documentation.
  - `PRD.md` sections 9 and 14.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/tun/TunConfig.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/tun/TunSession.kt`
- Implementation notes:
  - IPv4-only MVP.
  - Capture route strategy and DNS route strategy explicitly.
  - Include fields needed by sing-box integration.
  - Completed on 2026-06-05: added pure Kotlin `TunConfig`, `TunAddress`, `TunRoute`, DNS route strategy, IPv6 unsupported mode, and immutable `TunSession` lifecycle model. Defaults capture IPv4 `0.0.0.0/0`, include proxy-safe DNS intent, and keep IPv6 routes empty/unsupported.
  - Added unit tests for IPv4-only defaults, IPv6 unsupported state, proxy-safe DNS strategy, and session state transitions.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Tun config can be created without platform side effects.
  - Unit tests validate IPv4-only defaults and IPv6 unsupported state.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-040
- Estimated risk: medium

## Phase 5: SPIKE-001 sing-box Android Embedding Validation

### ✅ SPIKE-001: Validate sing-box Android Embedding

- Status: done
- Goal: Verify whether and how sing-box can be embedded or run in this app.
- Context files to inspect:
  - `PRD.md` sections 10, 21, 22.
  - `tmp/sing-box`
  - `tmp/sing-box-for-android`
  - `tmp/sing-box-for-android/third_party/termux-app`
  - Android `VpnService` and `protect()` documentation.
- Files likely to create/change:
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - `TASKS.md`
  - optional throwaway prototype files under a clearly named spike/prototype path.
- Implementation notes:
  - This spike must be completed before full VPN implementation tasks.
  - Validate required ABIs: `arm64-v8a`, `x86_64`, optionally `armeabi-v7a`.
  - Compare embedding as Android library, native/JNI library, and embedded binary.
  - Validate how outbound sockets are protected from VPN loops.
  - Validate how logs/statistics/events are collected.
  - Validate license obligations.
  - Source-level validation documented on 2026-06-05 in `docs/spikes/SPIKE-001-sing-box-android.md`.
  - Recommended approach is embedded sing-box `libbox.aar`, with Android `VpnService` providing TUN fd and `protect(fd)` through libbox `PlatformInterface`.
  - Runtime validation completed on 2026-06-05 with an ignored prototype under `build/spike-singbox/prototype`.
  - Built `libbox-amd64.aar` and `libbox-android-all.aar`; the all-ABI artifact contains `armeabi-v7a`, `arm64-v8a`, `x86`, and `x86_64` `libbox.so` entries.
  - Emulator proof on `Medium_Phone_API_35` validated `VpnService` TUN start/stop, `VpnService.protect(fd)`, SOCKS5 outbound, HTTP outbound, HTTPS proxy outbound, DNS hijack plus DoH through the selected proxy, and UDP/443 `reject(drop)`.
  - Production implementation must include a non-VPN default-interface monitor for libbox, filter or normalize IPv6 zone-bearing interface prefixes, keep MVP IPv4-only, and explicitly handle Android Private DNS / DoT attempts to the TUN DNS address.
- Acceptance criteria:
  - Documented recommended embedding approach.
  - Documented build steps and artifacts.
  - Proof of `VpnService` plus sing-box TUN start/stop.
  - Proof of SOCKS5 outbound.
  - Proof of HTTP outbound.
  - Proof of HTTPS proxy outbound using HTTP CONNECT over TLS.
  - Proof of DNS through proxy.
  - Proof of UDP/443 block behavior.
  - Proof or limitation note for logs/statistics access.
  - GPL/license conclusion recorded.
  - Follow-up tasks adjusted if the selected approach differs from current plan.
- Test/smoke commands:
  - `./gradlew assembleDebug`
  - Manual device/emulator VPN start/stop.
  - Manual SOCKS5/HTTP/HTTPS proxy verification.
  - Manual DNS leak check.
  - Manual UDP/443/QUIC block check.
- Dependencies:
  - TASK-040
  - TASK-041
- Estimated risk: high

## Phase 6: sing-box Config Generator

### ✅ TASK-060: Create Config Model And Serializer

- Status: done
- Goal: Generate sing-box config from Kotlin models.
- Context files to inspect:
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - sing-box config documentation.
  - `PRD.md` sections 10, 11, 12, 13.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfig.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGenerator.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGeneratorTest.kt`
- Implementation notes:
  - Use a structured JSON serializer if available.
  - Include secret masking helper.
- Acceptance criteria:
  - Valid JSON config generated for fake selected proxy.
  - Masked preview hides username/password where needed.
  - Unit tests cover config shape.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - SPIKE-001
- Estimated risk: medium

### ✅ TASK-061: Generate TUN Inbound And Route Defaults

- Status: done
- Goal: Add MVP TUN inbound, IPv4 routing, and default route behavior to generated config.
- Context files to inspect:
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - sing-box TUN inbound docs.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGenerator.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGeneratorTest.kt`
- Implementation notes:
  - Keep IPv6 unsupported/disabled explicit.
  - Add route tags/constants for proxy, direct, block, and DNS.
  - Completed on 2026-06-05: generated config now includes the spike-validated TUN inbound (`172.19.0.1/30`, `172.19.0.2`, `auto_route`, `strict_route`, `gvisor`) and top-level route defaults with `final: "proxy"` plus `auto_detect_interface: true`.
  - Updated shared `TunConfig.mvpDefault()` to use IPv4 split default routes `0.0.0.0/1` and `128.0.0.0/1` so the TUN model matches the validated sing-box config and keeps IPv6 routes empty/unsupported.
  - Added route tag constants for proxy, direct, block, and DNS. DNS server generation and UDP blocking remain deferred to their dedicated tasks.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Generated config includes TUN inbound as validated by spike.
  - IPv4-only defaults are covered by tests.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-060
- Estimated risk: medium

## Phase 7: Upstream Proxy Config: SOCKS5/HTTP/HTTPS

### ✅ TASK-070: Add SOCKS5 Outbound Generation

- Status: done
- Goal: Generate sing-box `socks` outbound for SOCKS5 proxies.
- Context files to inspect:
  - sing-box `socks` outbound docs.
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/local/ProxyEntity.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGenerator.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGeneratorTest.kt`
- Implementation notes:
  - Support no auth and username/password auth.
  - Completed on 2026-06-05: SOCKS5 outbound generation uses sing-box `type: "socks"`, `version: "5"`, `network: "tcp"`, selected proxy host/port, and optional username/password fields.
  - Added explicit unit coverage for SOCKS5 without auth and with username/password auth, including masked config preview assertions.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Unit tests cover SOCKS5 without auth and with auth.
  - Passwords are masked in preview.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-061
- Estimated risk: low

### ✅ TASK-071: Add HTTP Outbound Generation

- Status: done
- Goal: Generate sing-box `http` outbound for HTTP proxies.
- Context files to inspect:
  - sing-box `http` outbound docs.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGenerator.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGeneratorTest.kt`
- Implementation notes:
  - Support no auth and username/password auth.
  - Completed on 2026-06-05: HTTP outbound generation uses sing-box `type: "http"`, selected proxy host/port, no TLS for plain HTTP proxies, and optional username/password fields.
  - Added explicit unit coverage for HTTP without auth and with username/password auth, including masked config preview assertions.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Unit tests cover HTTP without auth and with auth.
  - Passwords are masked in preview.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-061
- Estimated risk: low

### ✅ TASK-072: Add HTTPS Proxy Outbound Generation

- Status: done
- Goal: Generate sing-box `http` outbound with TLS enabled for HTTPS proxy upstreams.
- Context files to inspect:
  - sing-box `http` outbound TLS docs.
  - `PRD.md` section 11.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGenerator.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGeneratorTest.kt`
- Implementation notes:
  - HTTPS proxy means HTTP CONNECT over TLS to the proxy server.
  - Support no auth and username/password auth.
  - Completed on 2026-06-05: HTTPS proxy generation uses sing-box `type: "http"` with `tls.enabled=true`, no production `tls.insecure`, selected proxy host/port, and optional username/password fields.
  - Added explicit unit coverage for HTTPS without auth and with username/password auth, including masked config preview assertions.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Unit tests cover HTTPS without auth and with auth.
  - Generated config enables TLS exactly as validated in SPIKE-001.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-061
- Estimated risk: medium

## Phase 8: DNS Through Proxy

### ✅ TASK-080: Add DNS Config Generation

- Status: done
- Goal: Ensure generated config routes DNS through a proxy-safe path.
- Context files to inspect:
  - sing-box DNS docs.
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - `PRD.md` section 12.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGenerator.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/dns/DnsMode.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGeneratorTest.kt`
- Implementation notes:
  - Prefer DoH or DoT/TCP through selected outbound as validated by spike.
  - Avoid direct DNS default.
  - Completed on 2026-06-05: generated config now includes a top-level DNS section with DoH server `1.1.1.1:443`, `/dns-query`, `tls.enabled=true`, `final: "doh"`, `strategy: "ipv4_only"`, and `detour: "proxy"` so DNS does not use direct routing by default.
  - Added the TUN DNS hijack route rule `inbound: "tun-in"`, `port: 53`, `action: "hijack-dns"` before proxy final routing.
  - Added `DnsMode` diagnostics model with proxy-safe DoH fields. DNS event logging remains deferred to TASK-081, and UDP blocking remains deferred to Phase 9.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Unit tests prove DNS route is not direct.
  - Diagnostics model can expose DNS mode.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-072
- Estimated risk: medium

### ✅ TASK-081: Add DNS Event Logging Adapter

- Status: done
- Goal: Convert core DNS events/logs into app logs and counters.
- Context files to inspect:
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - `PRD.md` sections 17 and 18.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/AppLogger.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/events/VpnEvent.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/events/SingBoxEventParser.kt`
- Implementation notes:
  - Keep domain logging privacy setting in mind.
  - Mask sensitive values.
  - Completed on 2026-06-05: added `AppLogger`, DNS `VpnEvent` models, `SingBoxEventParser`, and `DnsEventLoggingAdapter`.
  - DNS log lines such as `dns: exchange example.com. IN A` are parsed into DNS events. The adapter increments `VpnEngineCounters.dnsQueries` and logs either detailed domain/query data when `AppSettings.domainDestinationLoggingEnabled` is true or a redacted generic message when detailed logging is disabled.
  - Added unit tests for DNS query/failure parsing, DNS counter increments, privacy-gated domain logging, and warning-level DNS failure logs.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - DNS counters update.
  - DNS logs respect privacy/logging settings.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-080
- Estimated risk: medium

## Phase 9: UDP/443 Block And UDP Behavior

### ✅ TASK-090: Add UDP Policy Model

- Status: done
- Goal: Make MVP UDP behavior explicit in code and diagnostics.
- Context files to inspect:
  - `PRD.md` section 13.
  - `docs/spikes/SPIKE-001-sing-box-android.md`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/udp/UdpPolicy.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/diagnostics/VpnDiagnostics.kt`
- Implementation notes:
  - Default: block UDP/443.
  - Other non-DNS UDP is blocked unless spike validates safe direct bypass.
  - Completed on 2026-06-05: added `UdpPolicy.mvpDefault()` with UDP/443 blocked and non-DNS UDP blocked, plus diagnostics-facing status strings and UDP counters via `VpnDiagnostics`.
  - `GeneratedSingBoxConfig` now carries the active UDP policy so the config generator and upcoming route generation can consume the same policy model.
  - Added unit tests for the default UDP policy, diagnostics exposure, and generator policy metadata.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - UDP policy is visible to config generator and diagnostics.
  - Unit tests cover default policy.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - SPIKE-001
- Estimated risk: medium

### ✅ TASK-091: Generate UDP/443 Block Rules

- Status: done
- Goal: Add sing-box rules that block UDP/443 by default.
- Context files to inspect:
  - sing-box route/rule docs.
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/udp/UdpPolicy.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGenerator.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGeneratorTest.kt`
- Implementation notes:
  - Use exact config syntax validated in SPIKE-001.
  - Add counters/events if core exposes blocked UDP logs.
  - Completed on 2026-06-05: generated route rules now append the spike-validated UDP/443 block rule `{"network":"udp","port":443,"action":"reject","method":"drop"}` after the TUN DNS hijack rule when `UdpPolicy.blocksUdp443` is true.
  - Diagnostics already expose UDP/443 as blocked through `VpnDiagnostics` from TASK-090.
  - Smoke command `./gradlew test` passed.
  - Manual QUIC/UDP/443 bypass verification was not run because production VPN runtime integration is not implemented yet.
- Acceptance criteria:
  - Unit tests prove UDP/443 block rule exists.
  - Diagnostics show UDP/443 blocked.
- Test/smoke commands:
  - `./gradlew test`
  - Manual: verify QUIC/UDP/443 does not bypass proxy.
- Dependencies:
  - TASK-090
  - TASK-080
- Estimated risk: medium

## Phase 10: Statistics And Counters

### ✅ TASK-100: Add Runtime Counters Model

- Status: done
- Goal: Track MVP counters independent from Android `TrafficStats`.
- Context files to inspect:
  - `PRD.md` section 18.
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/proxy/ProxyStats.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/stats/VpnStats.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/stats/VpnStatsStore.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/stats/VpnStatsStoreTest.kt`
- Implementation notes:
  - Include bytes in/out, total connections, failed connections, DNS queries, blocked UDP, bypassed UDP, uptime, last error.
  - Completed on 2026-06-05: added `VpnStats` snapshot and `VpnStatsStore` with bytes in/out, active/total/failed connections, DNS queries, blocked/bypassed UDP, last error, session start/stop times, and deterministic uptime calculation.
  - Stats update through record methods and DNS `VpnEvent` application, and can be bridged to existing `VpnEngineCounters` without relying on Android `TrafficStats`.
  - Added unit tests for session reset, frozen uptime after stop, counter updates, DNS event updates, and `VpnEngineCounters` conversion.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Counters update through events.
  - Uptime calculation is deterministic in tests.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-040
- Estimated risk: low

### ✅ TASK-101: Wire sing-box Stats/Event Source

- Status: done
- Goal: Populate counters from sing-box logs/API/events where available.
- Context files to inspect:
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/stats/VpnStatsStore.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/events/SingBoxEventParser.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/stats/VpnStatsStore.kt`
- Implementation notes:
  - If exact active connections are unavailable, expose unknown/not supported instead of fake precision.
  - Completed on 2026-06-05: extended `VpnEvent` with sing-box status snapshots and parsed UDP blocked events. `VpnStatsStore` now updates traffic totals and active connection counts from status events only when those fields are available, updates DNS/UDP counters from parsed events, and marks unavailable exact stats explicitly.
  - `SingBoxEventParser` now parses UDP reject log lines in addition to DNS exchange/failure lines. `VpnDiagnostics.fromStats()` exposes `available` versus `not_supported` status for traffic and active connection stats.
  - Added unit tests for status event updates, unavailable stats behavior, UDP reject parsing/counters, and diagnostics availability strings.
  - Smoke command `./gradlew test` passed.
  - Manual traffic test while VPN runs was not run because production VPN runtime integration is not implemented yet.
- Acceptance criteria:
  - Available counters update from real or parsed engine events.
  - Unsupported exact stats are documented in diagnostics.
- Test/smoke commands:
  - `./gradlew test`
  - Manual traffic test while VPN runs.
- Dependencies:
  - TASK-100
  - SPIKE-001
- Estimated risk: high

## Phase 11: Logging

### ✅ TASK-110: Implement App Logger

- Status: done
- Goal: Provide structured in-memory logs for UI.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/utils/AppLogger.kt`
  - `PRD.md` section 17.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/AppLogger.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/LogEntry.kt`
- Implementation notes:
  - Include timestamp, level, type, message.
  - Add filtering support.
  - Keep bounded in-memory history.
  - Completed on 2026-06-05: added `LogEntry` with timestamp, level, type, and message, and upgraded `AppLogger` to expose structured `StateFlow<List<LogEntry>>`.
  - Logger supports level/type filtering, clearing, bounded 1000-entry history, and explicit sensitive-value masking. DNS logging adapter now emits `LogType.DNS`.
  - Added unit tests for observe/clear, filtering, masking, bounded history, and DNS log type.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Logs can be observed as Flow/StateFlow.
  - Logs can be cleared.
  - Secrets are masked.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-023
- Estimated risk: low

### ✅ TASK-111: Add Privacy Gate For Domain/Destination Logging

- Status: done
- Goal: Make sensitive connection/domain logging user-visible and controllable.
- Context files to inspect:
  - `PRD.md` sections 17 and 19.
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/settings/SettingsRepository.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/AppLogger.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/settings/AppSettings.kt`
  - UI file selected for the disclosure/settings control.
- Implementation notes:
  - Default detailed domain/destination logging to off unless disclosure is accepted.
  - Generic event logging may remain enabled.
  - Completed on 2026-06-05: `SettingsRepository` already gates detailed domain/destination logging behind privacy disclosure; `VpnViewModel` now exposes settings and update methods to UI.
  - Current Compose screen includes privacy disclosure and detailed domain logging switches. Detailed logging is disabled until disclosure is accepted, and disabling disclosure clears the detailed logging setting.
  - DNS event logging remains generic when detailed logging is disabled and includes domains only when `AppSettings.domainDestinationLoggingEnabled` is true.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed.
  - Manual toggle verification was not run because no production device/emulator UI session is active in this task.
- Acceptance criteria:
  - Sensitive logs are suppressed when setting is disabled.
  - UI exposes disclosure or setting.
- Test/smoke commands:
  - `./gradlew test`
  - Manual: toggle setting and verify logs.
- Dependencies:
  - TASK-110
  - TASK-023
- Estimated risk: medium

## Phase 12: Home UI

### ✅ TASK-120: Build Home Screen Shell

- Status: done
- Goal: Replace template UI with reference-style Home screen for VPN control.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/ui/screens/HomeScreen.kt`
  - `PRD.md` section 16.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/HomeScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
- Implementation notes:
  - Show selected proxy, VPN status, START/STOP VPN, bytes in/out, last error, quick diagnostics summary.
  - Do not include system proxy permission UI.
  - Completed on 2026-06-05: added `ui/screens/HomeScreen.kt` and moved the app surface from the permission-only template into a VPN Home shell with selected proxy, runtime/permission status, START/STOP VPN controls, bytes in/out, diagnostics summary, optional last error, and privacy controls.
  - `MainActivity` now renders `HomeScreen`; labels reference VPN behavior only, with no system proxy controls or wording.
  - Smoke command `./gradlew assembleDebug` passed.
- Acceptance criteria:
  - Home screen compiles and navigates.
  - Button labels reference VPN, not proxy server/system proxy.
- Test/smoke commands:
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-030
  - TASK-100
- Estimated risk: medium

### ✅ TASK-121: Wire Home Screen To VPN Runtime

- Status: done
- Goal: Connect Home UI to VPN permission, service, selected proxy, and stats state.
- Context files to inspect:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnRuntimeState.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/HomeScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
- Implementation notes:
  - Disable START if no selected proxy or validation fails.
  - Show last error.
  - Completed on 2026-06-05: `VpnViewModel` now exposes proxy list, selected proxy from settings, start eligibility, and `VpnStats`; Home consumes selected proxy label, stats, last error, and `canStartVpn`.
  - START VPN is disabled unless a selected proxy exists, is enabled, has a nonblank host, and has a valid port. Start attempts without a valid proxy set a visible last error. Stop requests update stats and service state remains driven by `VpnRuntimeState`.
  - Smoke command `./gradlew assembleDebug` passed.
  - Manual start/stop flow was not run because no production device/emulator UI session is active in this task.
- Acceptance criteria:
  - User can request start/stop from Home.
  - UI state remains accurate across service status changes.
- Test/smoke commands:
  - `./gradlew assembleDebug`
  - Manual: start/stop flow.
- Dependencies:
  - TASK-120
  - TASK-031
- Estimated risk: medium

## Phase 13: Proxy List/Add/Edit UI

### ✅ TASK-130: Port Proxy List Screen Pattern

- Status: done
- Goal: Provide saved proxy list with selected indicator and CRUD actions.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/ui/screens/ProxyListScreen.kt`
  - `PRD.md` section 16.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyListScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
- Implementation notes:
  - Adapt naming to VPN.
  - Add active/selected indicator.
  - Test proxy action can be placeholder only if wired to a clear future task.
  - Completed on 2026-06-05: added a stateless Compose `ProxyListScreen` with saved proxy rows, selected indicator, add/edit/delete/select actions, empty state, and VPN-specific labels.
  - `MainActivity` now uses Navigation Compose for Home and proxy list routes. Home exposes a manage-proxies action, and proxy list selection/deletion are wired through `VpnViewModel`.
  - Add/edit actions are exposed from the list and currently route to a clear "Proxy editor is not available yet" UI state until TASK-131 implements the Add/Edit proxy screen.
  - Smoke command `./gradlew assembleDebug` passed.
  - Manual CRUD smoke was not run because no production device/emulator UI session is active in this task; edit form behavior is deferred to TASK-131.
- Acceptance criteria:
  - Saved proxies list renders.
  - User can select, edit, and delete proxies.
- Test/smoke commands:
  - `./gradlew assembleDebug`
  - Manual CRUD smoke.
- Dependencies:
  - TASK-022
  - TASK-023
- Estimated risk: medium

### ✅ TASK-131: Port Add/Edit Proxy Screen Pattern

- Status: done
- Goal: Add form for SOCKS5/HTTP/HTTPS proxy creation and editing.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/ui/screens/AddEditProxyScreen.kt`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/ui/screens/ProxyFormValidator.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/AddEditProxyScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyFormValidator.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyFormValidatorTest.kt`
- Implementation notes:
  - Validate host and port.
  - Username/password optional.
  - Avoid logging password.
  - Completed on 2026-06-05: added `AddEditProxyScreen` with SOCKS5/HTTP/HTTPS protocol selection, host/port fields, optional username/password fields, enabled toggle, validation error display, and save/cancel actions.
  - `MainActivity` now routes `add_proxy` and `edit_proxy/{proxyId}` from the proxy list, and `VpnViewModel.onProxySaved()` inserts or updates proxies through `ProxyRepository` without logging credentials.
  - Added `ProxyFormValidator` and focused unit tests covering invalid host, invalid port, password-without-username, valid no-auth, and valid auth cases.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed.
- Acceptance criteria:
  - Form supports create and edit.
  - Validator tests cover invalid host, invalid port, and valid auth/no-auth cases.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-130
- Estimated risk: low

### ✅ TASK-132: Add Proxy Test Action

- Status: done
- Goal: Test upstream proxy reachability without starting full VPN.
- Context files to inspect:
  - `PRD.md` section 6.
  - Reference proxy utilities if needed.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyTester.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyListScreen.kt`
- Implementation notes:
  - Keep timeout short.
  - Mask secrets in errors.
  - HTTPS proxy means CONNECT over TLS to proxy.
  - Completed on 2026-06-05: added `ProxyTester` with a four-second reachability probe for SOCKS5, HTTP CONNECT, and HTTPS-proxy CONNECT over TLS.
  - Proxy test results are tracked per saved proxy in `VpnViewModel` and rendered on `ProxyListScreen` with a row-level Test action. Failed tests update only proxy-test UI state and do not alter VPN runtime or permission state.
  - Error messages are sanitized and do not include usernames or passwords; invalid proxy input fails before opening a socket.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed.
  - Manual test with a known proxy was not run because no known SOCKS5/HTTP/HTTPS proxy endpoint is available in this task environment.
- Acceptance criteria:
  - User can run a test and see success/failure.
  - Failed test does not alter VPN state.
- Test/smoke commands:
  - `./gradlew test`
  - Manual with known proxy.
- Dependencies:
  - TASK-131
- Estimated risk: medium

## Phase 14: Logs UI

### ✅ TASK-140: Build Logs Screen

- Status: done
- Goal: Show structured logs with filters and clear action.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/ui/screens/LogsScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/AppLogger.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/LogsScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
- Implementation notes:
  - Filters by level/type.
  - Include timestamps.
  - Keep UI dense and scan-friendly.
  - Completed on 2026-06-05: added `LogsScreen` backed by live `AppLogger.logs`, with timestamped rows, level/type metadata, level and type filter menus, auto-scroll, empty state, and clear action.
  - `HomeScreen` now exposes a logs top-bar action, and `MainActivity` routes to the Logs screen and wires `AppLogger.clear()`.
  - Smoke command `./gradlew assembleDebug` passed.
  - Manual start/stop log generation and filter verification was not run because no production device/emulator UI session is active in this task.
- Acceptance criteria:
  - Logs render and update live.
  - Clear logs works.
  - Filters work.
- Test/smoke commands:
  - `./gradlew assembleDebug`
  - Manual: generate start/stop logs and filter.
- Dependencies:
  - TASK-110
- Estimated risk: low

## Phase 15: VPN Diagnostics UI

### ✅ TASK-150: Create Diagnostics Model

- Status: done
- Goal: Consolidate VPN/core/TUN/DNS/UDP status for UI.
- Context files to inspect:
  - `PRD.md` sections 16, 17, 18.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/diagnostics/VpnDiagnostics.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/diagnostics/VpnDiagnosticsRepository.kt`
- Implementation notes:
  - Include generated config preview with masked secrets.
  - Include unsupported IPv6 status.
  - Completed on 2026-06-05: expanded `VpnDiagnostics` with explicit fields for VPN permission, foreground service, sing-box, TUN, DNS, IPv4, IPv6 unsupported/disabled, UDP policy, selected proxy, counters, last error, and masked config preview.
  - Added `VpnDiagnosticsRepository`, which combines permission, runtime, selected proxy, and stats flows into diagnostics state and generates only the masked sing-box config preview.
  - `VpnViewModel` now exposes diagnostics as a `StateFlow<VpnDiagnostics>` for the upcoming diagnostics screen.
  - Unit tests cover diagnostics Flow emission, unsupported IPv6 status, selected proxy masking, and masked config preview that excludes username/password secrets.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Diagnostics state is available as Flow/StateFlow.
  - Unit tests cover masked config preview.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-060
  - TASK-090
  - TASK-100
- Estimated risk: medium

### ✅ TASK-151: Build VPN Diagnostics Screen

- Status: done
- Goal: Replace old System Proxy concept with VPN diagnostics UI.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/ui/screens/SystemProxyScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/diagnostics/VpnDiagnostics.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/VpnDiagnosticsScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
- Implementation notes:
  - Do not copy system proxy text/actions.
  - Show permission, foreground service, sing-box, TUN, DNS, IPv4, IPv6, UDP, proxy, counters, last error, config preview.
  - Completed on 2026-06-05: added `VpnDiagnosticsScreen` that renders VPN permission, foreground service, sing-box, TUN, DNS, IPv4, IPv6 unsupported/disabled, UDP policy, selected proxy, counters, last error, and masked config preview from `VpnDiagnostics`.
  - `HomeScreen` now exposes a diagnostics top-bar action, and `MainActivity` routes to the diagnostics screen using `VpnViewModel.diagnostics`.
  - Verified app source contains no old system proxy text, `WRITE_SECURE_SETTINGS`, `Settings.Global`, or global HTTP proxy controls.
  - Smoke command `./gradlew assembleDebug` passed.
  - Manual stopped/running diagnostics inspection was not run because no production device/emulator UI session is active in this task.
- Acceptance criteria:
  - Diagnostics screen renders all MVP diagnostics.
  - No system proxy controls remain.
  - Secrets are masked.
- Test/smoke commands:
  - `./gradlew assembleDebug`
  - Manual: inspect diagnostics while stopped and running.
- Dependencies:
  - TASK-150
- Estimated risk: medium

## Phase 16: Error Handling And Lifecycle Hardening

### ✅ TASK-160: Implement Fail-Closed Upstream Failure Handling

- Status: done
- Goal: Stop VPN and show error when selected upstream proxy fails.
- Context files to inspect:
  - `PRD.md` sections 7 and 11.
  - `docs/spikes/SPIKE-001-sing-box-android.md`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnForegroundService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/engine/`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/AppLogger.kt`
- Implementation notes:
  - No silent direct TCP fallback.
  - Log last error.
  - Update UI state.
  - Completed on 2026-06-05: added `VpnRuntimeController`, which probes the selected upstream proxy before engine start, generates config only after probe success, starts the engine, and stops/logs fail-closed on proxy probe failure, config generation failure, engine start failure, or unexpected tester/engine exceptions.
  - `VpnForegroundService` is now Hilt-injected, loads the selected proxy from DataStore/Room instead of receiving secrets through intents, calls the runtime controller, and marks runtime state failed/stopped when start cannot proceed.
  - `VpnRuntimeSnapshot` now carries `lastError`; Home and diagnostics surface runtime fail-closed errors. `AppLogger` records sanitized fail-closed failures with proxy username/password masked.
  - Added DI bindings for `VpnEngine` and `ProxyReachabilityTester`, and unit tests proving simulated proxy probe and engine start failures stop the engine and emit sanitized failure logs.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed.
  - Manual start with an unavailable proxy was not run because no production device/emulator UI session is active in this task.
- Acceptance criteria:
  - Simulated upstream failure stops engine/service.
  - UI shows last error.
  - Logs contain failure.
- Test/smoke commands:
  - `./gradlew test`
  - Manual: start with unavailable proxy.
- Dependencies:
  - TASK-101
  - TASK-121
- Estimated risk: high

### ✅ TASK-161: Harden Start/Stop Race Conditions

- Status: done
- Goal: Make rapid start/stop, permission cancellation, and process recreation predictable.
- Context files to inspect:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnForegroundService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnForegroundService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnRuntimeState.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
- Implementation notes:
  - Use explicit states: idle, permissionRequired, starting, running, stopping, stopped, error.
  - Avoid duplicate engine instances.
  - Completed on 2026-06-05: added explicit `ERROR` runtime status and runtime tests for fail-closed error state and error clearing on start/stop transitions.
  - `VpnForegroundService` now ignores duplicate START while STARTING/RUNNING, ignores START while STOPPING, treats STOP as idempotent while STOPPED/ERROR/STOPPING, and still allows restart from ERROR.
  - Permission cancellation and unavailable permission paths now stop stats/runtime state explicitly, leaving the app stopped with no foreground service.
  - `VpnViewModel.canStartVpnNow()` also checks foreground runtime activity before requesting permission/start.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed.
  - Manual rapid start/stop and notification-stop verification was not run because no production device/emulator UI session is active in this task.
- Acceptance criteria:
  - Rapid taps do not create multiple engines.
  - Permission cancellation leaves app stopped.
  - Notification stop works.
- Test/smoke commands:
  - `./gradlew test`
  - Manual rapid start/stop.
- Dependencies:
  - TASK-160
- Estimated risk: high

## Phase 17: Tests

### ✅ TASK-170: Add Config Generator Test Suite

- Status: done
- Goal: Cover all MVP sing-box config generation paths.
- Context files to inspect:
  - Existing config generator tests.
- Files likely to create/change:
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGeneratorTest.kt`
- Implementation notes:
  - Cover SOCKS5/HTTP/HTTPS auth/no-auth.
  - Cover DNS through proxy.
  - Cover UDP/443 block.
  - Cover IPv4-only/IPv6 unsupported.
  - Cover secret masking.
  - Completed on 2026-06-05: existing config generator tests already covered SOCKS5/HTTP/HTTPS auth/no-auth, HTTPS proxy TLS, DNS through selected proxy, no direct DNS default, UDP/443 reject/drop, IPv4-only TUN routes, IPv6 absence, and secret masking.
  - Added guard tests proving the generated config does not define a direct outbound fallback and that masked previews hide credentials for every supported proxy type.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Tests fail on direct DNS default.
  - Tests fail if HTTPS proxy TLS flag is missing.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-091
- Estimated risk: low

### ✅ TASK-171: Add ViewModel And Runtime State Tests

- Status: done
- Goal: Cover UI/runtime state behavior.
- Context files to inspect:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnRuntimeState.kt`
- Files likely to create/change:
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModelTest.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/service/VpnRuntimeStateTest.kt`
- Implementation notes:
  - Use fake repository/engine.
  - Completed on 2026-06-05: added `VpnViewModelTest` with an in-memory `ProxyDao`, fake preferences `DataStore`, fake reachability tester, and test main dispatcher.
  - ViewModel tests cover start disabled without a selected proxy and permission cancellation leaving runtime/stats stopped with a visible permission error.
  - Existing `VpnRuntimeStateTest` now covers error state and last error behavior from TASK-161, including clearing previous errors on start/stop transitions.
  - Smoke command `./gradlew test` passed.
- Acceptance criteria:
  - Tests cover start disabled without selected proxy.
  - Tests cover permission cancellation.
  - Tests cover error state and last error.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-161
- Estimated risk: medium

### ✅ TASK-172: Add Manual VPN QA Script

- Status: done
- Goal: Create a repeatable manual checklist for real VPN behavior.
- Context files to inspect:
  - `PRD.md` section 23.
  - `docs/spikes/SPIKE-001-sing-box-android.md`
- Files likely to create/change:
  - `docs/qa/manual-vpn-checklist.md`
- Implementation notes:
  - Include device/emulator setup, proxy endpoints, DNS leak checks, UDP/443 checks, failure cases.
  - Completed on 2026-06-05: added `docs/qa/manual-vpn-checklist.md` with prerequisites, emulator/device setup, spike-proven proxy endpoints, baseline app checks, proxy CRUD/test checks, VPN permission flow, foreground notification stop, TUN verification, SOCKS5/HTTP/HTTPS outbound checks, DNS-through-proxy checks, UDP/443/QUIC block checks, IPv6 unsupported/leak checks, upstream failure fail-closed checks, logs/diagnostics checks, rapid start/stop checks, and release-blocking pass criteria.
  - Smoke check verified the checklist file exists and contains the expected manual QA sections.
  - Manual checklist execution was not run because no production device/emulator VPN session is active in this task.
- Acceptance criteria:
  - Checklist covers all MVP manual tests.
  - Checklist includes expected results.
- Test/smoke commands:
  - Manual checklist execution.
- Dependencies:
  - TASK-160
- Estimated risk: low

## Phase 18: CI/Release

### ✅ TASK-180: Add Debug CI Workflow

- Status: done
- Goal: Run build and unit tests on pushes/PRs.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/.github/workflows/release.yml`
- Files likely to create/change:
  - `.github/workflows/android-ci.yml`
- Implementation notes:
  - Use JDK 17.
  - Run unit tests and assembleDebug.
  - Add native artifact checks only after sing-box approach is chosen.
  - Completed on 2026-06-05: added `.github/workflows/android-ci.yml` for push, pull request, and manual dispatch.
  - Workflow checks out code, sets up Temurin JDK 17, makes the Gradle wrapper executable, runs `./gradlew test`, builds `./gradlew assembleDebug`, and uploads the debug APK artifact.
  - Native/libbox artifact checks remain deferred until production native artifacts are committed or fetched by the build.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed locally.
- Acceptance criteria:
  - CI builds debug APK and runs tests.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-010
- Estimated risk: low

### ✅ TASK-181: Add Release Workflow

- Status: done
- Goal: Add signed APK release flow similar to the reference project.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/.github/workflows/release.yml`
  - `app/build.gradle.kts`
- Files likely to create/change:
  - `.github/workflows/release.yml`
  - `app/build.gradle.kts`
  - `keystore.properties.example`
- Implementation notes:
  - Rename artifact to `proxy_switcher_vpn-${tag}.apk`.
  - Include native artifact checks if applicable.
  - Completed on 2026-06-05: added release signing support to `app/build.gradle.kts` using either ignored local `keystore.properties` or CI environment variables (`KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).
  - Added `keystore.properties.example` and ignored real `keystore.properties` so signing secrets are not committed.
  - Added `.github/workflows/release.yml` for `v*.*.*` tags. It validates signing secrets, decodes `KEYSTORE_BASE64`, builds `app:assembleRelease`, verifies the APK signature with `apksigner`, renames the artifact to `proxy_switcher_vpn-${tag}.apk`, uploads it, and creates a GitHub release.
  - Native/libbox artifact checks are not yet applicable because production native artifacts are not committed or fetched by the app build.
  - Smoke command `./gradlew assembleRelease` passed locally; without a local keystore it produced the expected unsigned release APK for smoke validation.
- Acceptance criteria:
  - Release workflow builds signed APK for `v*.*.*` tags.
  - APK signature verification step exists.
- Test/smoke commands:
  - `./gradlew assembleRelease`
- Dependencies:
  - TASK-180
  - SPIKE-001
- Estimated risk: medium

## Phase 18.5: Production sing-box/libbox VPN Integration

### ✅ TASK-182: Bundle And Verify libbox AAR

- Status: done
- Goal: Make the spike-produced libbox Android artifact a real app dependency with deterministic verification.
- Context files to inspect:
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - `build/spike-singbox/libbox-android-all.aar`
  - `app/build.gradle.kts`
  - `.github/workflows/android-ci.yml`
  - `.github/workflows/release.yml`
- Files likely to create/change:
  - `app/libs/libbox.aar`
  - `app/libs/libbox.aar.sha256`
  - `app/build.gradle.kts`
  - `.github/workflows/android-ci.yml`
  - `.github/workflows/release.yml`
  - `TASKS.md`
- Implementation notes:
  - Preserve required MVP ABI coverage for `arm64-v8a` and `x86_64`; `armeabi-v7a` may remain bundled if present in the artifact.
  - Add a Gradle verification task that checks the artifact hash and required native ABI entries before build/test/release.
  - Do not commit signing secrets.
  - Completed on 2026-06-05: copied the spike-produced all-ABI artifact to `app/libs/libbox.aar` and recorded SHA-256 `f8dbec0658177ef3310fec8c38d917d75e0db74a1565f88ef78a96df3e0a3905` in `app/libs/libbox.aar.sha256`.
  - Added `implementation(files("libs/libbox.aar"))` so app code can compile against `io.nekohasekai.libbox`.
  - Added `verifyLibboxArtifact`, which verifies the recorded hash and required `jni/arm64-v8a/libbox.so` and `jni/x86_64/libbox.so` entries; `preBuild` and `check` depend on it.
  - Added explicit `./gradlew verifyLibboxArtifact` steps to debug CI and release workflows.
  - Smoke command `./gradlew verifyLibboxArtifact` passed locally.
  - Delivery changed under TASK-213 on 2026-09-20: the same audited AAR is now
    fetched from an immutable URL into the Gradle user cache and verified before
    use; it is no longer stored in the current source tree.
- Acceptance criteria:
  - App code can compile against `io.nekohasekai.libbox` classes.
  - libbox artifact hash is recorded and checked.
  - Required native ABI entries are checked in local builds and CI/release.
- Test/smoke commands:
  - `./gradlew verifyLibboxArtifact`
  - `./gradlew test`
  - `./gradlew assembleDebug`
- Dependencies:
  - SPIKE-001
  - TASK-181
- Estimated risk: medium

### ✅ TASK-183: Implement Android VpnService TUN Platform Bridge

- Status: done
- Goal: Provide the Android platform callbacks libbox needs for fd protection, TUN creation, and default interface discovery.
- Context files to inspect:
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - `tmp/sing-box-for-android/app/src/main/java/io/nekohasekai/sfa/bg/VPNService.kt`
  - `tmp/sing-box-for-android/app/src/main/java/io/nekohasekai/sfa/bg/PlatformInterfaceWrapper.kt`
  - `tmp/sing-box-for-android/app/src/main/java/io/nekohasekai/sfa/bg/DefaultNetworkMonitor.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/platform/ActiveVpnServiceBridge.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/platform/AndroidLibboxPlatformInterface.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/platform/DefaultNetworkMonitor.kt`
  - `app/src/main/AndroidManifest.xml`
  - `TASKS.md`
- Implementation notes:
  - The app start/stop path must target `ProxyVpnService` because only `VpnService` can establish the TUN fd.
  - Use `VpnService.protect()` for libbox outbound fd protection.
  - Use `VpnService.Builder` with libbox `TunOptions`, MVP IPv4-only routes/DNS, no IPv6 routes, and close the `ParcelFileDescriptor` on stop/revoke.
  - Do not copy root, platform shell, system proxy, or per-app routing behavior from the upstream app.
  - Completed on 2026-06-05: replaced the `ProxyVpnService` stub with the real foreground VPN service start/stop path and switched `MainActivity` to start/stop that service after `VpnService.prepare()`.
  - Added `ActiveVpnServiceBridge`, `AndroidLibboxPlatformInterface`, and `DefaultNetworkMonitor` so libbox can protect outbound sockets, request a TUN fd, and receive default-interface updates without coupling UI code to libbox.
  - `ProxyVpnService.openTun()` now uses libbox `TunOptions` to add IPv4 address/routes and proxy-safe IPv4 DNS, deliberately ignores IPv6 options for MVP, and closes the TUN fd on stop, destroy, and revoke.
  - Manifest now declares foreground service metadata on the actual VPN service path.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed locally.
- Acceptance criteria:
  - Start and stop actions are handled by `ProxyVpnService`.
  - libbox can request a TUN fd through `PlatformInterface.openTun`.
  - libbox can protect outbound sockets through `PlatformInterface.autoDetectInterfaceControl`.
  - TUN fd is closed on stop, service destroy, and VPN revoke.
  - IPv6 route/address handling remains disabled for MVP.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-182
- Estimated risk: high

### ✅ TASK-184: Implement libbox Command Server VPN Engine

- Status: done
- Goal: Replace the fake runtime engine in production with a libbox-backed engine that starts/stops sing-box from generated config.
- Context files to inspect:
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - `tmp/sing-box-for-android/app/src/main/java/io/nekohasekai/sfa/bg/BoxService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnRuntimeController.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/engine/VpnEngine.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/engine/LibboxVpnEngine.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/engine/LibboxCommandServerHandler.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/di/VpnEngineModule.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/engine/LibboxVpnEngineTest.kt`
  - `TASKS.md`
- Implementation notes:
  - Use `CommandServer.start()`, `CommandServer.startOrReloadService(config, OverrideOptions())`, `closeService()`, and `close()`.
  - Keep UI and runtime controller bound to the existing `VpnEngine` abstraction.
  - Surface sanitized lifecycle errors and stop fail-closed; do not route direct on proxy failure.
  - Preserve `FakeVpnEngine` for unit tests that need deterministic fakes.
  - Completed on 2026-06-05: added `LibboxSetup` and initialized it from `ProxySwitcherVpnApp`, with defensive setup retry from the engine start path.
  - Added `LibboxCommandServerHandler` with unsupported system-proxy/root/native-crash features disabled for this app.
  - Added `LibboxVpnEngine`, which starts `CommandServer`, calls `startOrReloadService(generatedConfig, OverrideOptions())`, closes libbox and the TUN fd on stop/failure, and updates engine state/log/counter flows.
  - Updated production Hilt binding from `FakeVpnEngine` to `LibboxVpnEngine`; `FakeVpnEngine` remains available for direct unit tests.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed locally.
- Acceptance criteria:
  - Production DI binds `VpnEngine` to the libbox engine.
  - Start creates and starts a libbox command server using generated sing-box config.
  - Stop closes the libbox service and TUN fd.
  - Engine state/log flows reflect starting, running, stopping, stopped, and error states.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-183
- Estimated risk: high

### ✅ TASK-185: Wire Real VPN Service Runtime And Diagnostics

- Status: done
- Goal: Make the foreground VPN lifecycle, notification stop action, runtime state, logs, and diagnostics reflect the real `ProxyVpnService`/libbox engine path.
- Context files to inspect:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnRuntimeState.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/diagnostics/VpnDiagnosticsRepository.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnForegroundService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/diagnostics/VpnDiagnosticsRepository.kt`
  - `TASKS.md`
- Implementation notes:
  - The old foreground service shell may be removed or left unused only if the real VPN service path owns the foreground notification.
  - Diagnostics must no longer imply that the VPN is backed only by fake runtime state.
  - Completed on 2026-06-05: removed the obsolete `.service.VpnForegroundService` source and manifest entry so the only app start/stop path is `ProxyVpnService`.
  - Renamed `MainActivity` helper methods to start/stop `ProxyVpnService` directly after VPN permission is granted.
  - Updated diagnostics to identify the active core as `sing-box/libbox` with `libbox_*` state values.
  - Added an engine-to-service fail-closed callback so unexpected libbox service stop closes the TUN, clears foreground runtime state, and stops the active VPN service.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed locally.
- Acceptance criteria:
  - UI start/stop controls and notification stop action operate on `ProxyVpnService`.
  - Runtime state is updated by the real service path.
  - Diagnostics identify sing-box/libbox as the active engine when the dependency is present.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-184
- Estimated risk: high

### ✅ TASK-186: Production VPN Integration Build Readiness

- Status: done
- Goal: Add local verification coverage for the production native artifact and real-engine wiring before manual QA.
- Context files to inspect:
  - `docs/qa/manual-vpn-checklist.md`
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - `app/build.gradle.kts`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/engine/LibboxVpnEngine.kt`
- Files likely to create/change:
  - `docs/qa/manual-vpn-checklist.md`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/platform/`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/engine/`
  - `TASKS.md`
- Implementation notes:
  - Native behavior still requires emulator/device manual QA in TASK-190.
  - Unit tests should focus on deterministic mapping/guard code, not Android `VpnService.Builder` behavior.
  - Completed on 2026-06-05: added `ProductionVpnWiringTest` to verify the committed libbox artifact hash, required ABI entries, production Hilt binding to `LibboxVpnEngine`, and manifest use of `ProxyVpnService` as the VPN service path.
  - Updated `docs/qa/manual-vpn-checklist.md` to explicitly reference `ProxyVpnService -> libbox CommandServer -> VpnService.Builder TUN -> sing-box` and the `verifyLibboxArtifact` preflight.
  - Updated the blocked QA result and TASK-190 note so missing production integration is no longer listed as an active blocker.
  - Smoke commands `./gradlew verifyLibboxArtifact`, `./gradlew test`, and `./gradlew assembleDebug` passed locally.
- Acceptance criteria:
  - Local build verifies native artifact and production DI wiring.
  - Manual QA checklist references the real `ProxyVpnService`/libbox path.
  - Remaining blocker is only device/emulator availability, not missing production integration.
- Test/smoke commands:
  - `./gradlew verifyLibboxArtifact`
  - `./gradlew test`
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-185
- Estimated risk: medium

## Phase 19: Manual QA Checklist

### ✅ TASK-190: Execute MVP Manual QA

- Status: completed
- Goal: Verify the complete MVP on a real device or emulator.
- Context files to inspect:
  - `docs/qa/manual-vpn-checklist.md`
  - `PRD.md` MVP scope.
- Files likely to create/change:
  - `docs/qa/results/`
  - `TASKS.md`
- Implementation notes:
  - Record Android version, device/emulator, proxy endpoints, and results.
  - Blocked on 2026-06-05: `adb devices` returned no connected device/emulator, no `emulator` binary is available in `PATH`, and the production libbox/TUN integration required by the manual checklist is not present in `app/src/main`.
  - Production libbox/TUN integration was added later on 2026-06-05 by TASK-182 through TASK-186; at that point the remaining blocker was connected device/emulator availability plus reachable test proxy endpoints. This was superseded by the partial connected-device run below.
  - Added `docs/qa/results/2026-06-05-mvp-manual-qa-blocked.md` documenting the attempted environment checks, blockers, unexecuted checklist items, and requirements to unblock.
  - Partially executed on 2026-06-05 against Samsung SM-A165F / Android 15 with local SOCKS5 and HTTP proxy harnesses exposed through `adb reverse`; SOCKS5, HTTP, permission approval/denial, TUN creation, DoH-through-proxy, IPv6 unreachable behavior, and runtime upstream fail-closed behavior passed after fixes.
  - Device QA found and fixed missing `ACCESS_NETWORK_STATE`, Android Private DNS TCP/853 leakage to the TUN DNS address, and missing runtime upstream fail-closed monitoring.
  - Added `docs/qa/results/2026-06-05-mvp-manual-qa-partial.md` with the completed connected-device run.
  - Completed on 2026-06-05 against Samsung SM-A165F / Android 15. HTTPS proxy validation passed with a trusted qip.sh wildcard certificate endpoint over `adb reverse`, production TLS validation enabled, resolved proxy server `127.0.0.1`, and `tls.server_name: "test.i.qip.sh"`.
  - HTTPS DNS-through-proxy passed after carrying the protected proxy probe's resolved host into sing-box config generation and disabling sing-box auto interface detection only for resolved loopback proxy endpoints; the host harness observed `CONNECT 1.1.1.1:443`.
  - Foreground notification Stop passed from the Samsung notification shade; tapping `Stop` removed `tun0`, removed the notification, and stopped the service.
  - Logs UI passed level filtering, type filtering, and clearing; Clear logs produced `No logs`.
  - UDP/443 block was verified by active config `reject/drop`, a device UDP/443 probe with VPN stability, and no HTTPS proxy CONNECT traffic. Packet-level capture was not available on the non-rooted device and is documented as a residual limitation in the QA result.
- Acceptance criteria:
  - VPN permission flow passes.
  - Foreground notification passes.
  - SOCKS5/HTTP/HTTPS pass.
  - DNS through proxy passes.
  - UDP/443 block passes.
  - IPv6 unsupported/no leak behavior passes.
  - Upstream failure stops VPN.
  - Logs and diagnostics are useful.
- Test/smoke commands:
  - Manual checklist.
- Dependencies:
  - TASK-172
  - TASK-181
  - TASK-186
- Estimated risk: high

## Phase 19.5: Connected Device Runtime Fixes

### ✅ TASK-205: Fix Chrome DNS Timeout Through VPN

- Status: done
- Goal: Fix the connected-device DNS timeout where Chrome shows
  `DNS_PROBE_FINISHED_NO_INTERNET` for `2ip.ru` after VPN start.
- Context files to inspect:
  - `PRD.md` DNS and UDP sections.
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - sing-box TUN inbound and route rule action docs.
  - Android `VpnService.Builder` DNS/route docs.
- Files likely to change:
  - `TASKS.md`
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/platform/DefaultNetworkMonitor.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfig.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGenerator.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/engine/ProductionVpnWiringTest.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGeneratorTest.kt`
- Implementation notes:
  - Connected-device reproduction on Samsung SM-A165F / Android 15 showed
    Chrome DNS requests on the VPN network timing out while the VPN TUN and
    DNS server address `172.19.0.2` were configured.
  - sing-box TUN docs state that setting `dns_address` disables the derived
    auto-hijack behavior and requires an explicit `hijack-dns` route rule.
  - sing-box route docs show `protocol` matching is based on sniffed protocol,
    and proxy client examples place an `action: "sniff"` rule before
    `protocol: "dns", action: "hijack-dns"`.
  - Android P+ can report the VPN network through default-network callbacks;
    the sing-box default interface listener now requests a non-VPN internet
    network and uses `CHANGE_NETWORK_STATE`.
  - Connected-device verification on Samsung SM-A165F / Android 15 with Chrome
    loaded `https://2ip.ru` while VPN was running. The page reported Android
    15 / Chrome 147, and Fornex Hosting S.L. in Frankfurt
    (Germany), matching the selected upstream proxy path.
- Acceptance criteria:
  - Generated route rules sniff traffic before DNS hijack.
  - Generated DNS hijack rule targets sniffed `protocol: "dns"`.
  - Android Private DNS TCP/853 reject and UDP/443 drop rules remain present.
  - Unit tests cover the new route rule order.
  - Debug APK is installed on the connected device and Chrome can load `2ip.ru`
    while VPN is running.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
  - connected-device Chrome check for `https://2ip.ru`
  - `adb shell dumpsys connectivity`
- Dependencies:
  - TASK-186
- Estimated risk: medium

### ✅ TASK-206: Add Home Route Selector And Runtime Switching

- Status: done
- Goal: Add a reference-style Home route selector with Direct and saved proxies,
  and apply route changes while VPN is already running.
- Context files to inspect:
  - `PRD.md` Home UI, VPN lifecycle, DNS, and fail-closed sections.
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/ui/screens/HomeScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/HomeScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnRuntimeController.kt`
- Files likely to change:
  - `PRD.md`
  - `TASKS.md`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/HomeScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnRuntimeController.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/dns/DnsMode.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/diagnostics/`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/engine/`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/`
  - focused unit tests for ViewModel, config generation, diagnostics, and runtime.
- Acceptance criteria:
  - Home shows a dropdown with Direct first and then saved enabled proxies.
  - Home route selector layout is refined by TASK-207.
  - Direct is an explicit mode, not a fallback after upstream proxy failure.
  - Starting VPN in Direct creates a sing-box config with a direct outbound and
    DoH routed through that explicit direct outbound.
  - Selecting another proxy or Direct while VPN is running applies the new route
    without requiring a manual stop/start.
  - Selecting a failing upstream proxy while switching retries and then stops
    fail-closed if the retry budget is exhausted.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
  - connected-device UI smoke on Samsung SM-A165F / Android 15:
    - Home dropdown showed Direct and saved proxies.
    - Direct was selected and started VPN successfully.
    - While VPN was RUNNING, selecting `proxy fornex ge:8888 (HTTPS)` switched
      the active VPN route without manual stop/start.
    - Chrome loaded `https://2ip.ru` after the switch and showed IP
      `5.187.7.126`.
- Implementation notes:
  - Added `VpnRouteSelection` for explicit Direct/Proxy runtime mode.
  - Direct config uses a sing-box `direct` outbound as route final. DoH remains
    HTTPS-based; direct-mode DNS omits `detour: "direct"` because sing-box
    rejects detouring DNS to an empty direct outbound.
  - `ProxyVpnService.ACTION_SWITCH_ROUTE` reloads the route while preserving the
    foreground VPN service lifecycle. Upstream monitoring runs only for proxy
    selections.
- Dependencies:
  - TASK-205
- Estimated risk: medium

### ✅ TASK-207: Refine Home Route Control Layout

- Status: done
- Goal: Make the Home route selector standalone and replace the separate
  START/STOP controls with one stateful action button directly below it.
- Context files to inspect:
  - `PRD.md` Home UI section.
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/HomeScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
- Files likely to change:
  - `PRD.md`
  - `TASKS.md`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/HomeScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
- Acceptance criteria:
  - Home route selector has no add/manage buttons beside it.
  - Proxy management remains accessible outside the selector.
  - A single full-width START/STOP VPN button appears directly below the
    route selector and switches text/action by runtime state.
  - Direct/proxy selection and running-VPN route switching behavior from
    TASK-206 remains unchanged.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
- Implementation notes:
  - Removed adjacent route-selector icon buttons from Home.
  - Kept the top app bar manage-proxies action.
  - Collapsed the two lower START/STOP buttons into one stateful button under
    the selected-route card.
- Dependencies:
  - TASK-206
- Estimated risk: low

### ✅ TASK-208: Add VPN Logo Launcher Icon

- Status: done
- Goal: Use the provided root PNG as the Android launcher icon.
- Context files to inspect:
  - `PRD.md` Product Requirements section.
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
  - existing launcher resources under `app/src/main/res/mipmap-*`.
- Files likely to change:
  - `PRD.md`
  - `TASKS.md`
  - `app/src/main/res/drawable/ic_launcher_background.xml`
  - `app/src/main/res/drawable/ic_launcher_foreground.xml`
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
  - `app/src/main/res/mipmap-*/ic_launcher.webp`
  - `app/src/main/res/mipmap-*/ic_launcher_round.webp`
  - `app/src/main/res/mipmap-*/ic_launcher_background.png`
- Acceptance criteria:
  - The launcher icon uses `proxy_switcher_vpn_logox1254.png`.
  - Legacy density launcher icons are regenerated.
  - Android 8+ adaptive launcher icons resolve to the new logo instead of the
    default template icon.
- Test/smoke commands:
  - `./gradlew assembleDebug`
- Implementation notes:
  - Generated density-specific legacy webp icons and adaptive background PNGs.
  - Removed the unused default template launcher background resource.
  - Kept `android:icon` and `android:roundIcon` manifest references unchanged.
  - Replaced the old adaptive foreground vector with a transparent layer so the
    bitmap logo is not covered by the default template foreground.
  - Regenerated launcher assets from the updated root PNG on 2026-06-06.
- Dependencies:
  - TASK-000
- Estimated risk: low

### ✅ TASK-209: Add Short README

- Status: done
- Goal: Add a short, clear project README for developers and testers.
- Context files to inspect:
  - `PRD.md` overview, product requirements, MVP limits, and release sections.
  - `Makefile`
  - `VERSION`
- Files likely to change:
  - `README.md`
  - `TASKS.md`
- Acceptance criteria:
  - README explains what the app does in plain language.
  - README lists core capabilities and MVP limitations.
  - README includes basic build, install, and release commands.
  - README includes the app icon and repository badges in the reference style.
- Test/smoke commands:
  - Markdown/source inspection only.
- Implementation notes:
  - Added a concise English README with app purpose, features, limitations,
    debug build path, install command, and release/version notes.
  - Added centered logo image and release/downloads/CI/platform/tooling badges
    matching the reference README style.
  - Updated on 2026-09-11: centered the title below a 120 px logo and grouped
    all badges and the counter in a centered row to match the reference README.
- Dependencies:
  - TASK-208
- Estimated risk: low

### ✅ TASK-210: Add Runtime Debug Logging And Reconnect

- Status: done
- Goal: Make runtime failures diagnosable from device logs and keep VPN alive
  through transient upstream proxy or engine failures by retrying/reconnecting
  before final fail-closed stop.
- Device log findings:
  - Inspected `adb logcat -d -v time` on device `R52W70AW7WA` while the app was
    running.
  - The captured tail had Samsung Knox/VpnManagerService noise and YouTube
    Cronet timeout/connect errors, but almost no app-specific runtime events.
  - `AppLogger` was UI-only, so future debugging needed Android logcat output.
- Context files to inspect:
  - `PRD.md` product requirements, VPN lifecycle, and sing-box core sections.
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/AppLogger.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyTester.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnRuntimeController.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - focused runtime/logger tests.
- Files likely to change:
  - `PRD.md`
  - `TASKS.md`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/AppLogger.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyTester.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnReconnectPolicy.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/service/VpnRuntimeController.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - focused tests for reconnect policy and runtime failure mode.
- Acceptance criteria:
  - AppLogger entries are also visible in Android logcat with a stable tag.
  - Proxy tests log start, success/failure, route label, timeout, target, and
    sanitized failure reason.
  - Upstream monitor logs success, consecutive failures, recovery, reconnect
    attempts, backoff, and final fail-closed reason.
  - A single failed monitor probe no longer immediately stops VPN.
  - Initial start, route switch, runtime upstream failure, and engine runtime
    failure use bounded retry/reconnect attempts.
  - Final behavior remains fail-closed after retry exhaustion; no silent direct
    fallback is introduced.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
  - Device smoke: install APK and verify `ProxySwitcherVPN` appears in logcat.
- Implementation notes:
  - Added `VpnReconnectPolicy` with 3 monitor failures before reconnect and up
    to 5 reconnect attempts with capped exponential backoff.
  - Added `ProxySwitcherVPN` Android logcat output from `AppLogger`.
  - Added detailed proxy-test and upstream-monitor diagnostics with secret
    masking.
  - Added reconnect handling for engine runtime stop callbacks.
- Dependencies:
  - TASK-160
  - TASK-185
- Estimated risk: medium

### ✅ TASK-211: Update Runtime Logging And Reconnect Documentation

- Status: done
- Goal: Align user and project documentation with the new detailed runtime
  logging and bounded retry/reconnect behavior.
- Context files to inspect:
  - `AGENTS.md`
  - `PRD.md`
  - `TASKS.md` TASK-210.
  - `README.md`
  - `docs/qa/manual-vpn-checklist.md`
- Files likely to change:
  - `README.md`
  - `PRD.md`
  - `AGENTS.md`
  - `docs/qa/manual-vpn-checklist.md`
  - `TASKS.md`
- Acceptance criteria:
  - README explains debug log collection with the stable `ProxySwitcherVPN`
    logcat tag.
  - README and PRD no longer say transient upstream failures always stop VPN
    immediately.
  - Source-of-truth docs state bounded retry/reconnect before final fail-closed
    stop and no silent Direct fallback.
  - Manual QA checklist covers retry, reconnect, recovery, and retry exhaustion.
- Test/smoke commands:
  - Markdown/source inspection only.
- Implementation notes:
  - Updated README feature/limit/debug-log sections.
  - Updated PRD failure behavior, privacy/security, test expectations, MVP
    scope, and post-MVP roadmap.
  - Updated AGENTS runtime failure guidance.
  - Updated manual QA logcat command and upstream failure scenario.
- Dependencies:
  - TASK-210
- Estimated risk: low

### ✅ TASK-212: Audit Dependency Licenses And License The Repository

- Status: done
- Goal: Record the licenses of shipped and development dependencies, choose a
  repository license compatible with the embedded libbox artifact, and add the
  required license documentation.
- Context files to inspect:
  - `PRD.md` sections 22 and 24.
  - `gradle/libs.versions.toml`
  - `app/build.gradle.kts`
  - `app/libs/libbox.aar`
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - `tmp/sing-box/LICENSE` and the exact source revision used for libbox.
- Files likely to create/change:
  - `LICENSE`
  - `THIRD_PARTY_NOTICES.md`
  - `docs/legal/dependency-license-audit.md`
  - `README.md`
  - `PRD.md`
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - `TASKS.md`
- Acceptance criteria:
  - The repository has an explicit SPDX-compatible project license decision.
  - Runtime, native, test, and build dependency license families are recorded.
  - The exact sing-box/libbox revision and embedded Go module inventory are
    auditable from the documented commands.
  - Release obligations and any unresolved distribution blockers are stated
    without claiming legal compliance beyond the evidence.
- Test/smoke commands:
  - `./gradlew --offline :app:dependencies --configuration releaseRuntimeClasspath`
  - `./gradlew verifyLibboxArtifact`
  - `go version -m` against an extracted `libbox.so`.
  - `git diff --check`
- Implementation notes:
  - Selected `GPL-3.0-or-later` because the app bundles sing-box
    `v1.13.13`/libbox under GPL-3.0-or-later; added the canonical GPLv3 text.
  - Recorded packaged Gradle families, test/build-only dependencies, the exact
    sing-box revision, and all four native binaries: 89 modules per ABI and 92
    unique module/version coordinates across the AAR.
  - Added third-party attribution and documented required corresponding-source,
    notice, and non-association handling.
  - Kept binary-release compliance explicitly blocked: the current native
    dependency graph contains architecture-specific prebuilt Cronet archives
    whose exact corresponding source and third-party notices are not present
    in their Go modules. Rebuild without that path or publish the exact source
    before the next APK release.
- Dependencies:
  - SPIKE-001
  - TASK-182
- Estimated risk: medium

### ✅ TASK-213: Download And Verify libbox During Build

- Status: done
- Goal: Remove the large libbox AAR from the current source tree and fetch the
  exact audited artifact on demand with deterministic verification and caching.
- Context files to inspect:
  - `app/build.gradle.kts`
  - `app/libs/libbox.aar`
  - `app/libs/libbox.aar.sha256`
  - `.github/workflows/android-ci.yml`
  - `.github/workflows/release.yml`
  - `Makefile`
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - `docs/legal/dependency-license-audit.md`
- Files likely to create/change:
  - `gradle/libbox.properties`
  - `app/build.gradle.kts`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/engine/ProductionVpnWiringTest.kt`
  - `app/libs/libbox.aar` (remove)
  - `app/libs/libbox.aar.sha256` (remove)
  - `.github/workflows/android-ci.yml`
  - `.github/workflows/release.yml`
  - `Makefile`
  - `README.md`
  - `PRD.md`
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - `docs/legal/dependency-license-audit.md`
  - `docs/qa/manual-vpn-checklist.md`
  - `TASKS.md`
- Acceptance criteria:
  - The AAR is fetched from an immutable HTTPS URL and pinned by byte size and
    SHA-256 before it is used.
  - The artifact is cached outside project build outputs, so `clean` does not
    force another download.
  - Required `arm64-v8a` and `x86_64` entries are verified before compilation,
    tests, and release builds.
  - A clean artifact cache can download and verify the AAR; a populated cache
    works with Gradle offline mode.
  - CI caches the verified artifact, and source/license metadata remains
    versioned in the repository.
- Test/smoke commands:
  - clean-cache `downloadLibboxArtifact` and `verifyLibboxArtifact`
  - cached `./gradlew --offline verifyLibboxArtifact`
  - `./gradlew test`
  - `./gradlew assembleDebug`
  - `git diff --check`
- Implementation notes:
  - Added `gradle/libbox.properties` with sing-box `v1.13.13` source commit,
    immutable artifact commit/URL, exact byte size, and SHA-256.
  - Gradle downloads into a version-and-hash-specific user cache, uses a
    temporary file plus atomic replacement, and rejects wrong size, hash, or
    required ABI entries before compilation.
  - `--offline` reuses a verified cache and fails with an actionable message
    when it is absent. `libboxCacheDir`/`LIBBOX_CACHE_DIR` provides a bounded
    cache override for testing or controlled build environments.
  - Removed the AAR and old checksum file from the current tree. The immutable
    artifact remains in the historical commit referenced by the metadata; Git
    history was intentionally not rewritten.
  - Added CI cache steps, `make fetch-libbox`, updated production wiring tests,
    and aligned README, PRD, spike, QA, and license-audit documentation.
  - A clean temporary cache downloaded and verified the artifact; cached
    offline unit tests and debug assembly passed. The built APK's `arm64-v8a`
    and `x86_64` libbox hashes exactly matched the downloaded AAR entries.
- Dependencies:
  - TASK-182
  - TASK-212
- Estimated risk: medium

### ✅ TASK-214: Add Privacy-Safe App Screenshots To README

- Status: done
- Goal: Capture representative application screens with non-sensitive demo
  data and add a compact screenshot gallery to the README.
- Context files to inspect:
  - `README.md`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/HomeScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyListScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/AddEditProxyScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/LogsScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/VpnDiagnosticsScreen.kt`
- Files likely to create/change:
  - `docs/screenshots/home.png`
  - `docs/screenshots/proxies.png`
  - `docs/screenshots/add-proxy.png`
  - `docs/screenshots/logs.png`
  - `docs/screenshots/diagnostics.png`
  - `README.md`
  - `TASKS.md`
- Acceptance criteria:
  - Screenshots come from the real debug application, not mockups.
  - Only reserved/example demo proxy data is visible; no personal device,
    account, endpoint, credential, notification, or destination data appears.
  - Each image is visually inspected for readable and complete UI content.
  - README renders a labeled, reasonably sized gallery without overwhelming
    the project overview.
- Test/smoke commands:
  - `file docs/screenshots/*.png`
  - visual inspection of every PNG
  - README source inspection
  - `git diff --check`
- Implementation notes:
  - Captured five 1080x2400 screenshots from the real debug app on a read-only
    Android API 35 emulator; the connected-phone path was not used because no
    ADB phone was available.
  - Added only safe demo profiles using RFC 5737 TEST-NET addresses
    `192.0.2.10` and `198.51.100.20`, without usernames or passwords.
  - Started Direct VPN to capture real RUNNING state, libbox/TUN diagnostics,
    counters, and filtered lifecycle logs, then stopped VPN before shutting
    down the emulator.
  - Visually inspected every image. No personal notifications, accounts,
    endpoints, credentials, or destinations were present, so blurring was not
    necessary.
  - Added a two-column README gallery and verified GitHub's GFM renderer emits
    all five image elements with the expected paths and alt text.
- Dependencies:
  - TASK-209
- Estimated risk: low

### ✅ TASK-215: Add Proxy String Parsing To Add/Edit Proxy

- Status: done
- Goal: Let the user paste one proxy record in any common text format on the
  Add/Edit proxy screen, parse it into the form fields, and auto-detect the
  protocol when the string does not specify one. Formats follow the
  `~/Projects/proxy-vouch` import contract (`PRD.md` FR-02/FR-03), reduced to
  what this app supports.
- Context files to inspect:
  - `PRD.md` Proxy CRUD section.
  - `~/Projects/proxy-vouch/PRD.md` sections FR-02 and FR-03 (read-only).
  - `~/Projects/proxy-vouch/crates/core/src/parser.rs` (read-only, targeted).
  - `~/Projects/proxy-vouch/src/ImportFormatHelp.tsx` (read-only).
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/AddEditProxyScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyFormValidator.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyTester.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/local/ProxyEntity.kt`
- Files likely to create/change:
  - `PRD.md`
  - `TASKS.md`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyStringParser.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyProtocolDetector.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/AddEditProxyScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/di/ProxyModule.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyStringParserTest.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyProtocolDetectorTest.kt`
- Decisions (agreed with the user on 2026-10-19):
  - Scope is Add/Edit only: one record per parse. The bulk JSON import from
    TASK-203 stays unchanged; no multi-line text import in this task.
  - UI: a "Proxy string" field plus a "Parse" button. Parsing fills
    host/port/username/password/protocol; the user reviews and presses Save.
    Nothing is saved automatically. Parse errors show under the field and do
    not clear already entered form values.
  - Missing protocol triggers network auto-detection right after parsing,
    using `ProxyTester` probes in order HTTPS -> SOCKS5 -> HTTP (as in
    proxy-vouch Auto). Show progress while probing. If no candidate succeeds,
    leave the protocol unselected, show an error, and block Save until the
    user picks a protocol manually. Never silently default to HTTP.
  - `socks5h` maps to `SOCKS5` (DNS already goes through the proxy).
    `socks4`/`socks4a` are recognized but rejected as unsupported. No new
    `ProxyType` or Room migration.
  - IPv6 proxy hosts (`[2001:db8::10]:1080`) are recognized syntactically but
    rejected with an explicit "IPv6 upstream is not supported" error (MVP is
    IPv4-only).
  - CSV/TSV: only a single headerless row in fixed order
    `host,port[,username,password][,protocol]` with `,`, `;`, or TAB
    separators. No header detection or column mapping.
  - Reverse order `username:password:host:port` (F-21) is required: proxyline
    issues proxies in this format. Four colon-separated fields are resolved
    by heuristic: a candidate order is valid when its host field is an IPv4
    address or a dotted DNS name and its port field is an integer 1..65535.
    If only one order is valid, use it. If both are valid (for example
    `1.2.3.4:8080:john.doe:12345`), show an order toggle
    (`host:port:user:pass` / `user:pass:host:port`) and block Save until the
    user chooses. If neither is valid, show a format error.
- Supported formats (proxy-vouch IDs):
  - F-01 `host:port`
  - F-02 `host:port:username:password`
  - F-03 `username:password@host:port`
  - F-04/F-05/F-14 `scheme://[username:password@]host:port[/]` for `http`,
    `https`, `socks5`, `socks5h`
  - F-06/F-07 `host:port[:username:password] protocol`
  - F-08/F-09 `protocol host:port[:username:password]`
  - F-10 `username:password@host:port protocol`
  - F-17 percent-encoded credentials in URI userinfo (decoded exactly once;
    no decoding outside URIs)
  - F-18 space-separated `host port [username password] [protocol]`
  - F-19/F-20 single headerless CSV/TSV row as described above
  - F-21 `username:password:host:port` (proxyline), resolved by the
    heuristic above; also accepted with a protocol token before or after
    the record
- Not supported in this task:
  - F-22 custom column orders, CSV headers, column mapping.
  - F-11/F-12/F-13 IPv6 hosts and F-15/F-16 SOCKS4/4a: recognized, then
    rejected with a specific error.
- Parsing rules (from proxy-vouch FR-03, adapted):
  - Protocol names are case-insensitive. Explicit scheme and a separate
    protocol token must agree; otherwise reject with a conflict error.
  - Missing protocol means auto-detect, not HTTP. Port is required, 1..65535;
    port number never implies a protocol.
  - Host: IPv4 or DNS name, normalized to lowercase. Credentials keep case.
  - URI path other than empty or `/`, query, and fragment are rejected.
  - Compact formats do not allow raw `:`, `@`, or whitespace in credentials;
    use a percent-encoded URI for those.
  - Username is required when a password is present. Control characters are
    rejected. Only outer whitespace is trimmed.
- Security/privacy notes:
  - The raw proxy string and parsed credentials must never be logged.
    Parse/detect log messages use masked values (`sensitiveValues`).
  - Auto-detection sends real connections to the entered proxy; this must be
    visible to the user (progress text) and respect the existing
    `ProxyTester` VPN-protect behavior.
- Acceptance criteria:
  - Every supported format above parses into the correct host, port,
    username, password, and protocol.
  - Unsupported/invalid inputs (SOCKS4/4a, IPv6, bad port, protocol conflict,
    path/query, invalid percent-encoding, password without username) return
    a specific, user-readable error.
  - `user:pass:host:port` from proxyline parses automatically when
    unambiguous; ambiguous four-field records show the order toggle and
    block Save until a choice is made.
  - Strings without a protocol run HTTPS -> SOCKS5 -> HTTP detection; success
    selects the detected protocol, failure leaves it unselected and blocks
    Save until manual selection.
  - Existing manual Add/Edit flow and TASK-203 JSON import keep working.
  - `PRD.md` documents the supported proxy string formats.
  - Logs and UI messages never show the raw string or unmasked password.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
  - Manual: paste each format example on Add proxy, press Parse, verify
    fields; verify auto-detect against a local SOCKS5 and HTTP proxy.
- Implementation notes:
  - Completed on 2026-10-19 test-first: `ProxyStringParserTest` (33 cases),
    `ProxyProtocolDetectorTest` (4 cases), and a `VpnViewModelTest` case were
    written and seen failing before the implementation.
  - Added pure `ProxyStringParser` returning `Success`, `Ambiguous`
    (both field orders), or `Failure`. Errors never include the input or
    credentials, and `ParsedProxyString.toString()` masks credentials.
  - Added `ProxyProtocolDetector` probing HTTPS -> SOCKS5 -> HTTP through the
    existing `ProxyReachabilityTester`, so probes keep its masked logging and
    VPN-protect behavior. `VpnViewModel.detectProxyProtocol` builds it from
    the injected tester, so no DI module change was needed.
  - Add/Edit now has a "Proxy string" field with Parse, a field-order toggle
    for ambiguous records, and a progress row while detecting. The string field
    is cleared after a successful parse so the password stays only in the
    masked field. Save is disabled while detecting and blocked while the order
    or protocol is unselected. A manual protocol choice made during detection
    is not overridden.
  - The ambiguity example was corrected to `1.2.3.4:8080:john.doe:12345`:
    under the agreed dotted-host rule, `admin` is not a host, so
    `1.2.3.4:8080:admin:12345` resolves to host-first without a prompt.
  - Single-label hosts such as `localhost` are accepted in all forms except
    four-field colon records.
  - `PRD.md` documents the supported strings.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed.
    Manual device checks of Parse and live auto-detection were not run.
- Dependencies:
  - TASK-131
  - TASK-132
- Estimated risk: medium

### ✅ TASK-216: Add Proxy String Format Help To Add/Edit Proxy

- Status: done
- Goal: Explain on the Add/Edit proxy screen what a proxy string is and which
  formats Parse accepts, similar to proxy-vouch "Formats & help".
- Context files to inspect:
  - `PRD.md` Proxy CRUD section.
  - `~/Projects/proxy-vouch/src/ImportFormatHelp.tsx` (read-only).
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/AddEditProxyScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyStringParser.kt`
- Files likely to create/change:
  - `PRD.md`
  - `TASKS.md`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyStringFormatHelp.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/AddEditProxyScreen.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyStringFormatHelpTest.kt`
- Decisions (agreed with the user on 2026-10-20):
  - A short supporting text under the Proxy string field.
  - An info icon next to the field opens a "Supported formats" dialog:
    what a proxy string is, grouped examples using reserved example
    addresses/credentials, and rules (auto-detection, SOCKS4/IPv6 not
    supported, percent-encoding, field-order choice, Parse only fills the
    form).
  - UI language stays English, like the rest of the app.
- Acceptance criteria:
  - Help content is defined as data, not inline in composables.
  - Every supported example in the help parses with `ProxyStringParser`
    to the documented result (unit test), and every unsupported example
    fails, so help cannot drift from parser behavior.
  - Examples use only reserved demo values (RFC 5737 / `.example`).
  - The dialog is scrollable and closes with a button.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
- Implementation notes:
  - Completed on 2026-10-20 test-first: `ProxyStringFormatHelpTest` was
    written and seen failing before `ProxyStringFormatHelp` existed.
  - Added `ProxyStringFormatHelp` data (intro, seven example groups, an
    ambiguous example, unsupported examples, rules) and
    `ProxyStringFormatHelpDialog`. Tests check that every supported example
    parses, the ambiguous one asks for field order, unsupported ones fail, and
    all use reserved demo hosts.
  - Add/Edit shows the supporting text under the field when there is no
    parse/detect message, and an info icon between the field and Parse.
  - Examples render as separate tinted blocks so a wrapped example still
    reads as one item; demo credentials were shortened to `user`/`pass` to
    avoid mid-token wrapping on phone width.
  - Smoke commands `./gradlew test` (145 tests) and `./gradlew assembleDebug`
    passed.
  - Visually checked on a read-only Android API 35 emulator (1080x2400):
    field row, supporting text, both halves of the help dialog, proxyline
    parse, ambiguous order toggle, detection progress, detection failure,
    and Save blocked with "Select a protocol.". The connected phone could not
    be updated because its installed CI-signed build has a different
    signature than the local keystore.
- Dependencies:
  - TASK-215
- Estimated risk: low

## Phase 19.6: Background Reliability

Context: on the user's Samsung SM-A165F (Android 15) the VPN periodically
disappears while other apps are in use. `dumpsys activity exit-info` shows 15
`SIGNALED` (SIGKILL) process exits between 2026-08-13 and 2026-10-18 with
importance 125 (foreground service), no crashes, the app not exempt from
battery optimization, and Always-on VPN not configured. In-app logs are
memory-only, so the stop reason is lost with the process.

### ✅ TASK-217: Request Battery Optimization Exemption

- Status: done
- Goal: Let the user exempt the app from battery optimization and show when
  background restrictions can stop the VPN.
- Context files to inspect:
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/HomeScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/diagnostics/VpnDiagnostics.kt`
  - `tmp/sing-box-for-android/.../ServiceSettingsScreen.kt` (read-only pattern).
- Files likely to create/change:
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/background/BackgroundHealth.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/diagnostics/VpnDiagnostics.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/diagnostics/VpnDiagnosticsRepository.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/HomeScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/VpnDiagnosticsScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
  - unit tests for the new diagnostics fields.
- Decisions:
  - Declare `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` and open
    `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` for this package, falling
    back to `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`. The app is
    distributed through GitHub releases; a VPN is an accepted use case.
  - Also report `ActivityManager.isBackgroundRestricted()` (API 28+).
  - State is re-read when the activity resumes.
  - Home shows a warning with a fix action only when the app is optimized or
    background-restricted; the hint mentions Samsung "Sleeping apps".
- Acceptance criteria:
  - Diagnostics show battery optimization and background restriction status.
  - Home shows the warning and opens the system dialog.
  - No VPN behavior changes.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
  - Manual: warning visible, dialog opens, warning disappears after allowing.
- Implementation notes:
  - Completed on 2026-10-20 test-first (`BackgroundHealthTest`,
    `VpnViewModelTest.refreshBackgroundHealthReadsRestrictionsAndLastExit`).
  - Added `vpn/background/BackgroundHealth.kt` (restriction status,
    Android checker, Always-on state holder) and `di/BackgroundModule.kt`.
  - Home shows a warning with "Allow" only when optimized or restricted;
    Settings has "Run in background" and "Always-on VPN" rows; Diagnostics
    has a "Background" section. State refreshes in `MainActivity.onResume`.
  - Emulator check (API 35): warning shown, "Allow" opened the system
    "Let app always run in background?" dialog, after allowing the warning
    disappeared and Diagnostics showed `unrestricted`.
- Dependencies:
  - TASK-151
- Estimated risk: low

### ✅ TASK-218: Persist The Last VPN Stop Reason And Process Exit Info

- Status: done
- Goal: Make it visible after the fact why the VPN stopped, including system
  process kills.
- Context files to inspect:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/settings/SettingsRepository.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ProxySwitcherVpnApp.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/background/VpnStopHistory.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/background/ProcessExitHistory.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ProxySwitcherVpnApp.kt`
  - diagnostics files from TASK-217.
  - unit tests for stop history and exit-info formatting.
- Decisions:
  - Store only the last stop record (time, reason category, message) in the
    existing app settings DataStore; messages are masked with the route's
    credentials and length-limited before storage.
  - Read `ActivityManager.getHistoricalProcessExitReasons` (API 30+) for the
    latest previous process exit; on startup log it once (tracked by its
    timestamp) and show it in Diagnostics.
  - Do not persist full logs (separate item IMP-12).
- Acceptance criteria:
  - User stop, fail-closed stop, permission revoke, and service destroy are
    recorded with distinct reasons.
  - Diagnostics show the last VPN stop and the last process exit, including
    "killed by system while VPN was in foreground".
  - No proxy credentials in stored records.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
  - Manual: stop VPN, kill the process with `adb shell am kill`/`kill -9`,
    reopen, inspect Diagnostics.
- Implementation notes:
  - Completed on 2026-10-20 test-first (`VpnStopHistoryTest`,
    `ProcessExitRecordTest`).
  - `VpnStopHistory` stores the last stop in the settings DataStore,
    masking the route credentials and limiting the message to 300 chars.
    `ProxyVpnService` records USER, FAIL_CLOSED, PERMISSION_REVOKED and
    SERVICE_DESTROYED stops.
  - `ProcessExitHistory` reads `getHistoricalProcessExitReasons`;
    `ProxySwitcherVpnApp` logs the latest unseen exit once on startup.
  - Emulator check: after `am crash` the log showed "crash while the VPN
    service was in foreground"; after `run-as ... kill -9` it showed
    "killed by system (signal 9) while the VPN service was in foreground"
    and Diagnostics showed the same.
- Dependencies:
  - TASK-160
- Estimated risk: low

### ✅ TASK-219: Support System Always-on VPN (IMP-08)

- Status: done
- Goal: Let Android restart the VPN after process kills and on boot through
  the system Always-on VPN setting.
- Context files to inspect:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - Android `VpnService.SERVICE_INTERFACE`, `isAlwaysOn`, `isLockdownEnabled`.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/background/BackgroundHealth.kt`
  - diagnostics/UI files from TASK-217.
  - `PRD.md`, `README.md`.
- Decisions:
  - A start with action `android.net.VpnService` is a system Always-on start
    and starts the last selected route even if the app's `vpnEnabled` flag
    is off. A null-intent sticky restart keeps the existing
    restore-if-enabled behavior.
  - Always-on and lockdown state can only be read inside the running
    service (API 29+); it is published to diagnostics as last seen.
  - Settings show an action that opens system VPN settings.
  - With Always-on, Android may restart the service after a fail-closed stop;
    lockdown keeps traffic blocked meanwhile. This is documented, not
    overridden.
- Acceptance criteria:
  - System Always-on start brings up the VPN with the selected route.
  - Diagnostics show Always-on and lockdown status.
  - README describes Always-on + lockdown as a kill switch.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
  - Manual: enable Always-on, kill the process, confirm the VPN returns.
- Implementation notes:
  - Completed on 2026-10-20 test-first (`VpnServiceCommandTest`).
  - `VpnServiceCommand` maps start actions; `android.net.VpnService` starts
    the selected route. `ProxyVpnService` publishes `isAlwaysOn` /
    `isLockdownEnabled` on every start command.
  - Emulator check: with the VPN stopped in the app, enabling Always-on in
    system VPN settings started the VPN ("System Always-on VPN requested
    VPN start.") and Diagnostics showed `on`.
  - Finding: after a SIGKILL of the app process (the user's
    `exit-info` case), Android 15 neither restarted the sticky service nor
    the Always-on VPN: `Vpn.interfaceRemoved` unbinds the service and no
    restart is scheduled. Recovery is handled by TASK-222.
- Dependencies:
  - TASK-185
- Estimated risk: medium

### ✅ TASK-220: Reduce VPN Process Memory Footprint

- Status: done
- Goal: Lower the process memory that makes it a likely low-memory-killer
  target (150-220 MB RSS observed).
- Context files to inspect:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/engine/LibboxSetup.kt`
  - `tmp/sing-box/experimental/libbox/setup.go`,
    `tmp/sing-box/service/oomkiller/` (read-only).
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/engine/LibboxSetup.kt`
  - `TASKS.md`
- Decisions:
  - Measure `dumpsys meminfo` with the VPN running before and after.
  - Use libbox setup options `oomKillerEnabled=true`,
    `oomKillerDisabled=true` (report-only: never resets connections) and an
    `oomMemoryLimit`, which sets the Go soft memory limit to 3/4 of it and
    frees OS memory when the threshold is reached.
  - Moving the VPN service to a separate process is only evaluated here; it
    needs cross-process runtime state and logs.
- Acceptance criteria:
  - Before/after measurements recorded here.
  - VPN still passes traffic through a proxy on the emulator.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
  - `adb shell dumpsys meminfo com.hightemp.proxy_switcher_vpn`
- Implementation notes:
  - Completed on 2026-10-20 as a measured evaluation; no memory tuning was
    kept.
  - Emulator API 35, debug build, VPN through a local SOCKS5 proxy, four
    sites opened in Chrome, then `dumpsys meminfo` after 20 s idle:
    - baseline: TOTAL RSS 141.7 MB, PSS 154.8 MB, swap PSS 87.3 MB;
      Unknown (anonymous, mostly Go runtime) 27.8 MB RSS + 56.6 MB swap.
    - libbox `oomKillerEnabled=true`, `oomKillerDisabled=true`,
      `oomMemoryLimit=64 MB`: RSS 110.5 / 88.6 MB in two runs, but swap
      grew to 97-111 MB; Unknown RSS + swap stayed at about 83-85 MB.
  - Reverted: the libbox OOM timer compares the whole process RSS
    (`memory.Total()` reads `/proc/self/statm`, 120+ MB) with the limit, so
    it would trigger `FreeOSMemory` continuously, and no real reduction was
    measured.
  - Kept: Diagnostics "Process memory (RSS)" with goroutine count from the
    libbox status stream, so memory can be watched on the phone.
  - Remaining options: R8 for release builds (IMP-03) and a separate
    `:vpn` process (needs cross-process runtime state and logs).
- Dependencies:
  - TASK-186
- Estimated risk: medium

### ✅ TASK-221: Bind IP-literal Proxy Probes To The Non-VPN Network

- Status: done
- Goal: Keep upstream health probes outside the app's own tunnel when the
  proxy host is an IP address.
- Context files to inspect:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyNetworkResolver.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyTester.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyNetworkResolver.kt`
- Implementation notes:
  - Found on 2026-10-20 during TASK-220 measurements: with proxy
    `socks5://10.0.2.2:28461` every upstream monitor probe after TUN
    creation timed out, so the VPN stayed in an endless reconnect loop.
    Domain hosts were bound with `Network.bindSocket`, IP literals were
    not, and `VpnService.protect()` on a not yet connected
    `java.net.Socket` did not keep the probe out of the tunnel.
  - With an active VPN, IP literals are now bound to the same non-VPN
    network as resolved domain hosts (loopback stays unbound). Without a
    non-VPN network the literal is used unbound, as before.
  - Proxyline-style `user:pass:IP:port` proxies are affected, so this can
    also explain VPN outages on the user's phone.
  - Emulator check: 8 of 8 monitor probes succeeded after the fix, 0 of
    all probes before it.
- Acceptance criteria:
  - Monitor probes for IP-literal proxies succeed while the VPN runs.
- Test/smoke commands:
  - `./gradlew test`
  - Manual: start VPN with an IP-literal proxy and check Logs for
    "Upstream monitor probe failed".
- Dependencies:
  - TASK-160
- Estimated risk: medium

### ✅ TASK-222: Restore The VPN After The System Kills The Process

- Status: done
- Goal: Bring the VPN back when Android SIGKILLs the app while it is
  enabled, since neither `START_STICKY` nor Always-on does (TASK-219).
- Context files to inspect:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/background/VpnKeepAlive.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - `app/src/main/AndroidManifest.xml`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/background/VpnKeepAlivePolicyTest.kt`
- Decisions:
  - While the VPN is enabled, an inexact `setAndAllowWhileIdle` alarm
    (60 s, rate-limited by Doze) wakes `VpnKeepAliveReceiver`.
  - The receiver restores only if `vpnEnabled` is still set, the service is
    not active, and VPN permission is still granted; otherwise it cancels.
    User stop, fail-closed stop and permission revoke clear `vpnEnabled`
    and cancel the alarm, so fail-closed behavior is unchanged.
  - Starting a foreground service from the background requires the battery
    optimization exemption from TASK-217; a refused start is logged.
- Implementation notes:
  - Completed on 2026-10-20 test-first (`VpnKeepAlivePolicyTest`).
  - Emulator check with the 3-minute test interval: process SIGKILLed at
    09:47:35, VPN restored at 09:52:32 with the proxy route ("VPN was
    enabled but its service was not running; restoring it."). The interval
    was then reduced to 60 s; the shorter interval was not re-run on the
    emulator.
- Acceptance criteria:
  - After a SIGKILL of the running VPN process, the VPN returns without
    user action when the app may run in background.
  - No restore after user stop or fail-closed stop.
- Test/smoke commands:
  - `./gradlew test`
  - Manual: `adb shell run-as com.hightemp.proxy_switcher_vpn kill -9 <pid>`
    on a debug build, wait 1-2 minutes.
- Dependencies:
  - TASK-217
  - TASK-218
- Estimated risk: medium

## Phase 19.7: Internationalization

Decisions (agreed with the user on 2026-10-20):

- Languages: English (default), Russian, Ukrainian, German, French, Spanish,
  Italian, Portuguese (Brazil), Polish, Chinese (Simplified), Japanese,
  Korean.
- Translate all user-visible text: screens, dialogs, notification, format
  help, statuses and errors shown to the user. Log entries, technical
  diagnostic tokens (for example `libbox_running`,
  `proxy_safe_doh_private_dns_blocked`) and the config preview stay English
  for bug reports.
- Language follows the system, with Android 13+ per-app language settings,
  plus an in-app language picker that also works below Android 13.
- README is fully translated into every app language with a language
  switcher at the top.

### ✅ TASK-223: Add i18n Infrastructure And Language Picker

- Status: done
- Goal: Move user-visible text to Android string resources and let the user
  choose the app language.
- Files likely to create/change:
  - `gradle/libs.versions.toml`, `app/build.gradle.kts` (AppCompat,
    `generateLocaleConfig`).
  - `app/src/main/res/resources.properties`
  - `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/themes.xml`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/i18n/`
    (`UserText`, `AppLanguage`).
  - all screens under `ui/screens/`, `MainActivity.kt`, `VpnViewModel.kt`,
    `ProxyVpnService.kt`, `VpnRuntimeController.kt`, `VpnRuntimeState.kt`,
    `ProxyTester.kt`, `ProxyStringParser.kt`, `ProxyFormValidator.kt`,
    `ProxyTransfer.kt`, `VpnDiagnostics.kt`, `ProcessExitHistory.kt`.
  - affected unit tests.
- Implementation notes:
  - Core layers return `UserText` (string resource id + arguments, or raw
    text) instead of English strings; the UI resolves it with the current
    locale, logs render it in English.
  - The chosen language is stored in app preferences and applied through
    `AppCompatDelegate.setApplicationLocales`; the VPN service and receivers
    wrap their context with it so the notification follows the choice.
  - Completed on 2026-10-20. Added `i18n/UserText.kt` (Res, Plural, Raw;
    `resolve`, `english`, `asString`) and `i18n/AppLanguage.kt` (supported
    languages, picker state, `AppCompatDelegate.setApplicationLocales`,
    `wrap` for the service on Android < 13).
  - `MainActivity` is now an `AppCompatActivity` with an AppCompat DayNight
    theme; `generateLocaleConfig` and `AppLocalesMetadataHolderService`
    (autoStoreLocales) are enabled.
  - Moved 304 strings (1 plural) into `values/strings.xml`. Screens use
    `stringResource`; `ProxyStringParser`, `ProxyFormValidator`,
    `ProxyTester`, `ProxyTransfer`, `VpnRuntimeController`,
    `VpnRuntimeState`, `ProxyVpnService` (status + notification),
    `VpnViewModel` and diagnostics return `UserText`. Logs, the status
    broadcast and the persisted stop message use the English rendering.
  - Tests compare `UserText` values / resource ids instead of English
    strings; 172 unit tests pass.
- Acceptance criteria:
  - No hard-coded user-visible English text left in Compose screens or in
    messages that reach the UI.
  - Language picker in Settings: System default plus the 12 languages;
    the change applies immediately and survives restarts.
  - Unit tests pass.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
  - `./gradlew lintDebug` (MissingTranslation / ExtraTranslation clean).
- Dependencies:
  - TASK-216, TASK-222
- Estimated risk: medium

### ✅ TASK-224: Translate The App Into 11 Languages

- Status: done
- Goal: Provide `values-<locale>/strings.xml` for ru, uk, de, fr, es, it,
  pt-rBR, pl, zh-rCN, ja, ko.
- Implementation notes:
  - Product names, protocol names, and proxy string examples are not
    translated.
  - Translations are machine-produced by the agent; native-speaker review is
    welcome.
  - Completed on 2026-10-20: 295 translatable strings in 11 locales,
    validated for complete keys and matching format arguments; plurals use
    one/few/many/other for ru, uk, pl, one/many/other for fr, es, it,
    pt-BR, one/other for de and other for zh, ja, ko.
  - `./gradlew lintDebug`: no MissingTranslation, ExtraTranslation,
    StringFormat* or MissingQuantity issues.
  - Emulator API 35: switched languages with the in-app picker and checked
    Home and Settings (ru, de), Add proxy and the format help (zh-CN) and
    Diagnostics (ja); the choice persisted after force-stop and showed up as
    the system per-app locale (`cmd locale get-app-locales` → `[de]`).
- Acceptance criteria:
  - Every locale has every translatable string (lint MissingTranslation).
  - Format arguments match the default strings.
  - Home, Settings, Add/Edit, help dialog and Diagnostics visually checked
    on the emulator in at least ru, de, zh-CN and ja.
- Test/smoke commands:
  - `./gradlew lintDebug`
  - Manual emulator screenshots.
- Dependencies:
  - TASK-223
- Estimated risk: low

### ✅ TASK-225: Translate README

- Status: done
- Goal: Provide `README.<lang>.md` for every app language and a language
  switcher line at the top of every README.
- Implementation notes:
  - Completed on 2026-10-20: `README.md` plus `README.<lang>.md` for ru, uk,
    de, fr, es, it, pt-BR, pl, zh-CN, ja, ko, generated from one template so
    sections, commands, links and screenshots match; a language switcher is
    at the top of each file. Added a "Languages" section.
- Acceptance criteria:
  - All 12 READMEs have the same sections, commands and links.
- Dependencies:
  - TASK-224
- Estimated risk: low

### ✅ TASK-226: Show The Product Name As The App Label (IMP-05)

- Status: done
- Goal: Show "Proxy Switcher VPN" instead of `proxy_switcher_vpn` in the
  launcher, the system VPN permission dialog, app settings and the VPN
  session name.
- Files likely to create/change:
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
- Implementation notes:
  - Completed on 2026-10-20. `app_name` became "Proxy Switcher VPN"
    (non-translatable) during TASK-223; `aapt2 dump badging` of the debug
    APK reports `application-label:'Proxy Switcher VPN'`.
  - The VPN session name now uses `R.string.app_name`; the duplicate
    activity label (lint RedundantLabel) was removed, so the launcher uses
    the application label.
- Acceptance criteria:
  - Launcher and system dialogs show "Proxy Switcher VPN".
- Test/smoke commands:
  - `./gradlew test assembleDebug`
  - `aapt2 dump badging app/build/outputs/apk/debug/app-debug.apk`
- Dependencies:
  - TASK-223
- Estimated risk: low

### ✅ TASK-227: Confirm Or Undo Proxy Deletion (IMP-04)

- Status: done
- Goal: Prevent accidental proxy deletion and silent route changes.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyListScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
  - `app/src/main/res/values*/strings.xml`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModelTest.kt`
- Decisions:
  - A non-selected proxy is deleted immediately and a "Proxy deleted"
    snackbar offers Undo, which restores it with the same id.
  - Deleting the selected proxy while the VPN is off asks for confirmation,
    because the route then becomes Direct Connection; Undo also restores the
    selection.
  - The proxy used by the running VPN cannot be deleted; the snackbar asks
    to stop the VPN or choose another route first.
- Implementation notes:
  - Completed on 2026-10-20 test-first (`deletedProxyCanBeRestoredWithItsSelection`,
    `deletingSelectedProxyNeedsConfirmationAndActiveVpnProxyIsBlocked`).
  - Added `ProxyDeleteCheck`, `DeletedProxy`, `proxyDeleteCheck`,
    `onProxyDeleteUndone`; six new strings in all 12 languages.
  - Emulator API 35: undo of a non-selected proxy, confirmation and undo of
    the selected proxy (selection restored), and the blocked case with the
    VPN running were checked.
- Acceptance criteria:
  - No deletion without a way back; no silent switch to Direct.
- Test/smoke commands:
  - `./gradlew test assembleDebug`
- Dependencies:
  - TASK-203, TASK-223
- Estimated risk: low

### ✅ TASK-228: Add A Quick Settings Tile (IMP-07)

- Status: done
- Goal: Start and stop the VPN from Quick Settings without opening the app.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/tile/VpnTileModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/tile/VpnTileService.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/ProxyVpnService.kt`
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/res/drawable/ic_tile_vpn.xml`
  - `app/src/main/res/values*/strings.xml`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/vpn/tile/VpnTileModelTest.kt`
- Decisions:
  - The tile is active while the VPN service is starting or running; the
    subtitle (Android 10+) shows the selected route, "Starting", "Error" or
    "Off".
  - Click: active VPN → stop; inactive with VPN permission → start the
    selected route; without permission → open the app, because the system
    permission dialog needs an activity.
  - The VPN service asks the tile to refresh on every status change.
  - Clicks on a locked device run after unlocking (`unlockAndRun`), so the
    VPN cannot be turned off from the lock screen.
- Implementation notes:
  - Completed on 2026-10-20 test-first (`VpnTileModelTest`, 7 tests).
  - Added `VpnTileModel`/`VpnTileAction`, `VpnTileService` (Hilt, follows
    the in-app language), a monochrome `ic_tile_vpn` icon, the manifest
    entry with `TOGGLEABLE_TILE`, and `tile_label` ("Proxy VPN",
    non-translatable) plus `tile_off` in all languages.
  - Emulator API 35: without VPN permission the tile opened the app; with
    permission it started the VPN (tile "Proxy VPN, Direct Connection",
    VPN connected) and stopped it again (tile "Off").
- Acceptance criteria:
  - Tile reflects VPN state and starts/stops the VPN.
  - Without permission the app opens instead of failing silently.
- Test/smoke commands:
  - `./gradlew test assembleDebug`
  - Manual: add the tile, toggle it with the app closed.
- Dependencies:
  - TASK-185, TASK-223
- Estimated risk: low

### ✅ TASK-229: Proxy Latency, Exit IP, Country, Speed And Bulk Check (IMP-09)

- Status: done
- Goal: Show for every proxy whether it works, its latency, exit IP with
  country flag, and on demand its download speed; check all proxies at once.
- Decisions (agreed with the user on 2026-10-20):
  - Latency: time until the tunnel through the proxy is open (TCP, proxy
    handshake, CONNECT to example.com:443).
  - Exit IP and country: `https://www.cloudflare.com/cdn-cgi/trace`
    (`ip=`, `loc=`) through the proxy, falling back to
    `https://ipinfo.io/json`. The flag is an emoji built from the country
    code.
  - Speed: download about 10 MB from `speed.cloudflare.com/__down` through
    the proxy, reported in Mbit/s; only on demand per proxy.
  - "Test all" checks reachability, latency, exit IP and country for every
    proxy, 4 in parallel, without the speed test.
  - Results are stored in Room with timestamps (database v1 → v2, schema
    export enabled).
  - All checks go through the non-VPN network while the VPN runs, like the
    existing proxy test.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyTester.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyInspector.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyCheckParsers.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/local/ProxyCheckEntity.kt`,
    `ProxyCheckDao.kt`, `AppDatabase.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/repository/ProxyCheckRepository.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/di/DatabaseModule.kt`, `ProxyModule.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyListScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
  - `app/build.gradle.kts`, `app/schemas/`
  - `app/src/main/res/values*/strings.xml`
  - unit tests for parsers, inspector HTTP handling and the ViewModel.
- Implementation notes:
  - Completed on 2026-10-20 test-first: `ProxyCheckParsersTest` (11),
    `HttpsProxyInspectorTest` (4, local HTTP server, TLS stubbed),
    `AppDatabaseSchemaTest`, three new `VpnViewModelTest` cases; 200 unit
    tests pass.
  - `ProxyTester` now exposes `openTunnel` (SOCKS5 or HTTP(S) CONNECT kept
    open) and reports `latencyMillis`; the existing `test()` behaviour is
    unchanged. `HttpsProxyInspector` does TLS with SNI and hostname
    verification over the tunnel and parses plain, Content-Length and
    chunked HTTP/1.1 responses.
  - Room v2 adds `proxy_checks` (one row per proxy) through a hand-written
    `MIGRATION_1_2`; schemas are exported to `app/schemas`, and a unit test
    compares the migration SQL with the exported schema. Deleting a proxy
    deletes its check row.
  - Proxy list: "Test all" action with progress, per-proxy speed button,
    summary line "flag code · exit IP · latency · speed" and the check time
    ("just now" / relative time); Mbit/s uses the app locale's decimal
    separator. 12 new strings in all languages; lint has no new issues.
  - Emulator API 35: installed the previous build (database v1) with two
    proxies and upgraded in place: both proxies survived and the app opened
    without errors. "Test all" via a local SOCKS5 proxy showed flag,
    country, exit IP and latency, the TEST-NET proxy showed "Unavailable";
    the speed test reported about 300 Mbit/s; results persisted after
    force-stop. Checked in English and Russian. The upgrade needed an
    x86_64-only test APK (init script in the scratchpad) because the
    emulator lacked space for two full APKs.
- Acceptance criteria:
  - Per proxy: status, latency, exit IP, country flag, check time; speed
    after the speed test; results survive app restarts.
  - "Test all" runs with bounded parallelism and shows progress.
  - Upgrading from database v1 keeps all proxies.
  - No credentials in logs or results.
- Test/smoke commands:
  - `./gradlew test assembleDebug`
  - Manual: emulator with a local SOCKS5 proxy; upgrade over the previous
    build.
- Dependencies:
  - TASK-132, TASK-221
- Estimated risk: medium

### ✅ TASK-230: Bulk Import Of Proxy Strings (IMP-10)

- Status: done
- Goal: Import many proxy strings at once (pasted text or a .txt/.csv file),
  one record per line, with a per-line preview before saving.
- Decisions (agreed with the user on 2026-10-21):
  - A separate "Import lines" screen, opened from the Import menu on the
    proxy list; the JSON import stays as it is.
  - Every line goes through `ProxyStringParser`; blank lines and `#`
    comments are skipped; at most 1000 records per import.
  - Protocol for lines without one: auto-detection (network probes, 4 in
    parallel, with progress) or one protocol chosen for the whole batch.
    Lines whose protocol cannot be detected are not imported and stay in
    the text field.
  - Ambiguous `a:b:c:d` lines use one field order chosen for the whole
    batch; the choice is shown only when such lines exist.
  - Duplicates (host + port + username): an existing proxy gets the
    password and protocol from the line (a line without a protocol keeps
    the existing protocol in auto mode); unchanged proxies are skipped;
    within the batch the last line wins.
  - The preview masks credentials and never shows passwords.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyLineImport.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ImportProxyLinesScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyListScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/local/ProxyDao.kt`,
    `data/repository/ProxyRepository.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
  - `app/src/main/res/values*/strings.xml`
  - unit tests for the line import planner and the ViewModel.
- Implementation notes:
  - Completed on 2026-10-21 test-first: `ProxyLineImportTest` (10) and two
    `VpnViewModelTest` cases; 212 unit tests pass, lint has no new issues.
  - `ProxyLineImport` is a pure planner (parse, field order, batch protocol,
    duplicates against the list and within the batch, 1000-record limit);
    `VpnViewModel.onImportProxyLines` detects missing protocols 4 at a time
    and saves new and updated proxies in one Room transaction
    (`ProxyDao.saveImported`).
  - Import icon on the proxy list opens a menu: proxy strings or JSON. The
    text field is kept out of saved instance state because it holds
    credentials; files are read up to 1 MB, a UTF-8 BOM is dropped.
  - Emulator API 35: a .txt with comments, a blank line, a duplicate, an
    ambiguous line and two invalid lines showed the expected preview; auto
    mode detected SOCKS5 for a local test proxy and left two TEST-NET lines
    in the field; importing them with HTTP worked; a second file updated a
    password and a protocol and marked an unchanged proxy. No credentials
    in logcat.
- Acceptance criteria:
  - The preview shows per line: new / update / unchanged / duplicate /
    error with the parser message, plus totals.
  - Import adds new proxies and updates existing ones in one batch;
    detection failures are reported and kept for editing.
  - No credentials in logs or the preview.
- Test/smoke commands:
  - `./gradlew test assembleDebug`
  - Manual: emulator, paste a mixed list, import with auto and fixed
    protocol.
- Dependencies:
  - TASK-215
- Estimated risk: low

### ✅ TASK-231: Search, Sort And Groups In The Proxy List (IMP-11)

- Status: done
- Goal: Keep long proxy lists manageable: search, sort and one optional
  group per proxy with a group filter.
- Decisions (agreed with the user on 2026-10-21):
  - One optional group per proxy (Room v2 → v3, nullable `groupName`
    column). Add/Edit has a Group field with suggestions from existing
    groups; the line import can assign a group to the imported proxies;
    JSON export/import carries an optional `group` field.
  - Group filter chips above the list: All, each group, Without group.
  - Search matches label, host, host:port, group, exit country code and
    exit IP from the last check; never username or password.
  - Sort: newest first (default), name, latency (fastest first, failed and
    unchecked last), protocol then exit country.
  - Sort and group filter are kept in DataStore; the search text is not.
  - "Test all" checks the proxies currently shown.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/local/ProxyEntity.kt`,
    `AppDatabase.kt`, `app/schemas/`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/settings/AppSettings.kt`,
    `SettingsRepository.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyListQuery.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyListScreen.kt`,
    `AddEditProxyScreen.kt`, `ImportProxyLinesScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyLineImport.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/ProxyTransfer.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
  - `app/src/main/res/values*/strings.xml`
  - unit tests for the query, migration, settings, transfer and import.
- Implementation notes:
  - Completed on 2026-10-21 test-first: `ProxyListQueryTest` (10), a v2 → v3
    schema test, settings, JSON transfer and line import group tests;
    226 unit tests pass, lint has no new issues.
  - `ProxyListQuery` (pure) filters by group and search text and sorts;
    a stored group that no longer exists falls back to All. Room v3 adds
    `proxies.groupName` via `MIGRATION_2_3` (`ALTER TABLE ... ADD COLUMN`).
  - Proxy list: search field with clear button, sort menu, group chips
    (shown only when groups exist), "nothing found" message, group shown
    on the card; "Test all" checks the proxies currently shown.
  - Add/Edit has a Group field with suggestion chips; the line import has
    an optional group for imported proxies.
  - Emulator API 35: installed the previous build (database v2) with three
    proxies and a check result and upgraded in place: proxies and checks
    survived. Assigned a group by typing and by a suggestion chip, filtered
    by it, sorted by latency, searched by country code, saw the empty
    result message; sort and group filter survived force-stop. The upgrade
    needed space: updates of four preinstalled Google apps were removed on
    the read-only emulator session.
- Acceptance criteria:
  - Upgrading from database v2 keeps proxies and checks.
  - Search, sort and group filter combine; an empty result shows a message.
  - Sort and group filter survive an app restart.
  - No credentials are searched or shown.
- Test/smoke commands:
  - `./gradlew test assembleDebug lintDebug`
  - Manual: emulator upgrade over the previous build; search, sort, groups.
- Dependencies:
  - TASK-229, TASK-230
- Estimated risk: low

### ✅ TASK-232: Export Logs With Redaction (IMP-12)

- Status: done
- Goal: Let the user share or save the in-app logs for a bug report without
  leaking credentials.
- Decisions (agreed with the user on 2026-10-21):
  - Logs screen gets an Export action: a dialog with "Share" (system share
    sheet, file through a `FileProvider`) and "Save to file" (system file
    picker).
  - Plain text report: header (app version, Android version, device model,
    app language, time), the diagnostics section in English, then all log
    entries in English.
  - A switch "Hide addresses and domains", on by default: saved proxy hosts
    and labels become `proxy-N`, public IPv4 addresses `ip-N`, domain names
    `domain-N` (the same value always gets the same tag). Proxy usernames
    and passwords are always replaced with `***`, even with the switch off.
  - Logs stay memory-only; persisting them is out of scope.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/LogExport.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/LogsScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
  - `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/file_paths.xml`
  - `app/src/main/res/values*/strings.xml`
  - unit tests for the redactor and the report.
- Implementation notes:
  - Completed on 2026-10-21 test-first: `LogExportTest` (7) and a
    `VpnViewModelTest` case; 234 unit tests pass, lint has no new issues.
  - `LogRedactor` replaces saved values as whole words (longest first) and,
    with the switch on, tags public IPv4 addresses and domain names.
    Private, loopback and CGNAT addresses, CIDR routes (`128.0.0.0/1`),
    class and package names (`java.net...`, `io....`) and file names
    (`.kt`, `.log`, `.json`, ...) are left readable.
  - `VpnDiagnostics.exportFields()` renders diagnostics in English,
    including counters and the masked config preview. The header uses
    `PackageManager` for the version.
  - Share writes `cacheDir/exports/<name>.txt` (older exports are deleted)
    and shares it through a `FileProvider` limited to that directory.
  - Emulator API 35: with a running VPN through a proxy with a login, Save
    with the switch on produced a report without logins, passwords, proxy
    hosts, the test domain or public IPs; the first run showed the route
    `128.0.0.0/1` tagged, so CIDR routes were excluded and retested. Save
    with the switch off showed hosts and routes, still without
    credentials. Share opened the system share sheet with the file.
- Acceptance criteria:
  - The exported file never contains saved usernames or passwords.
  - With the switch on it contains no saved proxy hosts or labels, public
    IPv4 addresses or domain names.
  - Share and Save work on the emulator.
- Test/smoke commands:
  - `./gradlew test assembleDebug lintDebug`
  - Manual: emulator, export with the switch on and off, inspect the file.
- Dependencies:
  - TASK-140, TASK-151
- Estimated risk: low

### ✅ TASK-233: Proxy List Visual Fixes

- Status: done
- Goal: Fix three issues reported by the user on the proxy list.
- Changes:
  - The selected card is marked with a 2 dp primary border and the check
    icon instead of a `primaryContainer` fill; with Samsung dynamic colors
    the fill clashed with the red "Unavailable" text.
  - The list has 96 dp bottom padding, so the add button no longer covers
    the delete button of the last card.
  - The search placeholder is a single word ("Search"/"Поиск" in all
    languages) and is limited to one line with an ellipsis.
- Files changed:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyListScreen.kt`
  - `app/src/main/res/values*/strings.xml`
- Verification:
  - `./gradlew test assembleDebug lintDebug`: 234 tests pass, no new lint
    issues.
  - Emulator API 35 in Russian, light and dark theme: the selected
    unavailable proxy is readable, the last card's actions are clear of the
    add button after scrolling to the end, the placeholder fits one line.

### ✅ TASK-234: Choose An SSH Client Library For Checks (IMP-24)

- Status: done
- Goal: Pick the Kotlin/Java SSH library used for proxy checks and host key
  discovery before the SSH upstream is implemented.
- Decision: `com.github.mwiede:jsch` 2.28.8 (Revised BSD; bundled JZlib
  Revised BSD, jBCrypt ISC) with `org.bouncycastle:bcprov-jdk18on` 1.86
  (MIT). All are GPL-3.0-compatible.
- Results (throwaway instrumented test on the API 35 emulator against a local
  OpenSSH 9.7 container; not committed):
  - JSch + BouncyCastle: password and all seven keys pass (ed25519, rsa
    OpenSSH, rsa PEM, ecdsa P-256; ed25519, rsa and ecdsa P-384 with a
    passphrase) and open a `direct-tcpip` channel; the server key is
    `ssh-ed25519` with the same SHA256 fingerprint as OpenSSH reports. A
    wrong passphrase fails with "Incorrect passphrase provided".
  - JSch without BouncyCastle (Android JCA only): ed25519 user keys fail and
    the server key falls back to ecdsa, so BouncyCastle is required.
  - sshj 0.41.2 passes the same cases but needs bcprov, bcpkix, bcutil,
    SLF4J and asn-one, and the full BC provider has to replace Android's
    built-in `BC` provider process-wide. Rejected.
  - A PuTTY `.ppk` key fails inside JSch with an unhelpful
    `NumberFormatException`; the app must detect the PuTTY header itself.
- API 24: no API 24 emulator image could be installed in this environment.
  Static check against `api-versions.xml`: JSch's calls above API 24
  (`String.join`, `Long.compareUnsigned`, `Integer.toUnsigned*`) are
  backported by D8 (verified in the dex); `java.time` and `java.nio.file`
  are only used by OpenSSH certificates, SFTP, `~/.ssh/config` and the
  ssh-agent connector, which the app does not use. The BouncyCastle
  classes JSch uses have no references above API 24. Remaining risk: run
  the SSH check on an API 24 device or emulator in TASK-235.
- Size: release APK (x86_64 only, no R8) grows by 2.4 MB (83.3 → 85.7 MB);
  dex grows from 45 MB to 51 MB uncompressed.
- Build: JSch and bcprov both ship `META-INF/versions/*/OSGI-INF/MANIFEST.MF`;
  exclude it in `packaging.resources`.
- License audit and third-party notices are updated in TASK-235, when the
  dependency is actually added.
- Files changed:
  - `TASKS.md`, `docs/IMPROVEMENT_PLAN.md`

### ✅ TASK-235: Add SSH Upstream Proxy Type (IMP-24)

- Status: done
- Goal: Route all VPN TCP traffic through an SSH server using the sing-box
  `ssh` outbound.
- Decisions: see IMP-24 in `docs/IMPROVEMENT_PLAN.md` (agreed 2026-11-15).
- Implementation notes:
  - `ProxyType.SSH`; Room v3 → v4 with nullable `privateKey`,
    `privateKeyPassphrase` and `hostKey` columns, migration test and
    exported schema. `username` and `password` are reused; default port 22.
  - `SingBoxConfigGenerator`: `ssh` outbound with `server`, `server_port`,
    `user`, `password`, inline `private_key`, `private_key_passphrase` and
    `host_key` = the confirmed key. Never `private_key_path`.
  - Start is refused with a clear error while an SSH proxy has no confirmed
    host key; a host key mismatch stops the VPN fail-closed and is shown as
    such (no silent fallback to Direct).
  - Add/Edit: SSH in the protocol selector; private key field (paste or pick
    a file), passphrase, host key field, "Fetch server key" action showing the
    SHA256 fingerprint for confirmation. Changing host or port clears the
    confirmed key.
  - Checks: `ProxyTester` opens a `direct-tcpip` channel through the library
    from TASK-234; latency, exit IP and geo work as for SOCKS5/HTTP. A first
    check without a confirmed key asks for confirmation; a changed key fails
    with a warning and an explicit "Trust new key" action.
  - Upstream monitor keeps its TCP reachability probe to the SSH port.
  - Masking: password, private key and passphrase are added to
    `sensitiveValues()`, `LogRedactor`, diagnostics and config preview;
    `ProxyEntity.toString()` hides them.
  - Import/export: `ssh://user:pass@host:port` in quick and line import
    (explicit scheme only); JSON carries `privateKey`,
    `privateKeyPassphrase`, `hostKey`. Export dialog gets one "Include
    passwords and keys" checkbox, on by default, for all proxy types.
  - Strings for all 12 locales; PRD proxy type list, README limits/features.
  - From TASK-234: add `jsch` 2.28.8 and `bcprov-jdk18on` 1.86, exclude
    `META-INF/versions/*/OSGI-INF/MANIFEST.MF`, set the JSch `ssh-ed25519`,
    `keypairgen.eddsa` and `xdh` implementations to the `com.jcraft.jsch.bc`
    classes explicitly, and open JSch sockets through the same protected
    socket path as the existing SOCKS5/HTTP checks.
  - sing-box compares the server key byte for byte but negotiates the key
    algorithm itself, so the generated outbound also sets
    `host_key_algorithms` from the confirmed key type (for RSA:
    `rsa-sha2-512`, `rsa-sha2-256`).
  - Reject PuTTY `.ppk` keys with a clear message before JSch or sing-box
    sees them.
  - Update `docs/legal/dependency-license-audit.md` and
    `docs/THIRD_PARTY_NOTICES.md` for JSch, JZlib, jBCrypt and
    BouncyCastle.
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/data/local/ProxyEntity.kt`,
    `AppDatabase.kt`, `app/schemas/`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/singbox/SingBoxConfigGenerator.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/proxy/ProxyTester.kt`,
    `ProxyStringParser.kt`, `ProxyLineImport.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/ProxyTransfer.kt`,
    `LogExport.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/AddEditProxyScreen.kt`,
    `ProxyListScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/res/values*/strings.xml`
  - `PRD.md`, `AGENTS.md` (supported proxy types), `docs/README*.md`
  - `gradle/libs.versions.toml`, `app/build.gradle.kts`
  - `docs/legal/dependency-license-audit.md`, `docs/THIRD_PARTY_NOTICES.md`
- Acceptance criteria:
  - Config generator tests: password, key, key + passphrase, host key; no
    `private_key_path`; DNS stays proxy-safe; UDP/443 still blocked.
  - Masking tests: no password, key or passphrase in logs, diagnostics,
    config preview, `toString()` or redacted log export.
  - Migration 3 → 4 test; transfer round trip with and without secrets;
    `ssh://` parser tests.
  - Manual on the emulator with a local `sshd`: VPN works with password and
    with key auth, exit IP is the SSH server, DNS leak check passes, a
    changed server key stops the VPN with an error.
  - SSH check with key auth on an API 24 device or emulator.
- Test/smoke commands:
  - `./gradlew test assembleDebug lintDebug`
  - `docs/qa/manual-vpn-checklist.md` SSH section (added in this task).
- Dependencies:
  - TASK-234
- Estimated risk: medium-high
- Result:
  - `ProxyType.SSH`, Room v4 (`privateKey`, `privateKeyPassphrase`,
    `hostKey`; `MIGRATION_3_4`, schema `4.json`, schema test).
    `ProxyEntity.sensitiveValues()` replaces three local copies and also
    covers the key and passphrase; `withoutStaleSshFields()` drops SSH fields
    when the type is not SSH (editor, line import, JSON import).
  - `proxy/SshKeys.kt`: host key parsing (`.pub` and `known_hosts` lines,
    type checked against the key data), SHA256 fingerprint, pinned algorithms,
    private key checks (OpenSSH/PEM block, PuTTY rejected, 16 KB limit).
  - `proxy/SshConnector.kt` (JSch + BouncyCastle): sessions over the same
    protected, non-VPN sockets as the other checks; `direct-tcpip` channels
    are bridged to a loopback socket so `ProxyInspector` layers TLS on them
    unchanged; banner probe; host key fetch without credentials.
  - `SingBoxSshOutbound`: user, password, inline key, passphrase (all masked
    in the preview), `host_key`, `host_key_algorithms`, `domain_resolver`;
    the generator refuses an SSH proxy without a confirmed key.
  - Permanent failures: `ProxyTestResult.permanent` (validation errors,
    unconfirmed or changed server key, rejected credentials, unreadable key)
    flows through `VpnRuntimeControllerResult.Failure.permanent`; the retry
    loop stops at once and the VPN shows that error. Without this a changed
    key retried forever with unlimited reconnects.
  - Upstream monitor: for SSH most probes read the banner; every 12th probe
    (about once a minute) runs the full handshake. A permanent probe failure
    skips the failure threshold, so a key change during a session stops the
    VPN.
  - UI: SSH in the protocol selector (port 22 by default); private key field
    with "From file" and "Clear key", passphrase, server key with type and
    fingerprint, "Get key" (confirmation dialog, warning when it differs from
    the saved key) and "Enter manually". Host or port edits clear the key.
    Username label drops "(optional)" for SSH. Export dialog switch "Include
    passwords and keys" (on by default). Format help lists `ssh://`.
  - Strings: 30 new keys and 3 updated keys in all 12 locales.
  - Docs: PRD, AGENTS.md, README (12 languages), QA checklist SSH section,
    license audit and third-party notices.
- Deviation from the plan: the list's Check does not ask for key
  confirmation; an unconfirmed key fails with "open the proxy and get the
  server key", and trusting a new key happens in the editor.
- Verification:
  - `./gradlew test lintDebug`: 259 tests pass; lint has no errors; the only
    new warning is `AuthLeak` on the `ssh://user:pass@…` format help example,
    like the three existing examples.
  - Emulator API 35, Russian, against a local OpenSSH 9.7 container:
    fingerprint matches `ssh-keygen`; Check works with a password and with an
    ed25519 key with passphrase loaded from a file (also while the VPN runs);
    VPN works with both, sshd logs `Accepted password`/`Accepted publickey`,
    DoH (`1.1.1.1:443`) goes through sshd; a changed key stops the VPN at
    once on start and within 51 s during a session; the editor warns about the
    changed key; export without secrets keeps only username and server key.
- Remaining risks:
  - Not run on API 24 (no image could be installed); static checks from
    TASK-234 apply.
  - The banner probe makes sshd log one "Connection closed" line every 5 s;
    aggressive fail2ban modes might count it.
  - JSch sessions use the 4 s check timeout as read timeout, which is fine for
    the short checks but would end an idle session.
  - SSH keys are stored like passwords (plaintext Room, see IMP-01); release
    notice bundling (license audit item 2) is still open.

### ✅ TASK-236: Validate sing-box Routing Rules On Android (IMP-13)

- Status: done
- Goal: Prove the routing building blocks in libbox 1.13.13 on a device
  before the routing model is built, and pick the country data source.
- Decisions: see IMP-13 in `docs/IMPROVEMENT_PLAN.md` (agreed 2026-12-06).
- Method: throwaway hooks (not committed) let the debug app start libbox
  with a hand-written config from `filesDir` and write the sing-box debug
  log to a file. API 35 emulator; two `ssh` outbounds (`proxy`, `proxy-2`)
  to the local `pswvpn-sshlab` container plus `direct`; probes are HTTP
  requests with chosen `Host` headers sent with `nc` from `adb shell`
  (uid 2000, `com.android.shell`) and `ping` for DNS. Source reading in
  `tmp/sing-box` (commit `83b7304` = 1.13.13).
- Results:
  - Several outbounds at once work: both SSH outbounds held sessions and
    carried connections, `final` = `proxy`.
  - Route rules on sniffed HTTP Host (same path as TLS SNI): `user_id`,
    `package_name`, `domain` + `domain_suffix`, `domain_keyword`,
    `domain_regex`, `action: reject` and a local `rule_set` (domain and
    `ip_cidr`, `format: source`) all matched as expected.
    `domain_suffix: example.com` matches `a.example.com` and not
    `badexample.com`, so a plain line maps to `domain_suffix` directly.
  - `package_name` depends on the owner lookup. On Android 10+ libbox calls
    our `findConnectionOwner` and gets package names. On Android 7–9
    (`useProcFS`) libbox resolves the socket through procfs and returns
    only the UID, so `package_name` never matches there. **Use `user_id`**
    (UID from `PackageManager` at config time); it matches on every API
    level. sing-box already looks up the owner of every connection on
    Android (`needFindProcess` is forced on), with a 200 ms cache, so app
    rules add no new per-connection cost.
  - `exclude_package` in the tun inbound reaches `TunOptions`; with
    `addDisallowedApplication` in `openTun` the VPN UID range became
    `{0-1999, 2001-99999}` and the excluded app's traffic never reached
    sing-box.
  - DNS rules: `domain`/`domain_suffix` → server with that target's `detour`
    and `action: reject` work. **`user_id`/`package_name` in DNS rules never
    match** (the owner is found, but the hijacked DNS message is not matched
    against it), so DNS can follow domain rules only; app rules leave DNS
    on the default route.
  - **A rule-set with `ip_cidr` inside a DNS rule sends every query to that
    rule's server first** and only then rejects the answer by address and
    retries. With a direct server this leaks all queries to the direct
    DoH path. Country IP rule-sets must never appear in DNS rules.
  - LAN bypass: `route_address` = IPv4 space minus 10/8, 172.16/12,
    192.168/16, 169.254/16, 224/4 and 255.255.255.255 (67 prefixes,
    computed in Kotlin, works without `excludeRoute`). A host web server at
    `10.0.2.2` answered with the VPN on and sing-box saw no connection; the
    TUN DNS `172.19.0.2` keeps working through the interface route of
    `172.19.0.0/30`. Chosen over `ip_is_private → direct` because
    multicast/broadcast never enter gVisor.
- Country data:
  - geoip: **DB-IP IP to Country Lite** (CC BY 4.0, monthly; attribution
    "IP Geolocation by DB-IP" with a link). MaxMind GeoLite2 is rejected:
    its EULA requires deleting old versions within 30 days of a new release,
    which a database bundled in the APK cannot do (sing-geoip is built from
    GeoLite2). IPinfo Lite is CC BY-SA 4.0 and needs a token.
  - Size: the 2026-12 DB-IP file has 247 country codes; merged IPv4 ranges
    encoded as `.srs` IP sets total about 1.9 MB (RU 51 KB, US 340 KB,
    DE 106 KB, GB 124 KB, CN 28 KB, UA 18 KB).
  - Domains: v2fly `domain-list-community` (MIT) has country-wide lists
    only for RU (`category-ru`), IR (`category-ir`) and CN
    (`geolocation-cn`); other country categories are narrow (bank, scholar).
    Proposal for TASK-240: every country preset gets its ccTLD suffix
    (`.de`, `.ru` + `.su` + `.xn--p1ai`, ...), plus the v2fly list for RU,
    IR and CN.
  - Build: running a downloaded sing-box binary and Go toolchain downloads
    are not permitted in this environment. The `.srs` IP-set format is small
    (magic `SRS`, version, zlib stream of rules; an IP set is a list of
    from/to ranges), so a script in `tools/` can write IP rule-sets itself;
    domain lists, which use a succinct trie in `.srs`, ship as
    `format: source` JSON. Each generated file must be loaded once by libbox
    in a test.
- Not verified: API 24–28 (no system image can be installed here). The
  `user_id` decision avoids the known procfs gap; the procfs lookup itself
  still needs a check on a real Android 7–9 device.
- Files changed:
  - `TASKS.md`, `docs/IMPROVEMENT_PLAN.md`

### ✅ TASK-237: Bypass Local Networks Option (IMP-13)

- Status: done
- Goal: Keep LAN traffic out of the VPN so routers, printers and casting
  work while the VPN is on.
- Implementation notes:
  - Setting "Local networks bypass VPN" in DataStore, on by default.
  - Ranges: 10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16, 169.254.0.0/16,
    224.0.0.0/4, 255.255.255.255/32. Not 100.64.0.0/10.
  - `route_address` = IPv4 space minus these ranges, computed in
    `TunConfig` (validated in TASK-236). The TUN DNS address and private
    DNS (853) reject rule keep working.
  - Settings screen switch with a short explanation; diagnostics shows the
    state; changing it while the VPN runs applies on the next start (or
    restarts the VPN, as other settings do).
- Files likely to create/change:
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/vpn/TunConfig.kt`,
    `vpn/singbox/SingBoxConfigGenerator.kt`
  - settings DataStore/repository, `ui/screens/SettingsScreen.kt`,
    diagnostics screen
  - `app/src/main/res/values*/strings.xml`
- Acceptance criteria:
  - Unit tests: CIDR complement is exact (no overlap, no gap), TUN address
    and DNS address stay routed, option off = current routes.
  - Manual: router web UI opens over Wi-Fi with the VPN on; exit IP still the
    proxy; DNS leak check passes.
- Test/smoke commands:
  - `./gradlew test assembleDebug lintDebug`
- Dependencies:
  - TASK-236
- Estimated risk: low-medium
- Result:
  - `TunConfig.mvpDefault(bypassLocalNetworks)` builds the 67-prefix
    complement with the new `Ipv4Cidr` helper; `VpnRuntimeController.start`
    takes the option and creates the generator per start; `ProxyVpnService`
    reads it once per start/reconnect sequence.
  - `AppSettings.bypassLocalNetworks` (DataStore `bypass_local_networks`,
    default on); switch with a description in the Settings dialog. While the
    VPN runs, changing it re-applies the saved route through
    `ACTION_SWITCH_ROUTE` without an explicit proxy id (after the value is
    saved, so the service reads the new value).
  - Diagnostics: the IPv4 row shows `enabled_local_networks_bypass_vpn` /
    `enabled`; the masked config preview uses the same routes.
  - Strings `settings_local_networks`, `settings_local_networks_body` in 12
    locales; QA checklist section "Local Networks Bypass".
- Verification:
  - `./gradlew testDebugUnitTest` — 265 tests pass (6 new: exact complement,
    TUN address/DNS kept, empty complement, generator routes for proxy and
    Direct, diagnostics row/preview, setting default and persistence).
  - `assembleDebug lintDebug` — no new lint issues.
  - API 35 emulator, Direct route: default on → routes start at
    `0.0.0.0/5`, a host web server at `10.0.2.2` answers, DNS resolves;
    switching off while running → log `localNetworksBypass=false`, routes
    `0.0.0.0/1` + `128.0.0.0/1`; switching on again restores the complement;
    Diagnostics shows the new value.
- Files changed:
  - `vpn/tun/TunConfig.kt`, `vpn/tun/Ipv4Cidr.kt` (new),
    `service/VpnRuntimeController.kt`, `vpn/ProxyVpnService.kt`
  - `data/settings/AppSettings.kt`, `data/settings/SettingsRepository.kt`,
    `ui/viewmodel/VpnViewModel.kt`, `ui/screens/HomeScreen.kt`,
    `MainActivity.kt`
  - `vpn/diagnostics/VpnDiagnostics.kt`, `VpnDiagnosticsRepository.kt`
  - `res/values*/strings.xml`, `docs/qa/manual-vpn-checklist.md`
  - tests: `TunConfigTest`, `SingBoxConfigGeneratorTest`,
    `VpnDiagnosticsTest`, `SettingsRepositoryTest`

### TASK-238: Routing Rules Core (IMP-13)

- Status: split into TASK-238.1 … TASK-238.4 (2026-12-06) so that storage,
  parsing and config generation land and are tested before the VPN runtime
  uses them. Until TASK-238.4 the app behaves exactly as before.
- Shared rules for all four:
  - Target = kind (DIRECT / PROXY / BLOCK) + nullable `proxyId`; PROXY whose
    proxy no longer exists means "proxy deleted" and is generated as reject.
  - Fixed order: LAN (TASK-237, routes) → apps → domain lists → country
    presets (TASK-240) → main route.
  - Fail-closed everywhere: no rule ever falls back to Direct or to the main
    proxy when its target is missing or down.

### ✅ TASK-238.1: Routing Rules Storage (IMP-13)

- Status: done
- Goal: Persist routing rules without changing VPN behavior.
- Implementation notes:
  - Room v4 → v5, hand-written migration, exported schema:
    `route_app_rules` (packageName PK, targetKind, targetProxyId),
    `route_domain_lists` (id, name, enabled, targetKind, targetProxyId,
    rules TEXT, position), `route_country_presets` (code PK, enabled,
    targetKind, targetProxyId). No foreign keys to `proxies`: a deleted
    proxy must leave the dangling id so the rule blocks.
  - `RoutingDao`, `RoutingRepository` (flows, upserts, reorder lists,
    `countRulesUsingProxy(id)` for the delete warning).
  - Master switch `routingEnabled` in DataStore, default off (nothing changes
    for existing users until they add rules).
  - Domain model `RoutingRules` (apps, lists, presets, enabled) built from
    the repository; `RouteTarget` sealed type.
- Files likely to create/change:
  - `data/local/` (new entities, `RoutingDao.kt`, `AppDatabase.kt`),
    `app/schemas/.../5.json`, `di/DatabaseModule.kt`
  - `data/repository/RoutingRepository.kt` (new), `vpn/routing/` (model)
  - `data/settings/AppSettings.kt`, `SettingsRepository.kt`
- Acceptance criteria:
  - Migration 4 → 5 SQL matches the exported schema (schema test like v3/v4);
    existing proxies survive the migration.
  - Repository tests (Robolectric/in-memory Room if available, otherwise DAO
    contract tests): CRUD, ordering, dangling proxy id kept after proxy
    delete, rule count per proxy.
- Test/smoke commands:
  - `./gradlew testDebugUnitTest assembleDebug`
- Dependencies:
  - TASK-236
- Estimated risk: medium (database migration)
- Result:
  - Entities `RouteAppRuleEntity`, `RouteDomainListEntity`,
    `RouteCountryPresetEntity` with `RouteTargetKind` (stored as TEXT);
    `RoutingDao` incl. `countRulesUsingProxy` and transactional reorder;
    Room v5 with `MIGRATION_4_5` (`CREATE_ROUTING_TABLES_V5`), schema
    `5.json`; no foreign keys or indices.
  - `vpn/routing/RoutingRules.kt`: `RouteTarget` (PROXY without an id →
    Block), `RoutingRules` with `activeRuleCount` and `usedProxyIds`.
  - `RoutingRepository`: rules flow combined with the master switch, app
    target (null = default), domain lists (append, update, delete, reorder),
    country presets (code upper-cased), rule count per proxy.
  - `AppSettings.routingEnabled` (DataStore `routing_enabled`, default off).
  - `room-testing` for instrumented tests; exported schemas are added to the
    androidTest assets.
- Verification:
  - `testDebugUnitTest`: 275 tests pass (10 new: schema v4 → v5, target
    mapping, active rules / used proxies, repository via fake DAO, settings).
  - Instrumented `RoutingMigrationTest` on the API 24 emulator (run with
    `adb -s emulator-5554 shell am instrument`, not `connectedAndroidTest`,
    so no other device is touched): migration 4 → 5 keeps a proxy row and
    validates against `5.json`; real SQL: rule count per proxy, a deleted
    proxy leaves its rules pointing at the old id. Both pass. The app starts
    on API 24 with the new database.
  - `lintDebug`: no new issues except "newer version available" for the
    added test dependencies.
- Files changed:
  - `data/local/RoutingEntities.kt`, `RoutingDao.kt` (new), `AppDatabase.kt`,
    `app/schemas/.../5.json`, `di/DatabaseModule.kt`
  - `data/repository/RoutingRepository.kt`, `vpn/routing/RoutingRules.kt`
    (new)
  - `data/settings/AppSettings.kt`, `SettingsRepository.kt`
  - `gradle/libs.versions.toml`, `app/build.gradle.kts`
  - tests: `AppDatabaseSchemaTest`, `RoutingRulesTest`,
    `RoutingRepositoryTest`, `SettingsRepositoryTest`, androidTest
    `RoutingMigrationTest`

### ✅ TASK-238.2: Domain Rule Parser (IMP-13)

- Status: done
- Goal: Turn a domain list text into sing-box matchers with per-line errors.
- Implementation notes:
  - Lines: plain `example.com` → `domain_suffix` (TASK-236: label-aware);
    `full:` → `domain`; `keyword:` → `domain_keyword`; `regexp:` →
    `domain_regex`; `#` comments and blank lines ignored; whitespace trimmed;
    IDN converted to punycode (`IDN.toASCII`), lower-cased.
  - Validation: hostname syntax for plain/full; `regexp:` must compile with
    `java.util.regex` and must not use constructs RE2 rejects (lookahead,
    lookbehind, backreferences, possessive quantifiers, atomic groups);
    unknown prefix is an error. Limits: 5 000 lines per list, 253 chars per
    domain, 1 000 chars per regex.
  - Result: `ParsedDomainList(domains, suffixes, keywords, regexes, errors:
    List<LineError(line, UserText)>)`; a list with errors is not used by the
    generator and the UI shows the errors (TASK-239).
- Files likely to create/change:
  - `vpn/routing/DomainRuleParser.kt` (new), strings for the error messages
    (12 locales)
- Acceptance criteria:
  - Unit tests for every prefix, comments, IDN, duplicates, each rejected
    RE2 construct, limits, error line numbers.
- Test/smoke commands:
  - `./gradlew testDebugUnitTest`
- Dependencies:
  - none
- Estimated risk: low
- Result:
  - `vpn/routing/DomainRuleParser.kt`: `ParsedDomainList` (domains,
    suffixes, keywords, regexes, errors; `isUsable`, `isEmpty`) and
    `DomainRuleError(line, UserText)`. Also accepts `.example.com`,
    `*.example.com` and `domain:` as the plain (suffix) form; trailing dots,
    case and duplicates are normalized; IDN → punycode via `java.net.IDN`.
  - RE2 check is a small scanner that skips escapes and character classes,
    so `\+\+` or `[(?=]` are not false positives.
  - Strings `routing_rule_error_*` (7) in 12 locales.
- Verification: 8 new unit tests (every prefix, normalization, IDN, error
  line numbers, each rejected RE2 construct, look-alike valid regexes,
  limits, empty text); full suite 283 tests pass.
- Why the RE2 filter is needed: libbox compiles `domain_regex` while building
  the config, so a lookahead makes the whole VPN start fail (confirmed by the
  instrumented `RoutingConfigCheckTest.libboxRejectsARegexRe2CannotCompile`,
  TASK-238.3).
- Files changed:
  - `vpn/routing/DomainRuleParser.kt` (new), `res/values*/strings.xml`
  - test: `DomainRuleParserTest`

### ✅ TASK-238.3: Routing Config Generation (IMP-13)

- Status: done
- Goal: Generate sing-box outbounds, route rules and DNS rules from a
  resolved routing plan; pure code, fully unit-tested.
- Implementation notes:
  - Input `RoutingPlan` (already resolved, no Android calls): app rules as
    UIDs + target, parsed domain lists + target, extra proxies with their
    endpoints, excluded packages for Direct apps. Built by TASK-238.4.
  - Generator: one outbound per used proxy (`proxy-<id>`, same mapping as
    the main proxy incl. SSH host key pinning); main route stays `proxy` /
    `direct`. Route rules after sniff / hijack-dns / 853 reject / UDP 443
    drop: `user_id` rules → domain list rules → final. Block and deleted
    proxy → `action: reject`. Direct apps → tun `exclude_package` (new
    field in `SingBoxTunInbound`). Rules work for both `generate` and
    `generateDirect`.
  - DNS: DoH server per used target (`doh-direct` without detour,
    `doh-<id>` with detour `proxy-<id>`); DNS rules only from domain lists
    (Block → DNS `reject`); never `user_id`, `package_name` or an `ip_cidr`
    rule-set in DNS rules (TASK-236). Bootstrap DNS for every proxy host
    given as a domain.
  - Masked preview masks the secrets of every outbound.
- Files likely to create/change:
  - `vpn/singbox/SingBoxConfig.kt`, `SingBoxConfigGenerator.kt`,
    `vpn/routing/RoutingPlan.kt` (new)
- Acceptance criteria:
  - Empty plan / master switch off → JSON byte-identical to today
    (golden test for proxy and Direct).
  - Tests: rule order, every target kind, deleted proxy → reject, Direct
    main mode with rules, DNS servers/rules per target, no plaintext DNS,
    UDP 443 still dropped first, no forbidden items in DNS rules, secrets of
    all outbounds masked, `exclude_package` present only for Direct apps.
  - The generated JSON passes `Libbox.checkConfig` in an instrumented test
    or on the emulator.
- Test/smoke commands:
  - `./gradlew testDebugUnitTest`
- Dependencies:
  - TASK-238.2
- Estimated risk: medium-high (leak-sensitive)
- Result:
  - `vpn/routing/RoutingPlan.kt`: `RoutingPlan` (app routes with UIDs,
    excluded packages, domain routes, planned proxies with endpoints),
    `RoutingPlan.EMPTY`.
  - `SingBoxConfig.kt`: `SingBoxDomainMatch` (domain items only, shared by
    route and DNS rules), `SingBoxUserRouteRule` (`user_id` or domain match
    → `outbound`, or `action: reject`), `SingBoxDnsRule` (→ `server` or
    `reject`), DNS `rules`, tun `exclude_package`.
  - `SingBoxConfigGenerator.generate(..., routingPlan)` and
    `generateDirect(routingPlan)`: app rules grouped per target, then domain
    lists in order, after sniff / hijack-dns / 853 reject / UDP 443 drop.
    Targets: Direct → `direct` (added to proxy mode only when used), the
    main proxy → `proxy`, another proxy → `proxy-<id>` (created only when
    used), Block / deleted / unusable proxy (e.g. SSH without a confirmed
    key) → reject. DNS servers `doh-<tag>` per extra target (`doh-direct`
    without detour); a target equal to the main route reuses `doh`. Invalid
    or empty domain lists are skipped.
- Finding: `Libbox.checkConfig` builds rules (it compiles `domain_regex`,
  so a lookahead fails) but does **not** resolve outbound or DNS tag
  references; those are checked by a unit test instead.
- Verification:
  - Golden test: with an empty plan the JSON equals the output of the
    pre-change generator byte for byte (proxy, Direct, both with LAN bypass;
    golden files captured from the previous code).
  - Unit tests (10 new): order, target mapping, outbounds and masking,
    deleted/unusable proxy → reject in route and DNS, DNS rules only from
    domain lists without `user_id`/`package_name`/`rule_set`/`ip_cidr`,
    DoH-only servers, Direct main mode, `exclude_package`, skipped lists,
    reference integrity of every `outbound`/`server`/`detour`/
    `domain_resolver`. Full suite: 293 tests pass.
  - Instrumented `RoutingConfigCheckTest` (libbox accepts proxy and Direct
    configs with every rule kind, configs without rules, and rejects a
    lookahead regex) plus `RoutingMigrationTest`: 7/7 on API 24 and API 35.
  - `lintDebug`: no new issues (the limit message was reworded to avoid a
    plural form).
- Files changed:
  - `vpn/routing/RoutingPlan.kt` (new), `vpn/singbox/SingBoxConfig.kt`,
    `SingBoxConfigGenerator.kt`, `res/values*/strings.xml`
  - tests: `SingBoxRoutingConfigTest`, `src/test/resources/golden/*.json`,
    androidTest `RoutingConfigCheckTest`

### ✅ TASK-238.4: Routing In The VPN Runtime (IMP-13)

- Status: done
- Goal: Use the routing rules when the VPN starts.
- Implementation notes:
  - `RoutingPlanBuilder`: reads `RoutingRules` and settings, resolves app
    UIDs via `PackageManager` (skips uninstalled apps with a log line),
    parses domain lists (skips lists with errors), resolves endpoints of
    every used proxy like the main one.
  - Start: the main route is checked as today (retry / fail-closed); other
    used proxies are checked in parallel and only warn (log + Home message
    "Proxy X used by N rules is unavailable"). Monitor watches the main
    route only.
  - `ProxyVpnService.openTun`: `addDisallowedApplication` for
    `TunOptions.excludePackage`.
  - Rules change while VPN runs → re-apply the route like TASK-237.
  - Sensitive values of every used proxy go to the log redactor.
  - Diagnostics: masked preview shows the full routing config; row
    "Routing rules: N active / off".
  - `PRD.md`: split tunneling leaves non-goals, routing section;
    `AGENTS.md`: routing rules, fail-closed targets, Routing screen;
    QA checklist routing section.
- Files likely to create/change:
  - `vpn/routing/RoutingPlanBuilder.kt` (new),
    `service/VpnRuntimeController.kt`, `vpn/ProxyVpnService.kt`,
    `vpn/diagnostics/*`, `ui/viewmodel/VpnViewModel.kt`
  - `PRD.md`, `AGENTS.md`, `docs/qa/manual-vpn-checklist.md`
- Acceptance criteria:
  - Unit tests for the plan builder (UID resolution through a fake package
    lookup, skipped lists, used proxy set) and the controller (secondary
    proxy down → start succeeds with a warning; main down → as today).
  - Manual on the API 35 emulator with rules inserted through a debug path
    or the TASK-239 UI: Direct app off-VPN, app → second proxy, domain list
    → Direct / Block, DNS of a Direct domain via `doh-direct`; on API 28 if
    an image is available: `user_id` rule matches.
- Test/smoke commands:
  - `./gradlew test assembleDebug lintDebug`
- Dependencies:
  - TASK-238.1, TASK-238.3
- Estimated risk: high
- Result (test-first: each step started with failing tests):
  - `vpn/routing/RoutingPlanBuilder.kt` + `AppPackages` /
    `AndroidAppPackages` (PackageManager UID, bound in `ProxyModule`):
    master switch off → empty plan; Direct apps → excluded packages; other
    apps → `user_id`; uninstalled and own app skipped; enabled valid
    non-empty lists in order, invalid ones reported; used proxies except the
    main one planned, deleted/disabled ones reported (their rules block);
    country presets left for TASK-240.
  - `VpnRuntimeController.start(..., routingPlan)`: proxies used by rules are
    checked in parallel; a reachable one is dialed at the resolved address,
    an unreachable one only logs "Routing proxy X (N rules) is unavailable"
    and its rules keep pointing at it (fail-closed). Works in Direct mode.
  - `ProxyVpnService`: builds the plan once per start/reconnect sequence,
    logs a summary and skipped items, adds secrets of every used proxy to the
    log redactor, refuses the start (permanent) if the rules cannot be read;
    `openTun` calls `addDisallowedApplication` for `exclude_package`.
  - Diagnostics: row "Routing rules: Off / On, active rules: N" (also in the
    exported report) and the masked preview built with the current plan
    (`RoutingDiagnosticsInput`, ViewModel `routingRules` flow).
  - `PRD.md` (routing section, non-goals/roadmap), `AGENTS.md` (routing and
    DNS rule constraints, Routing screen note), QA checklist "Routing Rules".
  - Test-only seeder `manual/RoutingSeedForManualTest` (runs only with
    `-e seedRouting`) writes proxies, rules and settings into the app's real
    database and DataStore for manual checks until TASK-239.
- Deviations:
  - The Home message for an unreachable rule proxy and re-applying the route
    when rules change while the VPN runs move to TASK-239 (they need the
    Routing screen / its ViewModel actions); today the warning is in Logs.
- Verification:
  - Unit: 305 tests pass (12 new: plan builder 7, controller 3,
    diagnostics 1, ViewModel 1). `lintDebug`: no new issues.
  - Instrumented suite: 7/7 on API 24 and 35 (unchanged tests).
  - Manual with the seeder, SSH lab as main proxy, a host web server reached
    at the Docker gateway (client address shows the path):
    - API 28, 24, 35, `shell=block`: every shell request fails although the
      main route would pass it → `user_id` matches, incl. procfs on 7–9.
    - API 28, 24, 35, `shell=none`: `other.example` via the lab container,
      `direct.example` directly (host address), `blocked.test` and
      `dead.example` (unreachable proxy) get no response; the start logs
      "Routing rules: 3 active" and the unreachable-proxy warning.
    - API 28, `shell=direct`: VPN UIDs `{0-1999, 2001-99999}`; all shell
      traffic goes directly, ignoring every rule (expected; the Routing
      screen must say so).
  - Not observed directly: which DoH server answers a Direct domain (no
    sing-box log in production builds); covered by generator unit tests.
- Files changed:
  - `vpn/routing/RoutingPlanBuilder.kt`, `AndroidAppPackages.kt` (new),
    `di/ProxyModule.kt`, `service/VpnRuntimeController.kt`,
    `vpn/ProxyVpnService.kt`
  - `vpn/diagnostics/VpnDiagnostics.kt`, `VpnDiagnosticsRepository.kt`,
    `ui/viewmodel/VpnViewModel.kt`, `ui/screens/VpnDiagnosticsScreen.kt`,
    `res/values*/strings.xml`
  - `PRD.md`, `AGENTS.md`, `docs/qa/manual-vpn-checklist.md`
  - tests: `RoutingPlanBuilderTest`, `VpnRuntimeControllerTest`,
    `VpnDiagnosticsTest`, `VpnViewModelTest`, `data/local/FakeRoutingDao`
    (shared), androidTest `manual/RoutingSeedForManualTest`

### ✅ TASK-239: Routing Screen And App Picker (IMP-13)

- Status: done
- Goal: Let the user manage routing rules.
- Implementation notes:
  - New "Routing" screen: master switch, sections Apps / Domains /
    Countries; rule count on Home and in diagnostics. Entry is a new icon in
    the Home top bar next to proxies/logs/diagnostics/settings; the user
    allowed dropping the "Proxy Switcher VPN" title from the top bar if the
    icons no longer fit (2026-12-06).
  - Apps: `QUERY_ALL_PACKAGES`; list with icons, search, "show system apps";
    per-app target picker (Default / Direct / proxy / Block); own app is not
    listed.
  - Domains: list of named lists; editor with name, target, enabled and a
    multi-line field with syntax help and per-line errors.
  - Target picker shows proxies by name/group; "proxy deleted" state is
    visible and highlighted.
  - Proxy delete dialog warns "used in N rules" (single delete and bulk).
  - Strings for all 12 locales.
- Files likely to create/change:
  - `ui/screens/RoutingScreen.kt` (+ app picker, domain list editor),
    `MainActivity.kt` navigation, `ProxyListScreen.kt`, `HomeScreen.kt`,
    diagnostics screen, `ui/viewmodel/`
  - `app/src/main/AndroidManifest.xml`, `res/values*/strings.xml`
- Acceptance criteria:
  - ViewModel tests for target changes and the delete warning.
  - Manual on the emulator: Direct app works off-VPN, app → second proxy shows
    that proxy's exit IP, domain list → Direct opens via the direct exit,
    Block blocks; screenshots of the new screen.
- Test/smoke commands:
  - `./gradlew test assembleDebug lintDebug`
- Carried over from TASK-238.4: Home message for an unreachable rule proxy;
  re-apply the route when rules or the master switch change while the VPN
  runs (like TASK-237); the app list must say that Direct apps bypass the
  VPN and every other rule; replace the test-only seeder in the QA checklist.
- Dependencies:
  - TASK-238.1, TASK-238.2 (screens); TASK-238.4 for the manual checks
- Estimated risk: medium
- Result (test-first for every ViewModel/state change):
  - `ui/viewmodel/RoutingViewModel.kt`: state (master switch, app rows,
    domain lists, proxies, active rule count, rules with a deleted proxy,
    search, "show system apps"); actions persist first and then call
    `onSaved`, which re-applies the route of a running VPN (as TASK-237).
    App rows: rules first, system apps hidden unless shown or ruled,
    uninstalled apps with a rule stay visible ("Not installed").
  - `vpn/routing/InstalledApps.kt` (`AndroidInstalledApps`, own app
    excluded) and `QUERY_ALL_PACKAGES` in the manifest.
  - `ui/screens/RoutingScreen.kt`: master switch, deleted-proxy warning,
    tabs Apps / Domains (countries come with TASK-240); app list with icons,
    search, system toggle and the note that Direct apps bypass the VPN and
    every other rule; target picker (Main route / Direct / proxies with
    group / Block; deleted proxy highlighted); domain lists with enable
    switch, move up/down, edit, delete; editor with live per-line errors.
  - Home: routing icon in the top bar (title removed so five actions fit,
    as allowed), routing summary under "Route", warning card from
    `VpnRuntimeSnapshot.warning` ("Proxies used by routing rules are
    unavailable: …"; set by the service from
    `VpnRuntimeController.unavailableRoutingProxies`).
  - Proxy delete: `VpnViewModel.routingRuleCount` (all stored rules) makes
    deletion need confirmation; the dialog shows the rule count; deleting
    or restoring such a proxy re-applies the route of a running VPN.
  - 37 strings in 12 locales; QA checklist updated.
- Verification:
  - Unit: 313 tests pass (8 new: RoutingViewModel 6, runtime warning 1,
    delete check 1; controller test extended). `lintDebug`: no new issues
    (`produceState` replaced by `LaunchedEffect` to avoid a lint false
    positive).
  - API 35 emulator through the UI, SSH lab as main proxy, host web server
    showing the client address: Shell → Block while running → route
    re-applied, shell requests fail; back to Main route → pass; new list
    "UI list" (`ui.example` → Direct) with a live error for `bad_name`,
    after the fix `ui.example` exits directly and other hosts through the
    lab; deleting the "Dead" proxy shows "used by 1 rule", then the list
    chip reads "Proxy deleted (blocked)", the screen warns, and the running
    VPN re-applies its route; Home shows the summary and the warning.
  - Screenshots of the new screens were taken for review; README
    screenshots are refreshed at the end of IMP-13.
- Not done here: the acceptance check "app → second proxy shows that
  proxy's exit IP" needs a second reachable proxy with its own exit; the
  routing to `proxy-<id>` itself was verified in TASK-236 and by the
  generator tests. Checked on the user's phone (Samsung SM-A165F, Android 15,
  debug build installed with `adb install -r` over 0.5.0; the v4 → v5
  migration kept all proxies), 2026-12-06: main route = an HTTPS proxy
  with a US exit; rule `com.android.shell` → an HTTP proxy with a MY exit;
  an IP echo request from `adb shell` returned the MY proxy's exit address;
  after switching the rule back to the main route (applied live) it
  returned the US proxy's exit. Exit addresses were compared in a script
  and not recorded. The test rule was removed, routing switched off and the
  VPN stopped afterwards.
- Files changed:
  - `ui/viewmodel/RoutingViewModel.kt`, `ui/screens/RoutingScreen.kt`,
    `vpn/routing/InstalledApps.kt` (new); `di/ProxyModule.kt`,
    `MainActivity.kt`, `ui/screens/HomeScreen.kt`, `ProxyListScreen.kt`,
    `ui/viewmodel/VpnViewModel.kt`, `service/VpnRuntimeState.kt`,
    `service/VpnRuntimeController.kt`, `vpn/ProxyVpnService.kt`,
    `AndroidManifest.xml`, `res/values*/strings.xml`,
    `docs/qa/manual-vpn-checklist.md`
  - tests: `RoutingViewModelTest`, `VpnRuntimeStateWarningTest`,
    `VpnRuntimeControllerTest`, `VpnViewModelTest`
    (`FakePreferencesDataStore` shared)

### ✅ TASK-240: Built-in Country Presets (IMP-13)

- Status: done
- Goal: Ship country rule-sets and expose them as presets.
- Implementation notes:
  - Per country: IPv4 `.srs` from DB-IP IP to Country Lite (CC BY 4.0),
    written by a script in `tools/` (TASK-236: own IP-set writer); a domain
    rule-set (`format: source`) with the ccTLD suffix(es), plus v2fly
    `category-ru` / `category-ir` / `geolocation-cn` for RU, IR, CN. Files
    in `assets/rulesets/`; provenance file with source versions and
    checksums. Expected size ≈ 2 MB.
    Country names come from the system locale (`Locale("", code)`), so no
    per-country strings are added.
  - Copied to `filesDir` on first use/app update; config uses local
    `rule_set` entries only for enabled presets.
  - Countries section on the Routing screen: searchable list of all
    countries, enabled ones on top, enable + target per country, a marker
    for the countries with an extended domain list (RU, IR, CN), note that
    IP data is approximate.
  - License notices and audit updated (DB-IP attribution with link, v2fly
    MIT); attribution also shown on the Countries section.
- Files likely to create/change:
  - `app/src/main/assets/rulesets/`, `tools/`, routing generator and screen
  - `docs/THIRD_PARTY_NOTICES.md`, `docs/legal/dependency-license-audit.md`
- Acceptance criteria:
  - Generator tests for presets; asset checksum test; APK size growth
    recorded; an instrumented or emulator check that libbox loads every
    generated file.
  - Manual: RU preset → Direct makes a `.ru` site use the direct exit while
    other sites use the proxy.
- Test/smoke commands:
  - `./gradlew test assembleDebug lintDebug`
- Dependencies:
  - TASK-238.3, TASK-238.4, TASK-239
- Estimated risk: medium
- Result (three commits; ViewModel, builder and generator test-first):
  - Data: `tools/routing-data/build_routing_data.py` (+ README) builds
    `assets/routing/`: `ip/<cc>.srs` for 246 countries (IPv4 only, own
    writer of the sing-box binary format), `domains/{ru,ir,cn}.txt` from
    v2fly (includes and attributes resolved, `@!<cc>` entries dropped),
    `index.json` (code, national TLDs incl. IDN in punycode, optional
    domain file), `provenance.json` (DB-IP 2026-12, v2fly commit
    `3b638b5`, SHA-256 of every file). Size: 1.9 MB of IP sets + 160 KB of
    domains; the x86_64 debug APK grew by about 2.4 MB.
  - `CountryCatalog`/`CountryInfo`, `CountryData` + `AndroidCountryData`
    (copies a rule-set to `filesDir/routing-<data hash>/` on first use,
    drops copies of older data).
  - Plan: `CountryRoute` (TLDs + extended list as domain matchers, IP
    rule-set path, target); builder skips disabled presets and reports
    unknown codes; `DomainRuleParser.parse(maxRules)` lifts the limit for
    built-in lists (CN has 8.7k lines).
  - Generator: after domain lists, country domain rules (with DNS rules),
    then country IP rules referencing local binary `rule_set` entries
    `geoip-<cc>` (route only, never DNS). Golden configs unchanged.
  - UI: Countries tab (search by name or code, presets first, flag, "extended
    site list" marker, "Off" instead of "Main route", note that IP data is
    approximate, clickable "IP Geolocation by DB-IP" attribution).
  - Notices and license audit list DB-IP (CC BY 4.0) and v2fly (MIT).
- Verification:
  - Unit: 320 tests pass (data checksums and parsing of every bundled
    domain file, country routes in generator and builder, Countries tab
    ViewModel). `lintDebug`: no new issues.
  - Instrumented on API 24: libbox loads all 246 `.srs` files, rejects a
    truncated one, and accepts a generated config with RU, CN, IR, DE, US
    presets from the real data; 11/11 tests pass.
  - API 35 through the UI (SSH lab as main proxy): Russia → Block makes a
    Russian IP (77.88.55.88, request with a non-.ru Host) unreachable, Off
    makes it answer again (validates the `.srs` writer end to end);
    Germany → Direct sends `shop.de` directly while `shop.com` goes through
    the lab.
  - Test note: toybox `nc` on API 35 closes the socket at stdin EOF, which
    through the VPN drops the connection before the reply; probes keep stdin
    open with `(printf ...; sleep 4) | nc -w 6 ...`.
- Files changed:
  - `tools/routing-data/`, `app/src/main/assets/routing/`
  - `vpn/routing/CountryCatalog.kt`, `AndroidCountryData.kt` (new),
    `RoutingPlan.kt`, `RoutingPlanBuilder.kt`, `DomainRuleParser.kt`,
    `vpn/singbox/SingBoxConfig.kt`, `SingBoxConfigGenerator.kt`,
    `di/ProxyModule.kt`, `service/VpnRuntimeController.kt`,
    `vpn/ProxyVpnService.kt`, `ui/viewmodel/RoutingViewModel.kt`,
    `ui/screens/RoutingScreen.kt`, `MainActivity.kt`,
    `res/values*/strings.xml`
  - `docs/THIRD_PARTY_NOTICES.md`, `docs/legal/dependency-license-audit.md`
  - tests: `CountryDataAssetsTest`, `SingBoxRoutingConfigTest`,
    `RoutingPlanBuilderTest`, `RoutingViewModelTest`, `VpnViewModelTest`,
    androidTest `CountryRuleSetCheckTest`, `RoutingConfigCheckTest`

### ✅ TASK-241: Export And Import Routing Rules (IMP-13)

- Status: done
- Goal: Include routing rules in the JSON export/import.
- Implementation notes:
  - `ProxyTransfer` format gets a `routing` section (master switch, LAN
    option, app rules, domain lists, presets); older files without it still
    import.
  - Proxy targets are referenced by type/host/port/username, not by id;
    unmatched references import as "proxy deleted" (Block) and are counted
    in the import result.
  - Import replaces or merges rules (ask in the dialog, merge by package /
    list name / country).
- Files likely to create/change:
  - `utils/ProxyTransfer.kt`, `ui/screens/ProxyListScreen.kt`,
    `ui/viewmodel/VpnViewModel.kt`, `res/values*/strings.xml`
- Acceptance criteria:
  - Round-trip tests with and without secrets; old format import; unmatched
    proxy reference → Block.
- Test/smoke commands:
  - `./gradlew test`
- Dependencies:
  - TASK-238.1
- Estimated risk: low-medium
- Result (test-first):
  - `utils/RoutingTransfer.kt`: `RoutingExport`, `ProxyRef`
    (type/host/port/username; host compared case-insensitively),
    `TransferTarget` (Direct / Block / Proxy with a nullable ref for a proxy
    already deleted at export), JSON encode/decode of the `routing` section
    (master switch, LAN option, apps, domain lists, countries; no secrets).
  - `ProxyTransfer.export(..., routing)`: without routing the plain array
    stays byte-identical (compatible with the reference app); with routing
    the file is `{"proxies": [...], "routing": {...}}`. Import reads both;
    a routing-only file with no proxies is accepted.
  - `RoutingRepository.importRules(replace)`: replace clears all rules;
    merge overwrites by package / list name / country code and keeps the
    rest; unmatched or deleted proxy references become Block and are
    counted.
  - `VpnViewModel`: `exportProxiesToText(includeSecrets, includeRouting)`,
    import keeps the routing section pending and reports it,
    `applyRoutingImport(replace | merge | skip)` also sets the master switch
    and the LAN option; a running VPN re-applies its route afterwards.
  - UI: export switch "Include routing rules" (off by default) with a note
    that only this app reads such files; after importing a file with rules a
    dialog asks Merge / Replace / Skip and a toast reports rules that now
    block. 9 strings in 12 locales.
- Verification:
  - Unit: 327 tests pass (7 new: format round trip without secrets, plain
    array unchanged, array import without routing, routing-only file,
    replace and merge with reference resolution, ViewModel export → fresh
    import → apply). `lintDebug`: no new issues.
  - API 35 emulator: export with the switch shows the object form; copying
    it, importing it from "From JSON" opens the Merge / Replace / Skip
    dialog; Replace recreates the lists and the running VPN re-applies its
    route.
- Files changed:
  - `utils/RoutingTransfer.kt` (new), `utils/ProxyTransfer.kt`,
    `data/local/RoutingDao.kt`, `data/repository/RoutingRepository.kt`,
    `ui/viewmodel/VpnViewModel.kt`, `ui/screens/ProxyListScreen.kt`,
    `MainActivity.kt`, `res/values*/strings.xml`
  - tests: `RoutingTransferTest`, `RoutingRepositoryTest`,
    `VpnViewModelTest`, `data/local/FakeRoutingDao`

### ✅ TASK-242: Bound The Diagnostics Config Preview (IMP-13 follow-up)

- Status: done
- Problem: found while taking README screenshots (2026-12-06). With the CN
  preset (8.7k domains) the masked config preview is a single line of
  hundreds of KB. Diagnostics rebuilt it on every stats tick (each second)
  and rendered it in one `Text`; opening Diagnostics grew the app to about
  1 GB and the low-memory killer stopped the app and the VPN on the API 35
  emulator. Real phones with country presets would hit the same.
- Fix (test-first): `VpnDiagnosticsRepository` regenerates the preview only
  when route, LAN option or routing plan change (cached by key) and shows at
  most 16,000 characters with a "truncated: N of M characters" note; the
  exported report uses the same text.
- Verification: unit test (large plan → truncated preview reused across
  stats ticks); 328 tests pass. Emulator with RU/CN/DE presets: Diagnostics
  opens, the process stays at about 200 MB PSS (was ~1 GB and killed).
- Files changed: `vpn/diagnostics/VpnDiagnosticsRepository.kt`,
  `VpnDiagnosticsTest`

## Phase 20: Post-MVP Improvements

### TASK-200: Evaluate Full UDP Proxying

- Status: pending
- Goal: Decide whether full UDP proxying is feasible and safe.
- Context files to inspect:
  - `docs/spikes/SPIKE-001-sing-box-android.md`
  - sing-box UDP support docs.
- Files likely to create/change:
  - `PRD.md`
  - `TASKS.md`
  - future UDP implementation files.
- Implementation notes:
  - Do not enable by default without leak tests.
- Acceptance criteria:
  - Decision documented.
  - Follow-up tasks created if feasible.
- Test/smoke commands:
  - Manual UDP tests.
- Dependencies:
  - TASK-190
- Estimated risk: high

### TASK-201: Evaluate IPv6 Support

- Status: pending
- Goal: Plan IPv6 support after MVP.
- Context files to inspect:
  - `PRD.md` section 14.
  - sing-box IPv6/TUN docs.
- Files likely to create/change:
  - `PRD.md`
  - `TASKS.md`
  - future IPv6 implementation files.
- Implementation notes:
  - Require DNS, TCP, UDP, and leak tests.
- Acceptance criteria:
  - IPv6 plan is documented with tests and risks.
- Test/smoke commands:
  - Manual IPv6 leak checks.
- Dependencies:
  - TASK-190
- Estimated risk: high

### TASK-202: Evaluate Split Tunneling And Per-App Routing

- Status: superseded by TASK-236…TASK-241 (IMP-13, planned 2026-12-06)
- Goal: Plan post-MVP per-app include/exclude routing.
- Context files to inspect:
  - Android `VpnService.Builder` app allow/disallow docs.
- Files likely to create/change:
  - `PRD.md`
  - `TASKS.md`
- Implementation notes:
  - Keep UX explicit and avoid accidental bypass.
- Acceptance criteria:
  - Split tunneling scope and risks documented.
- Test/smoke commands:
  - Manual per-app route tests.
- Dependencies:
  - TASK-190
- Estimated risk: medium

### ✅ TASK-203: Add Compatible Proxy Import And Export

- Status: done
- Goal: Add proxy list import/export that can read JSON exported by the reference
  `proxy_switcher` app.
- Context files to inspect:
  - `PRD.md` Proxy CRUD section.
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/utils/ProxyTransfer.kt`
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/app/src/main/java/com/hightemp/proxy_switcher/ui/screens/ProxyListScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyListScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
- Files likely to create/change:
  - `PRD.md`
  - `TASKS.md`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/utils/ProxyTransfer.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModel.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/ui/screens/ProxyListScreen.kt`
  - `app/src/main/java/com/hightemp/proxy_switcher_vpn/MainActivity.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/utils/ProxyTransferTest.kt`
  - `app/src/test/java/com/hightemp/proxy_switcher_vpn/ui/viewmodel/VpnViewModelTest.kt`
- Implementation notes:
  - Preserve the reference JSON array format: `host`, `port`, `type`,
    optional `username`, optional `password`, optional `label`, and `isEnabled`.
  - Import creates new local proxy rows with fresh ids.
  - Export may include proxy passwords because it is a user-requested backup
    format; logs, diagnostics, and previews must still mask secrets.
  - Completed on 2026-06-05: added `ProxyTransfer` using the reference app's
    JSON array fields and defaults, plus unit tests proving imports from
    reference-style exports and round-trip exports stay compatible.
  - `VpnViewModel` now exports the current proxy list and imports parsed proxies
    as fresh rows without logging proxy credentials.
  - `ProxyListScreen` now exposes top-bar import/export actions, JSON paste/copy
    dialogs, and Android document picker load/save flows matching the reference
    app pattern while keeping the screen stateless for ViewModel ownership.
  - Smoke commands `./gradlew test` and `./gradlew assembleDebug` passed.
- Acceptance criteria:
  - Proxy list exposes import and export actions.
  - JSON exported by the reference `proxy_switcher` app imports successfully.
  - Exported JSON remains compatible with the reference format.
  - Invalid or empty imports return a useful error.
- Test/smoke commands:
  - `./gradlew test`
  - `./gradlew assembleDebug`
- Dependencies:
  - TASK-130
  - TASK-131
- Estimated risk: medium

### ✅ TASK-204: Add Reference-Style Makefile

- Status: done
- Goal: Add a root Makefile similar to the reference `proxy_switcher` project,
  adapted for the VPN app's Gradle, release, verification, and ADB workflows.
- Context files to inspect:
  - `/home/hightemp/Projects/proxy_switcher/proxy_switcher/Makefile`
  - `app/build.gradle.kts`
  - `.github/workflows/android-ci.yml`
  - `.github/workflows/release.yml`
  - `keystore.properties.example`
- Files likely to create/change:
  - `Makefile`
  - `VERSION`
  - `.gitignore`
  - `TASKS.md`
- Implementation notes:
  - Keep release/tag/version bump behavior similar to the reference project.
  - Use `com.hightemp.proxy_switcher_vpn` and `proxy_switcher_vpn` artifact names.
  - Include `verifyLibboxArtifact`, unit test, debug build, release build, install,
    keystore, and VPN-safe ADB helpers.
  - Do not copy old system proxy grant/clear/check helpers.
  - Completed on 2026-06-05: added root `Makefile` with reference-style
    `release`, `tag`, `update-version`, debug/release build, install, keystore,
    and git tag flow, adapted to `com.hightemp.proxy_switcher_vpn` and the
    `proxy_switcher_vpn` artifact naming.
  - Added `verify`, `test`, `check`, and `ci` targets around the existing
    `verifyLibboxArtifact`, unit test, and debug build commands.
  - Added VPN-safe ADB helpers for force-stop, VPN/connectivity status, and
    app/libbox/sing-box logcat filtering. Old system proxy grant/clear/check
    helpers were intentionally not copied.
  - Added `VERSION` with `1.0.0`, matching the reference Makefile's
    `MAJOR.MINOR.PATCH` versionCode calculation, and ignored generated local
    keystore files in `.gitignore`.
  - Smoke commands `make help` and `make verify` passed.
- Acceptance criteria:
  - `make help` works.
  - Makefile targets reference this app id/package and VPN-safe commands.
  - Signing secrets generated by helper targets are ignored by git.
- Test/smoke commands:
  - `make help`
  - `make verify`
- Dependencies:
  - TASK-181
  - TASK-186
- Estimated risk: low
