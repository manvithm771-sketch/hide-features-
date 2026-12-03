# Phase 2 — Recognition-only prototype

**Status:** CI build and unit tests passed; physical-device validation pending.

## Scope

This phase adds an opt-in Android AccessibilityService observer and a conservative first-pass recognizer for the Instagram Reels, Instagram Explore and YouTube Shorts bottom-navigation controls.

It does not hide, cover, click, redirect, block or otherwise change either target app. There are no overlays in this phase.

## Privacy and consent

- The app explains Accessibility access before opening Android Accessibility settings.
- The user must affirmatively check the consent box and tap the action.
- The service independently checks the saved consent flag before processing an event.
- The service is configured for Instagram (com.instagram.android) and YouTube (com.google.android.youtube) only.
- Visible text and content descriptions are read transiently to compare against exact feature labels. Raw text is not written to logs, preferences, files or network requests.
- Diagnostics contain only target package, app version, event type, visited-node count, feature diagnostic ID, confidence and evidence codes. A sanitized latest-result summary is stored locally so it can be viewed in the app; no raw screen text is stored.
- No screenshot capture, MediaProjection, OCR, message collection or network transmission is implemented.
- Unchecking consent and tapping the action revokes the local consent flag; the service stops processing subsequent events.

## Recognition limits

This is a candidate detector, not a complete screen classifier. It currently looks for exact labels and resource-ID fragments for the three navigation controls. It does not yet recognise feed Reels, Explore screen content, Shorts shelves, Shorts player, DMs, Stories, ordinary posts or ordinary videos.

A candidate is emitted only at confidence 0.75 or higher. Exact labels alone are insufficient; clickability and/or bottom-navigation location are additional signals. Unknown or weak matches produce no candidate.

## Device validation matrix

| Test | Expected result |
|---|---|
| Install and launch | App opens; consent is unchecked unless previously granted |
| Do not grant consent | Service does not inspect events |
| Grant consent, leave service disabled | App reports consent saved, service not enabled |
| Enable service in Android settings | Service receives events only from the two declared packages |
| Open Instagram Home | Diagnostic output may identify Reels/Explore navigation candidates |
| Open YouTube Home | Diagnostic output may identify Shorts navigation candidate |
| Return to Hide Features and refresh diagnostics | Show only package, app version, node count, candidate IDs and confidence |
| Open DMs, Stories, profiles, ordinary videos | No suppression; candidate false positives must be recorded |
| Revoke consent | Subsequent events are ignored |
| Open another app | No target-app inspection; no UI changes |

A real-device hierarchy inspection is required before any selector is treated as validated. Instagram and YouTube UI versions, locale, node availability and Samsung device behaviour must be recorded during testing.

## Exit criteria

- [x] Debug APK builds successfully.
- [x] Unit tests pass.
- [ ] Consent gate and package allowlist verified.
- [ ] Physical-device diagnostics collected for target and allowed screens.
- [ ] False positives reviewed; unknown screens remain untouched.
