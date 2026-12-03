# Hide Features — Native Instagram & YouTube Filtering Plan

## Product objective
Remove short-form feeds and destinations from the original Instagram and YouTube Android apps while preserving ordinary social functionality.

## Current implementation status
- Native Android AccessibilityService foundation and consent gate.
- Navigation candidate recognition for Instagram Reels/Explore and YouTube Shorts.
- Navigation overlays and selected-destination Back guard prototype.
- Expanded privacy-safe structural reconnaissance.
- Experimental content-surface semantic reconnaissance for explicit Reel/Shorts resource IDs and accessibility descriptions.
- Added an opt-in content-surface suppression controller that places touch-consuming accessibility covers over recognised Reel / Shorts candidate bounds.
- Content suppression is independently controlled from navigation suppression and requires the existing local-recognition consent.
- Semantic label matches now require a Reel / Shorts-specific resource ID or matching container context to reduce false positives.
- Content covers are an initial implementation, not verified full-feed removal: actual Instagram / YouTube accessibility samples and physical-device validation are still required.
- The implementation does not modify the host apps' internal view hierarchy; it suppresses detected surfaces at the Android accessibility-window layer.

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
A target feature is not considered removed merely because its tab is covered or its destination is exited. Every target content surface needs positive recognition tests and adjacent allowed-content negative tests. The current content-cover controller is opt-in and fail-open for unknown layouts, missing bounds or rejected overlays. Do not describe the product as complete until all target surfaces and allowed-content regressions pass on the installed app versions.
