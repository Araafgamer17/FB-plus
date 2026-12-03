# FB+

A lightweight, distraction-free Android wrapper for Facebook (`com.araafgamer17.fb`) built with Kotlin. FB+ focuses on speed, clean navigation, and essential controls without heavy third-party bloat.

## Overview

FB+ wraps the mobile web experience in a compact Android client designed to stay responsive on everyday devices while keeping login sessions intact and putting common browsing controls right where you need them.

## Key Features

- Fast, lightweight WebView client tailored for mobile browsing
- Persistent session cookies so you stay signed in across app restarts
- Smooth page navigation with back/forward history, refresh, and external link routing
- Clean, minimalist interface designed to stay clutter-free and easy to use on mobile screens
- Built-in preferences for managing cache, appearance, and browsing behavior

## Repository Layout

```text
FB-plus/
  app/                 Main Android application module
  builds/              Build output artifacts
  gradle/              Gradle wrapper files
  LICENSE              GNU General Public License v3.0
  README.md            Project documentation
  build.gradle.kts     Root Gradle build script
  gradle.properties    Gradle configuration properties
  gradlew              Unix/macOS Gradle wrapper script
  gradlew.bat          Windows Gradle wrapper script
  gradlew.sh           Shell script helper
  metadata.json        Project metadata
  settings.gradle.kts  Gradle project settings

```

## Getting Started

1. Clone the repository to your local machine:
```bash
git clone https://github.com/Araafgamer17/FB-plus.git

```


2. Open the project in Android Studio and allow Gradle to sync.
3. Build and run the `app` module on a connected device or emulator, or run a Gradle build from the project root:
```bash
./gradlew assembleDebug

```


On Windows, run:
```bat
.\gradlew.bat assembleDebug

```
