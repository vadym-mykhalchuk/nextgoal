# NextGoal

![CI](https://github.com/vadym-mykhalchuk/nextgoal/actions/workflows/ci.yml/badge.svg)
![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)
![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)

🏆 Brain Boost nomination at **MetLife Award 2026** · 3rd place at **Junior EXPO 2026** (Junior Achievement Ukraine).

NextGoal is an Android app for planning savings goals and keeping track of contributions. It stores goals and progress on the device so the core workflow works offline.

## Screenshots

<p align="center">
  <img src="docs/screenshots/home.png" alt="NextGoal planner screen with active savings goals" width="230" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/goal-detail.png" alt="NextGoal goal details and contribution history" width="230" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/insights.png" alt="NextGoal savings trend insights chart" width="230" />
</p>

## Features

- Set a savings target, currency and deadline for each goal.
- Record contributions and review progress over time in a savings chart.
- Schedule daily reminders to contribute.
- Unlock countries on a map as you make progress.
- Switch the interface language and theme in settings.

## Tech stack

Kotlin, AndroidX, XML layouts with View Binding, SharedPreferences, and Gradle Kotlin DSL. The project includes JUnit and Robolectric tests for goal calculations, persistence and reminders.

## Run locally

1. Open the repository root in Android Studio and select JDK 17 for Gradle.
2. Install Android SDK Platform 35, then sync the Gradle project.
3. Run the `app` configuration on an emulator or device with Android 7.0 (API 24) or newer.

On Windows, build the debug APK and run unit tests with the Gradle wrapper.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

On macOS or Linux, use `./gradlew` with the same tasks.

See the [Ukrainian user guide](docs/USER_GUIDE_UA.md) for the main workflows.
