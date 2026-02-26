# Product Requirements Document: PowerDriver — OBD-II Dashboard

**Version**: 1.0
**Date**: 2026-02-26
**Author**: Sarah (Product Owner)
**Quality Score**: 91/100

---

## Executive Summary

PowerDriver is a native Android application that connects to an ELM327 Bluetooth OBD-II adapter to provide real-time vehicle telemetry, smart gear shift recommendations, and comprehensive driving analytics — all through a clean, minimal dark UI optimized for phone-mounted in-car use.

The app targets car enthusiasts and efficiency-conscious drivers who want deeper insight into their vehicle's behavior than existing apps like Torque Pro or Car Scanner provide, with a focus on actionable guidance (when to shift gears) and a modern UX (customizable drag-and-drop widget layout). Initially tuned for a 2011 Citroën C1 (1.0L 1KR-FE 3-cylinder petrol, 5-speed manual), the architecture supports adding vehicle profiles for other cars over time.

This is a personal-use project with potential for Play Store publication in later phases.

---

## Problem Statement

**Current Situation**: Existing OBD-II apps (Torque Pro, Car Scanner, OBD Fusion) provide raw sensor data but fall short in three areas:

1. **No intelligent shift guidance** — they show RPM but don't factor in engine load, speed, and driving mode to recommend optimal shift points for fuel economy or performance.
2. **Dated or cluttered UX** — most OBD apps use skeuomorphic gauges or dense data grids with poor readability while driving.
3. **No unified dashboard** — users must switch between gauge views, trip screens, and fuel stats rather than having a personalized, glanceable layout.

**Proposed Solution**: A Kotlin/Jetpack Compose Android app with a customizable widget-based dashboard, mode-aware gear shift indicator with audible and visual alerts, and real-time graphing — all in a Tesla/Polestar-inspired minimal dark interface.

**Business Impact**: Better fuel efficiency through shift guidance (estimated 5–15% improvement on the C1), safer driving via glanceable UI design, and deeper vehicle understanding through accessible sensor data and trip analytics.

---

## Success Metrics

**Primary KPIs:**

- **Connection reliability**: Bluetooth ELM327 connects successfully ≥95% of attempts within 5 seconds
- **Data refresh rate**: Live gauge updates at ≥4 Hz (250ms) for RPM/speed, ≥1 Hz for temperature/fuel sensors
- **Shift indicator accuracy**: Recommendations align with manufacturer-optimal shift points (validated against C1 service manual data) within ±200 RPM
- **Usability**: Dashboard is glanceable — key info readable in <1 second at arm's length (phone mounted on windshield/dash)

**Validation**: Manual testing during daily driving over 2-week period per phase. Fuel efficiency measured via trip computer comparison.

---

## User Personas

### Primary: Daly — Tech-Savvy Car Enthusiast

- **Role**: Developer and daily driver of a 2011 Citroën C1 (manual transmission)
- **Goals**: Optimize fuel efficiency, understand engine behavior in real-time, know exactly when to shift for different driving modes
- **Pain Points**: Existing apps are ugly or overwhelming; no app gives smart, mode-aware shift guidance; data is raw without actionable insight
- **Technical Level**: Advanced (full-stack developer, comfortable with ELM327 protocols)

### Secondary: Manual Transmission Driver (Future)

- **Role**: Any driver with a manual car and Bluetooth ELM327 adapter
- **Goals**: Improve driving efficiency, learn optimal shift habits
- **Pain Points**: Doesn't know optimal RPM for shifting, wants a simple and modern interface
- **Technical Level**: Intermediate (can pair a Bluetooth device, prefers things to "just work")

---

## User Stories & Acceptance Criteria

### Story 1: Bluetooth ELM327 Connection

**As a** driver
**I want to** connect my phone to my ELM327 adapter via Bluetooth
**So that** I can start receiving live OBD-II data from my car

**Acceptance Criteria:**

- [ ] App scans for and lists paired Bluetooth ELM327 devices
- [ ] One-tap connection with auto-reconnect on signal drop
- [ ] Connection status indicator always visible (connected/connecting/disconnected)
- [ ] ELM327 initialization sequence (ATZ, ATE0, ATL0, ATSP0) executes automatically
- [ ] Graceful handling of: adapter not found, adapter powered off, car ignition off
- [ ] Remembers last-used adapter and auto-connects on app launch

### Story 2: Live Gauge Dashboard

**As a** driver
**I want to** see real-time RPM, speed, and coolant temperature on my screen
**So that** I can monitor my car's vital signs while driving

