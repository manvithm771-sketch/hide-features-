# Hide Features — Native Instagram & YouTube Filtering Plan

## Product objective
Remove short-form feeds and destinations from the original Instagram and YouTube Android apps while preserving ordinary social functionality.

## Current implementation status
- Native Android AccessibilityService foundation and consent gate.
- Navigation candidate recognition for Instagram Reels/Explore and YouTube Shorts.
- Navigation overlays and selected-destination Back guard prototype.
- Expanded privacy-safe structural reconnaissance.
- Experimental content-surface semantic reconnaissance for explicit Reel/Shorts resource IDs and accessibility descriptions.
- Content-surface candidates are diagnostic only. They are not blocked yet.
- No validated feed-level content suppression is active.

## Required behaviour

### Instagram
Remove Reels tab, Home-feed Reels, Reels player and Explore/discovery. Preserve ordinary posts, ordinary videos, Stories, DMs, profiles and normal navigation.

### YouTube
Remove Shorts tab, Shorts shelves, Shorts in search/recommendations and Shorts player. Preserve normal videos, search, subscriptions, channels, playlists and history.

## Stages
1. Accessibility foundation and consent.
2. Navigation recognition.
3. Navigation affordance suppression.
4. Structural reconnaissance.
5. Selected destination guard.
6. Expanded content-surface reconnaissance.
7. Validate Instagram Reel card/player signatures against Home Reel and ordinary-post device samples; then implement suppression.
8. Validate YouTube Shorts shelf/result/player signatures against Shorts and ordinary-video samples; then implement suppression.
9. Samsung lifecycle and app-version regression.
10. Privacy, disclosure and Play release review.

## Validation rule
A target feature is not considered removed merely because its tab is covered or its destination is exited. Every target content surface needs positive recognition tests and adjacent allowed-content negative tests. Unknown layouts fail open rather than hiding ordinary content.
