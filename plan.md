# Demo Mode Plan

## Goal
Add a demo mode toggle that shows animated dummy sensor data (speed, RPM, coolant) without a Bluetooth connection — useful for UI testing and showcasing the app.

## Approach
Keep it simple: add the demo logic directly in `DashboardViewModel` with a coroutine that emits simulated values. Add a toggle in Settings and persist the preference.

## Changes

### 1. Add `demoMode` preference to SettingsRepository
- **`SettingsRepository.kt`** — add `val demoMode: Flow<Boolean>` and `suspend fun saveDemoMode(enabled: Boolean)`
- **`SettingsRepositoryImpl.kt`** — implement using DataStore
- **`UserPreferencesDataStore.kt`** — add `DEMO_MODE` boolean key, flow, and save method

### 2. Add demo data emitter in DashboardViewModel
- **`DashboardViewModel.kt`**:
  - Inject and observe `settingsRepository.demoMode`
  - When demo mode is on: launch a coroutine that updates `_uiState` every ~50ms with smoothly cycling values:
    - Speed: sine wave oscillating ~40–180 km/h
    - RPM: derived from speed (speed × ~30, with some noise)
    - Coolant: slowly drifts 85–95°C
    - ConnectionState set to `Connected("DEMO")`
  - When demo mode is off: cancel the demo coroutine, reset values to null, resume real data collection
  - Add `demoMode: Boolean` to `DashboardUiState`

### 3. Add demo mode toggle to SettingsScreen
- **`SettingsViewModel.kt`** — add `demoMode` to `SettingsUiState`, observe it, add `onDemoModeToggled()`
- **`SettingsScreen.kt`** — add a "DEMO MODE" section with a Switch, above the Bluetooth Adapter section

### 4. Show "DEMO" indicator on dashboard
- **`ConnectionStatusIndicator.kt`** — when address is "DEMO", show the text as "DEMO MODE" in AccentBlue

## Files Modified (7)
- `domain/repository/SettingsRepository.kt`
- `data/repository/SettingsRepositoryImpl.kt`
- `data/preferences/UserPreferencesDataStore.kt`
- `presentation/dashboard/DashboardViewModel.kt`
- `presentation/dashboard/DashboardScreen.kt` (minor — pass demoMode flag)
- `presentation/settings/SettingsViewModel.kt`
- `presentation/settings/SettingsScreen.kt`

## NOT modified
- No new files created
- No domain model changes
- No DI module changes needed (SettingsRepository already injected everywhere)
