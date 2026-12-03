# Hide Features

A native Android project to suppress short-form Reels and Shorts surfaces inside the original Instagram and YouTube apps while preserving ordinary content.

## Current implementation milestone

The Android app currently contains:
- An opt-in AccessibilityService limited to Instagram and YouTube.
- Navigation-tab recognition and navigation overlay prototypes.
- An experimental content-surface recogniser for Reel cards/players and Shorts shelves/results/players.
- An independently controlled, opt-in content overlay controller that covers detected candidate bounds and consumes touches.
- Local-only diagnostics that retain structural metadata and coarse feature categories, not captions, usernames, messages or screenshots.
- Negative recognition tests to reject generic video surfaces and ambiguous uses of the words “reels” / “shorts”.

**Important:** content overlays are an initial suppression mechanism, not proof that every Reels / Shorts surface has been removed. The installed Instagram and YouTube versions still need real-device positive and negative samples, bounds validation and regression testing. Unknown layouts fail open. The controller does not rewrite the host apps' private view hierarchy.

## Build

The GitHub Actions workflow at `.github/workflows/android-debug.yml` runs unit tests and builds the debug APK with JDK 17 and Gradle 9.9.3.

## Technical baseline

- Kotlin / Android AccessibilityService
- Android Gradle Plugin 9.5.0
- Gradle 9.9.3
- JDK 17
- compileSdk / targetSdk 37
- minSdk 26

## Privacy and distribution

Visible labels are inspected transiently for feature recognition. Raw screen text is not logged, stored or transmitted. Accessibility disclosure, consent, Play policy and release eligibility require a separate review before distribution.
