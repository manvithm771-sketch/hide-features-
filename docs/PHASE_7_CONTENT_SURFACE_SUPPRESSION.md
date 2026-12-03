# Phase 7 — Initial content-surface suppression

**Status:** Implemented and merged to `main`; automated build/test validation pending for the latest geometry refinements. Physical-device validation remains outstanding.

## What is implemented

- A separate `content_suppression_enabled` preference, gated by the existing local-recognition consent.
- `ContentSurfaceOverlayController` creates touch-consuming `TYPE_ACCESSIBILITY_OVERLAY` covers for recognised candidate rectangles.
- Supported candidate categories: Instagram Reel card/player and YouTube Shorts shelf/result/player.
- Covers are updated as candidate bounds move, nested duplicate rectangles are deduplicated, and stale covers are removed.
- Covers clear when the service leaves Instagram / YouTube, consent is disabled, the target window is unavailable, the service is interrupted/destroyed, or content suppression is switched off.
- Candidate recognition requires a valid visible, interactive/scrollable node and either a short-form resource ID or a semantic label within a matching short-form container context.
- YouTube shelf classification uses horizontal-container geometry so a vertical feed RecyclerView is not treated as an entire Shorts shelf.
- The service recycles AccessibilityNodeInfo objects left over after its bounded traversal limit.

## Important implementation boundary

The controller does not modify Instagram or YouTube's private view hierarchy. It suppresses detected surfaces by placing an opaque accessibility overlay over their measured bounds and consuming touches. This can leave a blank region in the feed. It is an initial native-app suppression mechanism, not proof that every entry point or player is recognised.

The content-suppression preference is off by default. Keep it opt-in until the following device checks pass.

## Device validation required

On the target device and installed versions:
- Instagram 457.0.0.55.73
- YouTube 21.34.243

Capture separate sanitized reports for:
1. Instagram Home with a Reel card visible.
2. Instagram Home with an ordinary post visible.
3. Instagram Reels player.
4. Instagram Stories and DM conversation (allowed-content regression).
5. YouTube Home with a Shorts shelf visible.
6. YouTube Home with ordinary video recommendations.
7. YouTube Shorts player.
8. YouTube Search with ordinary results and with Shorts results.
9. YouTube normal long-form playback.

For each target surface, confirm the cover spans the whole intended card/shelf/player rather than only a label or the entire vertical feed. Confirm ordinary posts, Stories, DMs and long-form videos remain unobstructed. Unknown layouts must fail open.

## Completion criteria

- [x] Candidate overlays wired into the live AccessibilityService.
- [x] Independent opt-in content suppression control.
- [x] Conservative semantic-context and visibility checks.
- [x] Negative unit tests for generic video labels and vertical feed containers.
- [ ] Latest main-branch CI build passes.
- [ ] Positive and negative device samples collected for all listed surfaces.
- [ ] Cover geometry and touch blocking verified on the physical device.
- [ ] App-version regression and Accessibility / Play policy review completed.
