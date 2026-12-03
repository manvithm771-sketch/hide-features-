# SocialLite Android research and Hide Features engineering plan

Research checked: 3 December 2026.

## What SocialLite publicly confirms

Primary sources:
- Android product page: https://sociallite.app/for-android/
- FAQ: https://sociallite.app/faq/
- Platform controls: https://sociallite.app/parents/platforms/
- Terms: https://sociallite.app/terms/
- Google Play: https://play.google.com/store/apps/details?id=com.sociallite.android

SocialLite's Android page says the original Instagram and YouTube apps remain installed and Android Accessibility recognises when Reels, Shorts or Spotlight opens inside a supported app, then blocks it locally. Its FAQ Android section explicitly confirms native Instagram Reels blocking. The FAQ distinguishes Android native-app blocking from separate optimized in-app versions for Instagram and YouTube.

The controls page describes the observable target:
- Instagram: remove the Reels tab and stop Reels playing in the feed; preserve posts, Stories and messages.
- Instagram Explore: separate control from Reels.
- YouTube: remove Shorts tab and stop Shorts playback; preserve subscriptions and search.
- Recommendations, ads, suggested posts and story ads are separate controls, not automatically part of Reels/Shorts blocking.

The public documentation does not disclose SocialLite's private selectors, node signatures, overlay strategy, event timings, or exact suppression algorithm. Its Terms also say it does not guarantee all target content will be blocked or future app updates will remain compatible. We must not claim to know undocumented internals.

## Engineering interpretation

Android Accessibility can expose a partial, changing accessibility tree, send events, invoke supported node actions, perform global actions, and draw accessibility overlays. It cannot rewrite Instagram or YouTube's private source code or remove content from their servers. Nodes may be stale or absent. Some media surfaces may be represented by custom or embedded views with little semantic information.

Reproduce the user-visible effect with a layered native-app filter:
1. Suppress known Reels/Shorts navigation affordances.
2. Detect entry into the dedicated Reels/Shorts destination and prevent that destination from remaining open.
3. Detect in-feed Reel cards and Shorts shelves/results using validated accessibility-tree signatures and ancestor/container context.
4. Suppress the complete target content region while preserving adjacent allowed content.
5. Detect full-screen short-form players and prevent progression to another short.
6. Keep ordinary Instagram posts, Stories, DMs, profiles and ordinary YouTube videos, search and subscriptions functional.
7. Fail open on unknown layouts rather than hide unrelated content.

The precise suppression primitive (dismiss action, bounded accessibility overlay, or return navigation) must be selected per validated surface. A generic keyword match is not a production selector.

## Current implementation in Hide Features

- Navigation recognition and suppression prototype remains active.
- Structural reconnaissance reports sanitised IDs, classes, ancestor paths, boolean traits, bounds and coarse label categories.
- Content-surface reconnaissance extracts only semantic tokens reel/reels/shorts transiently from node text/description, plus resource ID, class, ancestor path and bounds.
- Raw visible text, captions, usernames, DMs, passwords and screenshots are not persisted.
- Content candidates are diagnostics only. They are not yet used to suppress feed cards or players.
- The classifier deliberately ignores generic video labels to avoid blocking normal videos.

## Required device validation matrix

For the exact installed versions:
- Instagram 457.0.0.55.73: Home Reel, Home ordinary photo post, Home ordinary video post, Reels destination/player, Explore, Story viewer, DM-shared video.
- YouTube 21.34.243: Home Shorts shelf, Home ordinary video card, Shorts destination/player, Search Shorts result, Search ordinary video result, Subscriptions, long-form player.

For every positive target sample, capture at least one adjacent negative sample. A signature is eligible for suppression only when:
- It is stable across repeated samples.
- It identifies the full target container, not only a text label.
- It does not match ordinary posts/videos or private-message content.
- Its bounds and hierarchy are valid.
- Unit tests cover positive and negative cases.

## Release and policy constraints

Accessibility is a sensitive Android API. This app is not a disability-support tool, so it must not declare itself with isAccessibilityTool=true. Before Play distribution, review the current Accessibility API declaration and prominent in-app disclosure/consent requirements. Google's policy also restricts autonomous actions and deceptive UI manipulation; implementation and release eligibility need a policy review. Do not promise Play approval.

## Exit criteria

The product is not complete until the entire Reels/Shorts experience is unavailable in the native apps, normal content remains usable, Samsung background-lifecycle behaviour is reliable, and physical tests pass on the target Instagram and YouTube versions.
