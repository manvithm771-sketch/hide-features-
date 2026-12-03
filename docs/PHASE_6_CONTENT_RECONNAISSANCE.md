# Phase 6 — Expanded content-surface reconnaissance

**Status:** Implemented in code; CI and device validation pending.

## Objective
Capture enough privacy-preserving structure to identify content containers in Instagram and YouTube before writing app-version-specific filtering rules.

## Changes
- Expanded bounded traversal from 350 nodes / depth 18 to 600 nodes / depth 24.
- Added ancestor paths made only from resource-ID names and Android class names.
- Added boolean accessibility traits: visible, enabled, selected, focusable, clickable, scrollable, text-present and description-present.
- Added node bounds, approximate area, child count and a bounded list of accessibility action IDs.
- Added coarse label categories including Reel, Shorts, shelf, carousel, video, post, story, sponsored and suggested.
- The diagnostic UI now copies the package, app version, event type, node count, recognition candidates and structure as one report.
- No actual text, content descriptions, captions, usernames, messages, password values or screenshots are persisted.

## Device sampling matrix
Capture one report per state, copying each report before moving to the next state:
1. Instagram Home with a normal photo post visible.
2. Instagram Home with a Reel card visible.
3. Instagram Explore.
4. Instagram Reels destination/player.
5. Instagram profile grid.
6. Instagram Stories.
7. Instagram DM conversation.
8. YouTube Home with ordinary video cards.
9. YouTube Home with a Shorts shelf visible.
10. YouTube Shorts destination/player.
11. YouTube search with ordinary video results.
12. YouTube search where Shorts results appear.
13. YouTube Subscriptions.
14. YouTube ordinary long-form video playback.

Do not include screenshots or manually transcribed message/caption content in reports. The diagnostic report is local and sanitized.

## Why actual device samples are still required
Android exposes a window accessibility tree, not necessarily the app's complete internal view tree. Nodes can be absent for custom/embedded surfaces, and the tree may not map one-to-one to actual views. The exact app resource IDs and hierarchy are version-specific. A generic "video" or "short" label alone is not enough to suppress a content card safely.

## Exit criteria
- [x] Expanded, bounded, local-only structural snapshot.
- [x] Ancestor paths and accessibility traits.
- [x] Complete report copy action.
- [ ] Collect positive Reel and Shorts surface snapshots from the user's installed versions.
- [ ] Collect ordinary post/video negative snapshots.
- [ ] Derive separate deterministic signatures per surface.
- [ ] Add unit tests for positive and negative signatures.
- [ ] Enable full-surface suppression only after false-positive tests pass.
