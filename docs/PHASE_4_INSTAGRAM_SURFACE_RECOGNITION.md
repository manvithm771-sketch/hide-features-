# Phase 4 — Instagram surface reconnaissance and feed-filter foundation

**Status:** Structural diagnostics implemented; feed/Explore suppression is not yet enabled.

## Why this phase exists

The current recognizer detects persistent navigation controls. It does not yet identify the full Instagram Home-feed Reel card or the active Explore discovery container. Applying broad overlays before those structures are identified could hide ordinary posts, Stories, search or messages.

SocialLite's Android documentation confirms native-app Accessibility blocking and says Reels can be blocked inside the native Instagram app. Its public material does not disclose the exact selectors or suppression technique. Some public feature descriptions say Reels stop playing in the feed, but the parent feature matrix notes that the displayed controls are iPhone parent controls and Android options vary. Feed-level native Android parity is therefore a target to verify, not an already-proven implementation detail.

## Implemented in this phase

- The AccessibilityService captures a bounded structural snapshot for Instagram and YouTube.
- The snapshot contains only app resource IDs, Android class names, hierarchy depth, child count, click/scroll flags, screen bounds and coarse label categories.
- It never stores visible text, captions, usernames, messages, passwords or screenshots.
- The report is kept locally and can be copied from the app's diagnostics screen.
- Existing navigation suppression remains isolated. New content surfaces are not masked prematurely.

## Device reconnaissance procedure

On the target Samsung phone:

1. Install the new debug APK and enable the existing Accessibility consent/service.
2. Open Instagram Home and scroll until a Reel appears in the feed.
3. Return to Hide Features and refresh diagnostics; note the package/version and copy the structural report.
4. Repeat while Explore is open.
5. Repeat while the Reels destination is open.
6. Repeat on a normal photo post and a normal video post as negative examples.

The report is sanitized: it includes no raw screen text or private content.

## Next implementation step

Use the observed resource IDs, class roles, hierarchy and bounds to add separate, app-version-aware recognition rules for:
- Instagram Reels navigation destination.
- Instagram Explore/Search destination.
- Reels embedded in the Home feed.
- Active Explore discovery surface.

Only after those rules distinguish positive Reel/Explore examples from ordinary posts, Stories, DMs, profiles and message search should the overlay controller be extended to suppress the corresponding full content containers.

## Exit criteria

- [x] Structural snapshot capture is bounded and local-only.
- [x] Raw visible text is not persisted.
- [x] Existing tab recognition and suppression remain isolated.
- [ ] Capture Home-feed Reel structure on the physical device.
- [ ] Capture Explore screen structure on the physical device.
- [ ] Capture normal post/video negative examples.
- [ ] Add deterministic recognizer tests for the observed signatures.
- [ ] Implement and physically validate full-surface suppression.
