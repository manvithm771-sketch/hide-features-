# Hide Features — Native Instagram & YouTube Filtering Plan

## Current status — 2026-12-03
- Native Android foundation and AccessibilityService are implemented.
- Instagram Reels/Explore and YouTube Shorts navigation candidates are recognized.
- Navigation overlays and local sanitized hierarchy diagnostics are implemented.
- Selected-state recognition and a one-shot destination Back guard have been added; the new code requires a CI build and device validation.
- Feed-level Reels, Explore content, Shorts shelves, mixed search results and direct-player suppression remain incomplete.

## Required behaviour

Instagram: remove Reels tab, Home-feed Reels, Reels player, Explore/discovery; preserve ordinary posts, ordinary videos, Stories, DMs, profiles and normal navigation.

YouTube: remove Shorts tab, Shorts shelves, Shorts search/recommendation cards and Shorts player; preserve normal videos, search, subscriptions, channels, playlists and history.

## Engineering stages
1. Accessibility foundation and consent.
2. Navigation recognition and local hierarchy diagnostics.
3. Navigation affordance suppression.
4. Content-surface reconnaissance using real positive and negative device snapshots.
5. Selected destination guard.
6. Instagram feed Reels and Explore surface suppression.
7. YouTube Shorts shelf, search and player suppression.
8. Samsung lifecycle, reliability and app-version regression.
9. Privacy, disclosure and Play release review.

## Validation rule
A feature is not considered removed merely because its tab is covered. Every target surface needs positive recognition tests and nearby allowed-content negative tests. Unknown layouts must fail open rather than hide ordinary content.