**Acceptance Criteria:**

- [ ] RPM displayed as animated arc/bar gauge with color zones (green/yellow/red)
- [ ] Vehicle speed displayed as large, readable numeric value
- [ ] Coolant temperature with warning threshold (>100°C triggers alert)
- [ ] All values update at ≥4 Hz with smooth animations (no jitter)
- [ ] Gauges readable at arm's length in daylight and darkness
- [ ] Data gracefully falls back to "—" when a PID is unsupported or unavailable

### Story 3: Customizable Widget Layout

**As a** user
**I want to** arrange dashboard widgets via drag-and-drop
**So that** I can prioritize the data I care about most

**Acceptance Criteria:**

- [ ] Enter edit mode via long-press or button
- [ ] Drag-and-drop widgets to reposition on a grid
- [ ] Resize widgets (small: single metric, medium: gauge, large: graph)
- [ ] Add/remove widgets from available sensor list
- [ ] Layout persists across app restarts
- [ ] Support for multiple saved layouts (e.g., "Daily Drive" vs "Highway")
- [ ] At least these widget types: numeric value, arc gauge, bar gauge, line graph, shift indicator

### Story 4: Smart Gear Shift Indicator

**As a** manual transmission driver
**I want to** receive mode-aware shift-up/shift-down recommendations
**So that** I can shift at optimal points for fuel economy or performance

**Acceptance Criteria:**

- [ ] Shift recommendation based on RPM + engine load + vehicle speed (not RPM alone)
- [ ] Three driving modes with distinct shift maps: Eco, Normal, Sport
- [ ] Current gear detected/estimated from RPM-to-speed ratio and known gear ratios
- [ ] Visual alert: gauge border flashes (green for upshift, amber for downshift)
- [ ] Audible alert: distinct short chime for up/down shift (configurable volume)
- [ ] Shift point thresholds configurable per mode in settings
- [ ] Displays recommended target gear (e.g., "↑ 3→4" or "↓ 4→3")

### Story 5: Real-Time Graphs

**As an** enthusiast
**I want to** see scrolling line graphs of sensor data over time
**So that** I can understand trends and correlations during a drive

**Acceptance Criteria:**

- [ ] Scrolling time-series graph widget (configurable time window: 30s, 1m, 5m)
- [ ] Support overlaying 2–3 sensors on one graph (e.g., RPM + throttle position)
- [ ] Smooth rendering at ≥30 FPS even with 5 minutes of data
- [ ] Pinch-to-zoom on time axis when not actively driving
- [ ] Color-coded lines with legend

---

## Functional Requirements

### Core Features

**Feature 1: Bluetooth OBD-II Communication Layer**

- Description: Manages ELM327 Bluetooth SPP connection, sends AT commands and OBD-II PIDs, parses responses into typed sensor values
- Protocol: ELM327 AT commands → OBD-II Mode 01 PIDs over Bluetooth RFCOMM/SPP
- Key PIDs to support (from CSV analysis):

| PID | Sensor | Unit | Refresh Rate |
|-----|--------|------|-------------|
| 0x0C | Engine RPM | rpm | 4 Hz |
| 0x0D | Vehicle Speed | km/h | 4 Hz |
| 0x05 | Coolant Temperature | °C | 1 Hz |
| 0x04 | Calculated Engine Load | % | 2 Hz |
| 0x11 | Throttle Position | % | 4 Hz |
| 0x0B | Intake Manifold Pressure | kPa | 2 Hz |
| 0x0F | Intake Air Temperature | °C | 1 Hz |
| 0x14 | O2 Sensor Bank 1 Voltage | V | 1 Hz |
| 0x06 | Short Term Fuel Trim Bank 1 | % | 1 Hz |
| 0x42 | Control Module Voltage | V | 0.5 Hz |

- Also integrate GPS data (Android Location API) for: speed validation, altitude, trip tracking
- Error handling: PID not supported → skip gracefully; adapter timeout → auto-retry 3× then show disconnected state; corrupt frame → discard and log

**Feature 2: Gear Detection & Shift Logic Engine**

- Description: Estimates current gear from RPM/speed ratio using known gear ratios, then calculates optimal shift points based on driving mode
- Citroën C1 1.0L (1KR-FE) gear ratios (final drive 4.312):

| Gear | Ratio | RPM at 50 km/h |
|------|-------|-----------------|
| 1st | 3.545 | ~5100 |
| 2nd | 1.913 | ~2750 |
| 3rd | 1.258 | ~1810 |
| 4th | 0.918 | ~1320 |
| 5th | 0.731 | ~1050 |

