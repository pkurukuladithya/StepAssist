# 👣 StepAssist — Intelligent Offline Walking Analytics Companion

![Android CI Build](https://img.shields.io/badge/Build-Passing-brightgreen?style=flat-square&logo=github-actions)
![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20%28API%2026%2B%29-brightgreen?style=flat-square&logo=android)
![Target SDK](https://img.shields.io/badge/Target%20SDK-34%20%28Android%2014%2B%29-blue?style=flat-square&logo=android)
![Language](https://img.shields.io/badge/Language-Kotlin%201.9-purple?style=flat-square&logo=kotlin)
![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20Repository-orange?style=flat-square)
![Privacy](https://img.shields.io/badge/Privacy-100%25%20Offline%20%2F%20No%20Cloud-success?style=flat-square)

**StepAssist** is a professional, production-ready Android application that turns your smartphone into an intelligent, high-frequency walking analytics station. Designed with an **offline-first architecture**, StepAssist records, analyzes, visualizes, and exports detailed motion and location metrics during walking sessions using built-in device sensors — **no login, no cloud, no internet connection required.**

---

## 🌟 Key Features

- **📱 100% Offline & Private**: All data, database storage, route previews, graphs, and PDF reports are generated entirely on-device. Zero data leaves your smartphone.
- **⚡ High-Frequency Sensor Recording**:
  - 3-Axis Accelerometer ($X, Y, Z$)
  - Linear Acceleration ($X, Y, Z$)
  - Gravity ($X, Y, Z$)
  - Gyroscope ($X, Y, Z$)
  - Hardware Step Counter & Step Detector (with software gait peak-detection fallback)
  - Offline GPS Location (Latitude, Longitude, Altitude, Speed, Bearing, Accuracy)
  - Battery Percentage & Session Duration
- **🤖 Dynamic Sensor Detection**: Dynamically inspects device hardware at runtime. If a sensor is unavailable, safe software fallbacks engage automatically without crashing.
- **🎨 Fuchsia Material Design 3**: Modern, minimal, and vibrant Fuchsia (`#D81B60`) color system with rounded cards, smooth micro-animations, and full Dark Mode support.
- **📈 Custom Real-Time Canvas Charts**: High-performance scrolling line graphs for Speed, Cadence, and Multi-Axis Acceleration without third-party binary bloat.
- **🗺️ Offline Vector Route Map & Replay**: Custom Canvas route map renderer displaying route polylines, start pin ($S$), end pin ($E$), kilometer milestone badges ($1k, 2k...$), and an interactive replay scrubber with play controls.
- **🔬 Deep Motion & Biomechanical Analysis**:
  - Root Mean Square (RMS) Acceleration ($m/s^2$)
  - Average & Peak Acceleration ($g$)
  - Gait Variance & Standard Deviation Index
  - Average & Peak Step Cadence ($\text{steps/min}$)
  - Movement Stability Index (%) & Motion Smoothness Rating
  - MET-based Calories Burned Estimation ($kcal$)
  - GPS Elevation Gain, Highest/Lowest Altitude Profile
- **📄 Multi-Format Export Engine**:
  - **PDF Report**: Vector PDF report generated natively via Android `PdfDocument`.
  - **CSV Export**: Raw high-frequency sensor readings table.
  - **GPX 1.1**: Standard XML tracks for GIS software & map viewers.
  - **JSON**: Structured session data export.

---

## 📱 Application Flow & Screens

```
   Splash Screen
         │
         ▼
     Dashboard  ───────────────► Walk History ───► Detailed Report
         │                             │                 ▲
         ▼                             ▼                 │
     Start Walk ──► Live Recording ──► Finish Walk ──────┘
```

1. **Splash Screen**: Animated logo branding, automatic permission check, and smooth transition.
2. **Dashboard**: Greeting banner, daily goal step progress ring (`CircularGoalView`), today's summary cards (walks, distance, steps, calories), quick start CTA button, and recent walk history list.
3. **Start Walk**: Form details for Walk Name, Destination, Weather, and Notes.
4. **Live Recording**: High-priority foreground tracking service with persistent notification, live timer (`HH:mm:ss`), metric cards, live graphs, route preview, pause/resume FAB, and finish controls.
5. **Walk Summary Report**: Key metric grid, motion analysis table, interactive route replay map, milestone timeline, and multi-format export action buttons.
6. **Walk History**: Local Room DB list with real-time search, sorting, rename, and delete actions.
7. **Settings**: Dark Mode toggle, configurable sampling rate (50ms–500ms), Unit System (Metric/Imperial), notification toggles, and auto-pause settings.

---

## 🛠️ Architecture & Tech Stack

StepAssist is built following Google's recommended Android app architecture guidelines (MVVM + Repository Pattern):

```
┌─────────────────────────────────────────────────────────┐
│                  UI Layer (MVVM)                        │
│  MainActivity, Navigation Host, BottomNavigationView    │
│  Splash, Dashboard, StartWalk, LiveRecording,           │
│  WalkSummary, History, Settings Fragments               │
└───────────────────────────┬─────────────────────────────┘
                            │ StateFlow / LiveData
┌───────────────────────────▼─────────────────────────────┐
│                 ViewModel & Domain                      │
│  DashboardViewModel, TrackingViewModel,                 │
│  WalkSummaryViewModel, HistoryViewModel                 │
│  AnalyticsEngine (RMS, Cadence, Stability, Calories)    │
└───────────────────────────┬─────────────────────────────┘
                            │ Repository Calls
┌───────────────────────────▼─────────────────────────────┐
│                  Repository Layer                       │
│                   WalkRepository                        │
└──────────────┬───────────────────────────┬──────────────┘
               │                           │
  ┌────────────▼─────────────┐       ┌─────▼───────────────────┐
  │      Room Database       │       │   WalkTrackingService   │
  │  WalkEntity              │       │  SensorManager          │
  │  GpsPointEntity          │       │  FusedLocationProvider  │
  │  SensorSampleEntity      │       │  Foreground Service     │
  └──────────────────────────┘       └─────────────────────────┘
```

### Stack Components

| Component | Technology |
| :--- | :--- |
| **Language** | Kotlin 1.9 (Java 17 JVM Target) |
| **UI Framework** | Material Design 3, ViewBinding, ConstraintLayout, RecyclerView, Custom Canvas Views |
| **Navigation** | AndroidX Navigation Component with SafeArgs |
| **Architecture** | MVVM + Repository Pattern |
| **Concurrency** | Kotlin Coroutines (`StateFlow`, `SharedFlow`, `lifecycleScope`) |
| **Database** | Room Database (SQLite local engine) |
| **Sensors & Location** | Android `SensorManager`, `FusedLocationProviderClient`, `LocationManager` |
| **Service** | Android Lifecycle Foreground Service (`WalkTrackingService`) |
| **Report Generation** | Android `PdfDocument` native API |
| **Build System** | Gradle Kotlin DSL (`build.gradle.kts`), Version Catalog (`libs.versions.toml`) |
| **CI/CD** | GitHub Actions (`.github/workflows/android.yml`) |

---

## 🚀 Building & Running Locally

### Prerequisites
- **JDK**: Java 17 (Temurin / Oracle)
- **Android SDK**: API 34 (Android 14)
- **Gradle**: 8.5 (Wrapper included)

### Setup Steps

1. **Clone the repository**:
   ```bash
   git clone https://github.com/pkurukuladithya/StepAssist.git
   cd StepAssist
   ```

2. **Configure `local.properties`** (set your local Android SDK location):
   ```properties
   sdk.dir=C\:\\Users\\YourUsername\\AppData\\Local\\Android\\Sdk
   ```

3. **Build Debug APK**:
   - On Windows:
     ```cmd
     gradlew.bat assembleDebug
     ```
   - On Linux/macOS:
     ```bash
     chmod +x gradlew
     ./gradlew assembleDebug
     ```

4. **Locate Output APK**:
   ```
   app/build/outputs/apk/debug/app-debug.apk
   ```

---

## 🤖 GitHub Actions CI/CD Integration

The repository includes a ready-to-use GitHub Actions workflow configured in `.github/workflows/android.yml`:

- Runs on `ubuntu-latest` with Java 17 JDK setup.
- Automatically compiles the application using `./gradlew assembleDebug --no-daemon`.
- Uploads the compiled `StepAssist-Debug-APK` artifact on every `push` and `pull_request` to `main` or `master` branches.

---

## 📄 License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

*Developed with ❤️ as an intelligent offline walking analytics companion.*
