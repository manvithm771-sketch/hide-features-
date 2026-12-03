# Hide Features

A native Android app project for building local, on-device controls that reduce selected short-form and discovery surfaces in supported social apps.

## Current milestone

**Phase 2: Recognition-only prototype.** The app now contains an opt-in AccessibilityService and a conservative first-pass detector for Instagram Reels, Instagram Explore and YouTube Shorts navigation candidates. It does not hide, cover, click, redirect or block anything yet. CI build and unit tests have passed; physical-device validation is pending.

## Build

The GitHub Actions workflow at .github/workflows/android-debug.yml installs Gradle 9.9.3, generates the Gradle Wrapper, builds the debug APK, and publishes it as the hide-features-debug-apk workflow artifact.

After the wrapper files have been generated locally, build with:

    ./gradlew assembleDebug

## Technical baseline

- Kotlin
- Android Gradle Plugin 9.5.0
- Gradle 9.9.3
- JDK 17
- compileSdk / targetSdk 37
- minSdk 26

The package ID com.hidefeatures.android is provisional and can be changed before a public release.

## Scope and privacy

Recognition is opt-in and limited to the Instagram and YouTube package names. Visible labels are inspected transiently for exact feature matching; raw screen text is not logged, stored or transmitted. Diagnostics contain only structural counts and feature candidate IDs. The current build does not use overlays, screenshots, OCR, MediaProjection, automatic taps or network transmission of screen information. Accessibility policy and disclosure compliance must be reviewed before any public release.