- Shift maps per mode:

| Mode | Upshift RPM Range | Downshift RPM Range | Priority |
|------|-------------------|---------------------|----------|
| Eco | 1800–2200 | 1100–1300 | Fuel economy |
| Normal | 2500–3000 | 1300–1600 | Balanced |
| Sport | 3500–4500 | 1800–2200 | Responsiveness |

- Engine load modifier: Under high load (>70%), delay upshift by +300–500 RPM to avoid lugging
- Edge cases: Neutral detected (RPM present but speed ~0 or ratio doesn't match any gear) → suppress shift indicator; Clutch in (RPM dropping rapidly while speed stable) → suppress; Coasting (throttle 0%, RPM falling) → suppress downshift recommendations

**Feature 3: Widget Dashboard System**

- Description: Grid-based layout engine with drag-and-drop widget positioning
- Grid: 4 columns × N rows (auto-scroll), widgets span 1×1, 2×1, 2×2, 4×1, 4×2
- Widget types: NumericValue, ArcGauge, BarGauge, LineGraph, ShiftIndicator, ModeSelector, TripSummary
- Persistence: Room database stores layout configurations
- Edit mode: Entered via long-press or FAB, shows grid overlay, drag handles, resize handles, add/remove buttons

**Feature 4: Fuel Efficiency Tracking (Phase 2)**

- Description: Calculate and display instant and average fuel consumption using MAF or MAP-based calculation
- Uses: Engine load, RPM, intake air temp, intake pressure → estimated fuel flow rate
- Displays: L/100km (instant), L/100km (trip average), estimated cost (configurable fuel price in TND)

**Feature 5: Trip Logging & History (Phase 3)**

- Description: Record complete trip data (all sensor values + GPS trace) to local database
- Playback: Replay any past trip with synchronized gauges and map
- Stats: Distance, duration, average speed, fuel used, shift efficiency score

### Out of Scope (v1)

- iOS support
- WiFi ELM327 support
- Cloud sync / multi-device
- DTC (Diagnostic Trouble Code) reading/clearing
- OBD-II freeze frame data
- Social/sharing features
- Galaxy Watch companion (future consideration)

---

## Technical Constraints

### Performance

- Bluetooth read/parse cycle: <50ms per PID response
- UI frame rate: Stable 60 FPS during live data updates
- App cold start to dashboard: <2 seconds
- Memory: <150MB RAM usage during active session
- Battery: <10% per hour of active use (with screen on)

### Security

- No network calls in MVP (fully offline)
- Bluetooth pairing uses standard Android security
- Local data stored in encrypted Room database (for trip history in Phase 3)
- No PII collected; GPS data stored locally only

### Integration

- **ELM327 Adapter**: Bluetooth SPP (RFCOMM) — standard across all ELM327 clones
- **Android Location API**: GPS speed, altitude, coordinates for trip tracking
- **Android Audio**: MediaPlayer or SoundPool for shift chime playback

### Technology Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose (Material 3, dynamic theming)
- **Architecture**: MVVM + Clean Architecture (UI → ViewModel → UseCase → Repository → DataSource)
- **Bluetooth**: Android Bluetooth Classic API (BluetoothSocket, RFCOMM)
- **Charts/Graphs**: Vico (Compose-native charting library) or MPAndroidChart with Compose wrapper
- **Local Storage**: Room (layouts, trip history), DataStore (preferences/settings)
- **Dependency Injection**: Hilt
- **Async**: Kotlin Coroutines + Flow (sensor data streams)
- **Build**: Gradle KTS, min SDK 26 (Android 8.0+), target SDK 35
- **Testing**: JUnit 5 + Turbine (Flow testing) for shift logic, Compose UI tests for widgets
- **Device**: Xiaomi 13T Pro (primary test device), landscape + portrait support

### Vehicle Profile System

- JSON-based vehicle profiles containing: gear ratios, final drive ratio, tire circumference, redline RPM, shift maps per mode
- Default profile: Citroën C1 1.0L 1KR-FE 2011
- Users can add custom profiles in later phases

---

## MVP Scope & Phasing

### Phase 1: MVP — Live Gauges (4–6 weeks)

- Bluetooth ELM327 connection (scan, pair, connect, auto-reconnect)
- Live RPM gauge (arc), speed (numeric), coolant temperature (bar with warning)
- Basic widget grid (fixed layout, 3 core widgets)
- Clean minimal dark theme
- Connection status indicator
- Settings: adapter selection, PID polling rate

**MVP Definition**: A driver can mount their phone, open the app, auto-connect to their ELM327, and see live RPM, speed, and coolant temp in a dark, readable interface.

### Phase 2: Smart Dashboard (4–6 weeks)

- Drag-and-drop customizable widget layout with persistence
- Gear detection and smart shift indicator (Eco/Normal/Sport modes)
- Visual flash + audible chime for shift alerts
- Real-time scrolling line graphs (multi-sensor overlay)
- Additional sensor widgets (throttle, intake pressure, engine load, O2, fuel trim)
- Multiple saved layouts

### Phase 3: Efficiency & History (4–6 weeks)

- Calculated fuel consumption (instant + average)
- Trip recording with GPS trace
- Trip history list with stats
- Trip replay with synchronized gauges
- Fuel cost tracking (TND)
- Shift efficiency score per trip

### Future Considerations

- Play Store publication with onboarding flow
- Custom vehicle profiles (user-created)
- DTC reading and clearing
- Galaxy Watch companion (Wear OS) — ties into existing prayer tracking watch interest
- WiFi ELM327 support
- Data export (CSV, like Car Scanner format)
- Community shift maps / vehicle profile sharing

---

## Risk Assessment

| Risk | Probability | Impact | Mitigation Strategy |
|------|------------|--------|---------------------|
| ELM327 clone compatibility — cheap clones may have firmware quirks | High | High | Test with multiple adapters; implement adaptive AT command sequences; add retry/fallback logic |
| Bluetooth SPP latency spikes on some Android devices | Medium | Medium | Buffer PID requests; use separate coroutine per PID group; test on Xiaomi 13T Pro specifically |
| Gear detection inaccuracy at low speeds or during clutch engagement | Medium | Medium | Add hysteresis zone between gears; suppress indicator during rapid RPM change; validate against actual driving |
| Kotlin/Compose learning curve | Medium | Low | Compose's declarative model maps well from React; leverage existing Android/Kotlin resources; start with simple widgets |
| Battery drain from continuous Bluetooth + GPS + screen-on | Medium | Medium | Optimize PID polling rates; batch GPS updates; test and tune power consumption; document expected battery use |
| Vico charting performance with high-frequency data | Low | Medium | Downsample display data (keep 1-in-N points for graphs >60s); benchmark early in Phase 2 |

---

## Dependencies & Blockers

**Dependencies:**

- Bluetooth ELM327 adapter (hardware — already owned)
- Citroën C1 gear ratio data (available from service manual / community forums)
- Android Studio + Kotlin development environment
- Xiaomi 13T Pro for on-device testing

**Known Blockers:**

- None for Phase 1. Phase 2 shift logic requires validated gear ratios — plan a calibration drive session early.

---

## Appendix

### Glossary

- **ELM327**: A microcontroller that translates between OBD-II vehicle protocols and serial (Bluetooth/USB/WiFi)
- **OBD-II**: On-Board Diagnostics standard; mandatory on all cars sold in EU since 2001
- **PID**: Parameter ID — a code requesting a specific sensor value (e.g., 0x0C = RPM)
- **SPP/RFCOMM**: Serial Port Profile — Bluetooth protocol used by ELM327 adapters
- **1KR-FE**: Toyota/PSA 1.0L 3-cylinder engine used in the Citroën C1, Peugeot 107, and Toyota Aygo
- **MAF**: Mass Air Flow sensor (not present on C1; use MAP-based fuel calculation instead)
- **MAP**: Manifold Absolute Pressure sensor

### Data Source Reference

- CSV sample from Car Scanner app: 17,945 rows, 40 unique PIDs, semicolon-delimited
- Sensors confirmed available on the C1: RPM, speed, coolant temp, engine load, throttle position, intake pressure, intake air temp, O2 sensor, fuel trim, module voltage
- GPS data captured alongside OBD: latitude, longitude, altitude, GPS speed

### References

- [ELM327 AT Command Reference](https://www.elmelectronics.com/wp-content/uploads/2016/07/ELM327DS.pdf)
- [OBD-II PID Wikipedia](https://en.wikipedia.org/wiki/OBD-II_PIDs)
- [Vico Charting Library](https://patrykandpatrick.com/vico/)
- [Jetpack Compose Documentation](https://developer.android.com/jetpack/compose)
- [Citroën C1 Technical Specifications](https://www.auto-data.net/en/citroen-c1-i-1.0i-68hp-2180)

---

*This PRD was created through interactive requirements gathering with quality scoring to ensure comprehensive coverage of business, functional, UX, and technical dimensions.*
