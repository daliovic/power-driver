# Session 1: Phase 1 MVP — Live Gauges

**Date**: 2026-02-26
**Commits**: `5d7b144` → `0e5e697`

## What We Built

Implemented the full Phase 1 MVP of PowerDriver — a native Android app that connects to an ELM327 Bluetooth OBD-II adapter and displays live RPM, speed, and coolant temperature in a dark automotive dashboard.

### Architecture

MVVM + Clean Architecture with Hilt DI:

```
UI (Compose) → ViewModel → UseCase → Repository → DataSource
```

- **Presentation**: Jetpack Compose screens, custom Canvas gauges, Navigation Compose
- **Domain**: Pure Kotlin models, repository interfaces, use cases
- **Data**: Bluetooth RFCOMM transport, OBD-II polling via `kotlin-obd-api`, DataStore preferences

### Files Created (30 new files)

**Scaffolding**:
- `PowerDriverApp.kt` — Hilt application entry point
- `di/AppModule.kt` — DataStore, dispatchers, repository bindings
- `di/BluetoothModule.kt` — BluetoothAdapter/Manager providers

**Domain layer**:
- `domain/model/SensorReading.kt` — PID value with timestamp and validity
- `domain/model/ConnectionState.kt` — Sealed class (Disconnected/Connecting/Connected/Initializing/Error)
- `domain/model/AdapterInfo.kt` — Bluetooth device name + MAC
- `domain/repository/ObdRepository.kt` — Sensor flows, connect/disconnect interface
- `domain/repository/SettingsRepository.kt` — Preferences interface
- `domain/usecase/ConnectToAdapterUseCase.kt` — Connect + persist last adapter
- `domain/usecase/ObserveSensorDataUseCase.kt` — Typed RPM/speed/coolant flows

**Data layer**:
- `data/bluetooth/RfcommConnector.kt` — RFCOMM socket creation, paired device listing
- `data/bluetooth/BluetoothConnectionManager.kt` — Socket lifecycle, auto-reconnect with backoff
- `data/obd/ElmInitializer.kt` — AT command sequence (ATE0, ATL0, ATS0, ATH0, ATSP0)
- `data/obd/ObdDataSource.kt` — Wraps `ObdDeviceConnection` with ready-gate
- `data/obd/ObdPidPoller.kt` — Coroutine-based polling: RPM/speed at 4Hz, coolant at 1Hz
- `data/preferences/UserPreferencesDataStore.kt` — DataStore for adapter MAC and poll interval
- `data/repository/ObdRepositoryImpl.kt` — Wires Bluetooth + OBD layers
- `data/repository/SettingsRepositoryImpl.kt` — DataStore-backed settings

**Presentation layer**:
- `presentation/navigation/PowerDriverNavGraph.kt` — Dashboard + Settings routes
- `presentation/dashboard/DashboardScreen.kt` — Main gauge screen with BT permission request
- `presentation/dashboard/DashboardViewModel.kt` — Collects sensor flows into UI state
- `presentation/settings/SettingsScreen.kt` — Adapter selection, poll rate slider, connection status
- `presentation/settings/SettingsViewModel.kt` — Settings logic with immediate connect on select
- `presentation/components/ArcGauge.kt` — Custom Canvas RPM arc (green/yellow/red zones, animated needle)
- `presentation/components/NumericDisplay.kt` — Large monospaced speed readout
- `presentation/components/TemperatureBar.kt` — Horizontal bar with pulsing red warning >100°C
- `presentation/components/ConnectionStatusIndicator.kt` — Animated dot + text chip
- `presentation/components/GaugeGrid.kt` — Fixed layout: RPM top, speed+coolant bottom

**Theme**:
- `ui/theme/Dimensions.kt` — Gauge stroke, padding, spacing constants

### Files Modified (8)

- `gradle/libs.versions.toml` — Added Hilt, KSP, Navigation, DataStore, Coroutines, JUnit5, Turbine, MockK
- `build.gradle.kts` (root) — Hilt + KSP plugins
- `settings.gradle.kts` — JitPack repo for kotlin-obd-api
- `app/build.gradle.kts` — All new dependencies
- `AndroidManifest.xml` — Bluetooth permissions, keepScreenOn, Application class
- `MainActivity.kt` — @AndroidEntryPoint, hosts NavGraph
- `ui/theme/Color.kt` — Dark automotive palette (near-black, accent blue, gauge zones)
- `ui/theme/Theme.kt` — Always-dark, no light mode
- `ui/theme/Type.kt` — Monospaced gauge typography (48sp readouts)

### Key Dependency

- [`kotlin-obd-api`](https://github.com/eltonvs/kotlin-obd-api) v1.3.0 via JitPack — handles OBD-II PID parsing, AT commands, connection mutex

## Bugs Found & Fixed During Testing

### 1. UI cropping behind system bars (`c43729e`)
**Problem**: `enableEdgeToEdge()` draws behind status/nav bars but we had no insets padding.
**Fix**: Added `windowInsetsPadding(WindowInsets.statusBars)` and `navigationBars` to Dashboard and Settings.

### 2. ELM327 ATZ reset breaks Bluetooth pipe (`0e5e697`)
**Problem**: ATZ resets the ELM327 microcontroller, which disrupts the serial stream. The library tries to read the response and gets `IOException: Broken pipe`. All subsequent commands fail.
**Fix**: Skipped ATZ entirely — the adapter is in a clean state after Bluetooth connection. Kept ATE0, ATL0, ATS0, ATH0, ATSP0.

### 3. Poller/init race condition (`0e5e697`)
**Problem**: PID pollers started immediately in `DashboardViewModel.init()`. Once `ObdDataSource.attach()` was called, pollers began sending PID commands while the AT init sequence was still running on the same socket. This caused `NonNumericResponseException` and eventually broke the pipe.
**Fix**: Replaced `isAttached` with `isReady` flag (`@Volatile`) that's only set to `true` after `initialize()` completes. Pollers emit NaN (showing "---") until ready.

### 4. Adapter selection didn't trigger connection (`0e5e697`)
**Problem**: Selecting an adapter in Settings only saved the MAC to DataStore. `DashboardViewModel.autoConnect()` only ran once in `init()`, so if no adapter was saved at launch, nothing connected.
**Fix**: `SettingsViewModel.onAdapterSelected()` now calls `connectToAdapter()` immediately. Settings screen also shows live connection status and error messages.

## Dashboard Layout

```
┌──────────────────────────────────────────┐
│  [●] Connected                    [⚙]    │
│                                          │
│  ┌────────────────────────────────────┐  │
│  │           ARC GAUGE (RPM)          │  │
│  │      ╭━━━━━━━━━━━━━━━━━━━╮        │  │
│  │     green    yellow    red         │  │
│  │             3,450                  │  │
│  │              RPM                   │  │
│  └────────────────────────────────────┘  │
│                                          │
│  ┌────────────────┐ ┌────────────────┐   │
│  │      78        │ │  ████████░░    │   │
│  │     km/h       │ │    92 °C       │   │
│  │     SPEED      │ │   COOLANT      │   │
│  └────────────────┘ └────────────────┘   │
└──────────────────────────────────────────┘
```

## What's Next (Phase 2)

Per the PRD, Phase 2 adds:
- Drag-and-drop customizable widget layout with persistence (Room)
- Gear detection and smart shift indicator (Eco/Normal/Sport modes)
- Visual flash + audible chime for shift alerts
- Real-time scrolling line graphs (multi-sensor overlay)
- Additional sensor widgets (throttle, intake pressure, engine load, O2, fuel trim)
- Multiple saved layouts
