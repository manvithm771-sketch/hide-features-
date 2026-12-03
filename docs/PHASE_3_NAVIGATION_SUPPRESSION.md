# Phase 3 — Navigation suppression prototype
**Status:** Source implementation committed; CI build and device validation pending.

## Implemented
- Carries recognized screen-space bounds from AccessibilityNodeInfo through the recognition report.
- Adds opt-in TYPE_ACCESSIBILITY_OVERLAY covers for Instagram Reels, Instagram Explore and YouTube Shorts navigation controls.
- Requires both the existing recognition consent and a separate suppression checkbox, unchecked by default.
- Consumes touches inside the covered rectangles; updates their position/size on subsequent scans.
- Clears covers when consent/suppression is off, another app becomes active, the service is interrupted or destroyed, or Android rejects the overlay.
- Fails open for weak candidates or invalid bounds. Stores only sanitized diagnostic metadata.

## Platform boundary
Accessibility overlays are a supported Android mechanism for placing service-owned windows above another app. They do not remove or mutate that app's native views. This phase covers navigation tabs only; it does not yet filter feed Reels, Explore content, Shorts shelves, Shorts players or search-result cards.

The overlay surface follows system light/dark mode. An app-specific theme that differs from system mode can produce a visible patch. Device testing must check alignment, touch interception, theme appearance and cleanup. This is a prototype, not a claim of pixel-perfect parity.

## Device validation
1. Install Phase 3 APK and enable the Accessibility service.
2. Leave suppression unchecked; verify tabs behave normally.
3. Enable suppression and apply the setting.
4. Instagram Home: confirm only Reels and Explore tab rectangles are covered; Home, Create, Activity and Profile remain usable.
5. Tap covered locations; verify blocked destinations do not open.
6. Verify Instagram DMs, Stories and profiles remain usable.
7. YouTube: verify Shorts tab is covered while Home, Subscriptions and Search remain usable.
8. Disable suppression; verify covers disappear. Leave the target apps and verify lifecycle cleanup.
9. Check light and dark themes.

## Exit criteria
- [ ] CI unit tests and APK build pass.
- [ ] All three overlay rectangles align with their target controls.
- [ ] Covered controls cannot be activated.
- [ ] Adjacent navigation and ordinary screens remain usable.
- [ ] Disable, app-switch and service-stop cleanup verified.
- [ ] Light/dark appearance checked.
