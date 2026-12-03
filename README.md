# Hide Features

A native Android app project for building local, on-device controls that reduce selected short-form and discovery surfaces in supported social apps.

## Current milestone

**Phase 1: Android foundation.** This repository currently builds a minimal native Android shell. No Instagram or YouTube filtering is implemented or active yet.

## Build

The GitHub Actions workflow at `.github/workflows/android-debug.yml` installs Gradle 9.9.3, generates the Gradle Wrapper, builds the debug APK, and publishes it as the `hide-features-debug-apk` workflow artifact.

After the wrapper files have been generated locally, build with:

```bash
./gradlew assembleDebug
```

## Technical baseline

- Kotlin
- Android Gradle Plugin 9.5.0
- Gradle 9.9.3
- JDK 17
- compileSdk / targetSdk 37
- minSdk 26

The package ID `com.hidefeatures.android` is provisional and can be changed before a public release.

## Scope and privacy

The intended filtering engine is planned to run on-device. The project does not currently request Accessibility access, inspect other apps, capture screens, or collect user activity. Any later Accessibility Service implementation must include a clear purpose, user-facing disclosure and consent, least-privilege behaviour, and a Play policy review before release.
