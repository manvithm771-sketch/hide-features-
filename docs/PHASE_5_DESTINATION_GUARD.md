# Phase 5 — Selected destination guard

**Status:** Implemented in code; physical-device validation required.

The recognizer now records whether a target navigation node or its clickable parent is selected. The service listens for view-selected and view-clicked events. When a recognized Reels, Explore or Shorts destination is selected while suppression is enabled, it issues one Android Back global action. A latch prevents repeated Back actions while the same selected destination remains active. Existing navigation overlays remain separate.

This is only a destination-level guard. It does not yet classify Instagram feed Reels, Explore content, YouTube Shorts shelves, Shorts mixed into search results, or direct links whose selected tab state is not exposed.

## Device validation

Test Instagram 457.0.0.55.73 and YouTube 21.34.243:
1. Home must not trigger Back.
2. Instagram Reels and Explore must return to the previous allowed destination.
3. YouTube Subscriptions and Search must remain usable.
4. YouTube Shorts must return to the previous allowed destination.
5. Ordinary videos, profiles, Stories and DMs must remain unaffected.
6. With suppression disabled, no guard or overlay should run.

The selected-state property must be confirmed on the physical device before treating this as reliable.
