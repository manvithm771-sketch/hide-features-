# Phase 0 — Repository and Baseline Audit

**Date:** 2026-12-03  
**Repository:** `manvithm771-sketch/hide-features-`  
**Branch inspected:** `main`  
**Status:** Audit completed; Android baseline build not possible because no Android project exists yet.

## 1. Repository inspection

The repository was inspected through GitHub's repository contents and commit APIs.

Current tracked content:
- `docs/IMPLEMENTATION_PLAN.md`

No other application files or directories were present at the time of inspection.

### Android project components not present

| Component | Finding |
|---|---|
| Android app source | Not present |
| `settings.gradle` / `settings.gradle.kts` | Not present |
| Root or app `build.gradle` | Not present |
| Gradle wrapper | Not present |
| `AndroidManifest.xml` | Not present |
| Kotlin/Java source | Not present |
| AccessibilityService | Not present |
| Accessibility service XML metadata | Not present |
| App settings/preferences | Not present |
| Automated tests | Not present |
| GitHub Actions build workflow | Not present |
| Existing APK / baseline build | Not present |

**Conclusion:** This is currently a documentation-only repository. There is no pre-existing Android implementation to preserve, inspect or build. No app code was changed during this audit.

## 2. Existing project decisions

The implementation plan defines the required user experience:
- Use the installed native Instagram and YouTube apps.
- Suppress Instagram Reels, Instagram Explore/Search discovery, and Reels in the Home feed.
- Suppress YouTube Shorts destinations, shelves and Shorts feed.
- Preserve normal posts, Stories, DMs, profiles, ordinary videos, search, subscriptions and channels.
- Do not replace either app with a browser, WebView or imitation interface.
- Keep screen analysis local and minimize information retained.

The plan also defines a modular Android architecture based on an AccessibilityService, screen-state recognition, app-specific rules, and carefully scoped overlay handling.

## 3. Baseline build result

**Result: Not applicable / blocked.**

A baseline APK cannot be built because the repository has no Gradle project or Android source code. This is not a build failure; there is no build configuration to execute.

## 4. Technical and policy review gate

The proposed design depends on Android Accessibility APIs. Android documents that an AccessibilityService can receive UI events, retrieve active-window accessibility nodes when configured with the required capability, and draw accessibility overlays. Node information may become stale when the UI changes, so snapshots must be reacquired.

References:
- https://developer.android.com/reference/android/accessibilityservice/AccessibilityService
- https://developer.android.com/reference/android/view/accessibility/AccessibilityNodeInfo
- https://developer.android.com/reference/android/view/accessibility/AccessibilityEvent

**Google Play policy requires a dedicated review before release.** Current Play policy says Accessibility API use must be documented in the Play listing; apps that are not genuine disability-support accessibility tools must not claim `isAccessibilityTool=true`, and must provide prominent in-app disclosure and affirmative consent where required. The policy also prohibits deceptive UI manipulation and autonomous actions that initiate, plan and execute actions or decisions. The exact proposed filtering behaviour therefore needs a policy-compliance assessment before a Play release is promised.

References:
- https://support.google.com/googleplay/android-developer/answer/18265346
- https://support.google.com/googleplay/android-developer/answer/16558241
- https://support.google.com/googleplay/android-developer/answer/10964491

This review does not mean the project should be abandoned. It means we must design the implementation and its user disclosures around the actual permitted use, and must not assume that technical feasibility automatically guarantees Play approval.

## 5. Phase 0 exit checklist

- [x] Confirm repository and default branch.
- [x] Inspect root and documentation directory.
- [x] Identify current tracked project files.
- [x] Check for Android source, manifest and Gradle configuration.
- [x] Check for AccessibilityService implementation and metadata.
- [x] Check for tests and build workflows.
- [x] Record whether a baseline build is possible.
- [x] Identify the current Android API and Play policy review requirements.
- [x] Preserve all existing files; no unrelated changes made.

**Phase 0 audit is complete.** The baseline build subtask is marked not applicable because there is no Android project yet.

## 6. Next step — Phase 1 project foundation

Before implementing any Instagram or YouTube filters:
1. Establish a native Android application project in this repository.
2. Use Kotlin and a current stable Android Gradle Plugin / Gradle combination compatible with the chosen compile SDK.
3. Add the Gradle wrapper and a reproducible GitHub Actions debug-build workflow.
4. Add the minimum app shell and manifest.
5. Add an AccessibilityService declaration and metadata only after its exact purpose, event scope, content-retrieval requirement and user disclosure are defined.
6. Build the empty application and verify the APK artifact.
7. Test installation and launch on the user's Android device.
8. Only after this baseline works, implement event observation and foreground package detection.

### Phase 1 must not include yet

- No Instagram or YouTube overlays.
- No feed suppression.
- No tap interception.
- No automated navigation.
- No screen text or screenshot collection.
- No changes to unrelated app UI.

**Phase 1 exit criterion:** A clean, installable Android debug APK builds reproducibly from GitHub Actions, launches successfully, and contains a correctly declared foundation for the later accessibility prototype.

---

**Audit outcome:** Phase 0 completed. Ready to begin Phase 1 — native Android project foundation.
