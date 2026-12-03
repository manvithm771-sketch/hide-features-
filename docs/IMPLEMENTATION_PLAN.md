# Hide Features — Native Instagram & YouTube Filtering Plan

**Document status:** Research-backed implementation blueprint  
**Prepared:** 2026-12-03  
**Repository:** `manvithm771-sketch/hide-features-`  
**Target platform:** Android  
**Product objective:** Reproduce the *observable native-app filtering experience* described by SocialLite on Android, using an independent implementation. This document is a plan, not a claim that filtering has already been implemented.

---

## 1. Product definition

Hide Features must let a person launch the **original Instagram and YouTube apps directly**, from their normal launcher icons, and use those apps with selected distracting surfaces visually absent or inaccessible.

This is not a browser, WebView, replacement client, redirect flow, warning screen, or full-app blocker. The installed Instagram and YouTube apps remain the apps the person opens and uses.

### 1.1 Instagram target

Open the real Instagram app into its ordinary Home experience.

**Remove / suppress:**
- The Reels destination/tab.
- Reels appearing as feed items in the Home feed.
- The Explore/Search destination and its discovery surface.

**Keep working:**
- Home feed with ordinary posts.
- Stories row and Story viewer.
- Direct messages and conversations.
- Profiles and profile navigation.
- Ordinary photo and video posts.
- Normal account navigation and other non-targeted functions.

**Scope clarification:** “Remove Instagram Search” means suppress the Explore/Search discovery destination, not indiscriminately disable every search field in the app. For example, message search should not be broken unless a later, explicit requirement says otherwise.

### 1.2 YouTube target

Open the real YouTube app into its ordinary Home experience.

**Remove / suppress every Shorts surface in scope:**
- Shorts bottom-navigation destination.
- Shorts shelves/rows on Home and other feeds.
- The vertical Shorts player/feed.
- Shorts cards in search results and other recommendation surfaces, where they can be reliably identified.

**Keep working:**
- Normal YouTube Home experience, excluding Shorts shelves.
- Ordinary long-form and standard videos.
- Search and normal video search results.
- Subscriptions and channel pages.
- Playlists, Library, History and ordinary video playback.

A normal video must not be hidden merely because it contains video or has a portrait thumbnail. Shorts classification must use multiple signals and screen context.

### 1.3 Non-negotiable experience rules

1. Launch the original app directly. Do not launch a Hide Features browser or alternate feed.
2. Do not change the original app's login/session or ask for Instagram/Google credentials.
3. Do not show a warning page when a blocked destination is tapped. The destination should not be available through the visible interface.
4. Do not block the entire Instagram or YouTube app.
5. Do not break allowed navigation to make a blocked feature disappear.
6. Process screen information locally. Do not upload screen text, screenshots, messages, account details or browsing activity.
7. If the detector is uncertain, prefer preserving the screen over hiding an unrelated part of the app. A false positive that breaks DMs, Stories, search or normal videos is worse than a missed blocked surface.

---

## 2. SocialLite research — what is confirmed and what is not

Research reviewed on 2026-12-03:
- SocialLite official Android page: https://sociallite.app/for-android/
- SocialLite FAQ: https://sociallite.app/faq/
- SocialLite feature-control matrix: https://sociallite.app/parents/platforms/
- SocialLite Google Play listing: https://play.google.com/store/apps/details?id=com.sociallite.android
- SocialLite Instagram guide: https://sociallite.app/how-to-remove-reels-from-instagram/
- SocialLite YouTube Shorts guide: https://sociallite.app/block-youtube-shorts/

### 2.1 Strongest evidence for native Android filtering

SocialLite's official Android page says Android users keep their installed apps, that SocialLite uses Android Accessibility permission to recognize distracting features inside supported apps, and that Instagram opens with the Reels tab gone. It describes this as blocking inside the real apps.

Its Android FAQ separately says the native-app Accessibility permission is used to detect and block distracting features locally, and specifically says Reels are blocked in the native Instagram app on Android. It also says YouTube and Instagram have optional optimized in-app versions with extra customization.

The SocialLite Google Play listing describes Accessibility Service use to monitor social-app use and apply configured restrictions. Its feature description lists short-form feeds, algorithmic recommendations, Explore/discovery pages, live streams, shopping tabs and sponsored content among the kinds of surfaces it targets.

### 2.2 Feature behaviour described by SocialLite

The SocialLite feature-control page describes these relevant outcomes:

| App | Suppressed | Preserved |
|---|---|---|
| Instagram | Reels tab and Reels in feed; Explore/Search destination | Posts, Stories, messages |
| YouTube | Shorts tab and Shorts playback | Subscriptions and search |

SocialLite's Instagram guide also lists Reels in the feed and Explore recommendations as removed, while listing DMs, profiles, posts and Stories as preserved. Its YouTube guide lists Shorts shelves, Shorts tab, Shorts autoplay loops and Shorts in search results as removed, while preserving regular videos, subscriptions, channels, search, playlists and history.

### 2.3 Important documentation inconsistency

Some SocialLite SEO guide pages describe opening Instagram or YouTube through a focused/optimized SocialLite view and explicitly say that view is not the native app. That is a different product path from the Android page and FAQ's native-app Accessibility blocking description.

**Engineering decision:** Use the official Android native-app description and the Android FAQ as the target for this project. Treat optimized/browser-like views as out of scope. Do not infer SocialLite's private implementation from marketing pages. SocialLite has not published its source code or a complete technical explanation of its internal filtering algorithm.

### 2.4 What we can learn, and what we cannot claim

Confirmed from SocialLite's public Android documentation:
- Android Accessibility permission is its stated mechanism for native-app blocking.
- The stated outcome is that the real apps remain in use and selected features are blocked locally.
- The Reels tab can be absent while other Instagram functions remain.
- Shorts can be blocked while normal YouTube functions remain.

Not publicly confirmed:
- The exact node-identification rules SocialLite uses.
- Whether a particular blocked surface is hidden using an accessibility overlay, navigation interception, supported accessibility actions, or a combination.
- Its internal app-version compatibility database, visual matching, timing strategy or fallback logic.

Hide Features must develop and test its own mechanism rather than pretending to know SocialLite's private code.

---

## 3. Android technical foundation

### 3.1 AccessibilityService is the primary candidate

Build a native Android `AccessibilityService` that is explicitly configured to observe only the supported target apps:
- Instagram package: `com.instagram.android`
- YouTube package: `com.google.android.youtube`

The service should:
1. Receive relevant window and view accessibility events.
2. Confirm which supported package owns the active window.
3. Retrieve the current accessibility window/node hierarchy when permitted.
4. Inspect the current visible interface and identify known target elements.
5. Apply only the filtering rule(s) enabled for that app.
6. Re-evaluate after meaningful UI changes, navigation and scrolling.
7. Remove all filtering overlays immediately when the user leaves the target app or the relevant screen.

Android API references:
- AccessibilityService: https://developer.android.com/reference/android/accessibilityservice/AccessibilityService
- AccessibilityNodeInfo: https://developer.android.com/reference/android/view/accessibility/AccessibilityNodeInfo
- AccessibilityEvent: https://developer.android.com/reference/android/view/accessibility/AccessibilityEvent
- AccessibilityServiceInfo: https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo

### 3.2 What the Android API actually permits

With the required service metadata and user permission, Android exposes an accessibility representation of the active app's window. The service can inspect node properties such as:
- Text and content description.
- View/resource identifier, when exposed.
- Class/role information.
- Clickable, scrollable and focusable state.
- Parent/child hierarchy.
- Screen bounds.

The service can perform supported accessibility actions on nodes and can create accessibility overlay windows. Android documentation also warns that accessibility nodes can become stale as the app UI changes; the service must reacquire the current tree rather than relying on old node objects.

### 3.3 Important platform boundary: do not describe overlays as true view removal

An AccessibilityService runs outside Instagram and YouTube. It does **not** gain permission to rewrite their private layouts, delete their native View objects, or modify their source code.

A targeted accessibility overlay can cover a known element and prevent interaction with the covered area. Supported accessibility actions may also help with navigation or scrolling. However, an overlay is not the same thing as deleting a native view: depending on the app layout, a covered tab/card may leave a gap or underlying layout space.

Therefore the engineering target is:
- Make blocked controls and content absent from the user's usable visual experience.
- Prevent accidental interaction with blocked targets.
- Preserve the layout and touch behaviour of allowed areas.
- Avoid full-screen warning overlays or replacement screens.
- Test whether each surface can be suppressed cleanly on actual Instagram/YouTube versions.

Do not claim pixel-perfect structural removal until the real-device prototype proves it.

### 3.4 Candidate filtering techniques

Use the least intrusive technique that passes the visual and interaction tests.

**Technique A — accessibility-node actions**
- Use only documented, supported actions.
- Useful for controlled navigation or scrolling when the target is unambiguous.
- Do not blindly click, back out, or repeatedly scroll; that can cause loops or destroy normal navigation.

**Technique B — targeted TYPE_ACCESSIBILITY_OVERLAY**
- Anchor a small overlay to the bounds of a confidently identified tab or content container.
- Match the surrounding app surface colour/theme where possible.
- Consume touch over the blocked target so the original button/card cannot be activated.
- Recalculate position after layout, orientation, window or density changes.
- Remove the overlay immediately when the target disappears or the user leaves the app.
- Never leave stale overlays over unrelated screens.

**Technique C — container suppression / feed skipping**
- For an inline Reel or Shorts shelf, identify the full card/container, not just the thumbnail or video player.
- Prototype whether the item can be skipped using a safe supported scroll action or covered without damaging adjacent posts.
- Do not classify every video card as a Reel or Short.
- If clean suppression cannot be achieved reliably, keep the item visible in the prototype and record the limitation rather than hiding a normal post.

**Technique D — visual recognition fallback**
- Do not begin with OCR, screen recording or MediaProjection.
- First determine whether accessibility semantics and bounds are sufficient.
- Any later visual-recognition approach requires a separate privacy, permission, battery and Play policy review. No screenshot or screen-content upload is allowed.

---

## 4. Proposed system architecture

Keep the system modular so Instagram and YouTube rules do not become one large collection of fragile conditions.

### 4.1 Modules

**A. Accessibility service**
- Owns Android lifecycle and accessibility callbacks.
- Filters events by target package.
- Maintains the currently active target app.
- Requests a fresh node tree when required.
- Delegates analysis to the recognition engine.

**B. Window and node snapshot reader**
- Reads the active window and relevant child hierarchy.
- Captures only the minimum in-memory attributes required for classification.
- Uses defensive traversal limits and handles null/stale nodes.
- Does not persist screen text, message content, screenshots or account information.

**C. Interface recognition engine**
- Converts the current hierarchy into a compact screen snapshot.
- Uses resource IDs, content descriptions, text labels, node roles, parent/child structure, bounds and screen context.
- Uses confidence scoring and multiple signals.
- Recognizes screen states such as Instagram Home, Instagram Explore, Instagram Reels, YouTube Home, YouTube Shorts, YouTube Search, Subscriptions and ordinary video playback.

**D. Rule engine**
- Reads the user's local feature preferences.
- Evaluates app-specific rules against the recognized screen state.
- Returns a structured decision: no action, hide target tab, suppress target card, suppress target destination, or clear an existing overlay.
- Never guesses when confidence is below the configured threshold.

**E. Overlay controller**
- Creates, updates and removes narrowly bounded accessibility overlays.
- Tracks overlay identity and target identity.
- Prevents duplicate overlays.
- Clears all overlays on app switch, service disconnect, screen transition or invalid target.
- Has a hard cleanup path so a crash or stale node cannot leave a permanent mask.

**F. App-specific rule profiles**
- Separate Instagram and YouTube recognition/rule profiles.
- Version-aware selectors and test fixtures.
- Locale-aware labels.
- A profile can be disabled safely if an app update breaks its selectors.

**G. Settings and diagnostics**
- Independent toggles for Instagram Reels, Instagram Explore/Search and YouTube Shorts.
- Clear Accessibility permission status.
- Local-only diagnostic mode that records event type, package, rule ID, confidence and action outcome — never message text or screen contents.
- A visible service status and a straightforward way for the user to disable the service.

### 4.2 Runtime flow

```text
User opens original Instagram / YouTube
                 |
                 v
       AccessibilityService event
                 |
                 v
       Is package supported?
          /             \
        No               Yes
        |                 |
 Clear our overlays       v
                    Read fresh window tree
                           |
                           v
                 Build screen snapshot
                           |
                           v
                 Recognize screen + nodes
                           |
                           v
                Evaluate enabled local rules
                           |
                +----------+----------+
                |                     |
          Confidence low        Target confirmed
                |                     |
        Leave UI untouched            v
                             Apply narrow suppression
                                      |
                                      v
                           Re-check after UI changes
                                      |
                                      v
                        Clear stale overlays on exit
```

### 4.3 State model

Maintain explicit states rather than reacting to text matches alone:

- `OUTSIDE_SUPPORTED_APP`
- `INSTAGRAM_HOME`
- `INSTAGRAM_EXPLORE`
- `INSTAGRAM_REELS`
- `INSTAGRAM_OTHER`
- `YOUTUBE_HOME`
- `YOUTUBE_SEARCH`
- `YOUTUBE_SUBSCRIPTIONS`
- `YOUTUBE_SHORTS`
- `YOUTUBE_VIDEO_PLAYER`
- `UNKNOWN_TARGET_APP_SCREEN`

The state machine must permit transitions back to normal states without restarting the target app. An unknown state must not inherit a previous screen's overlay decisions.

---

## 5. Recognition strategy

### 5.1 Do not rely on one text label

Text-only detection is fragile because:
- Labels vary by locale.
- Instagram/YouTube can change wording.
- Some controls are icon-only.
- A label such as “Search” may appear in more than one context.
- Feed items may be rendered with different accessibility semantics across app releases.

Use a weighted combination of:
1. Resource/view ID, if present and stable.
2. Content description and visible text.
3. Node class/role and clickability.
4. Parent/child hierarchy.
5. Screen location and bounds.
6. Nearby navigation labels/icons.
7. Current recognized screen state.
8. App version/profile compatibility.

A match should require a combination of signals, not merely the word “Reels”, “Shorts” or “Search”.

### 5.2 Instagram recognition profile

Identify and test these separately:

**Bottom navigation**
- Home destination.
- Reels destination.
- Explore/Search destination.
- Messages destination.
- Profile destination.

The rule engine should suppress only the Reels and Explore/Search destinations. It must not cover adjacent Home, Messages or Profile hit areas.

**Home feed**
- Distinguish ordinary post containers from Reel containers.
- Look for explicit Reel labels/actions and known hierarchy patterns.
- Treat video playback alone as insufficient evidence.
- Detect feed changes after scroll and reacquire the node tree.
- Suppress only a confidently classified Reel item, never the whole feed.

**Explore/Search**
- Suppress the Explore/Search destination and its discovery screen.
- If a direct route or alternate entry reaches the same discovery screen, recognize that screen state and apply the same rule.
- Preserve unrelated search controls such as message search unless a separate product requirement is approved.

**Allowed screens**
- Story row and Story viewer.
- Ordinary post detail and comments.
- Direct messages and conversations.
- Profiles.
- Normal account navigation.

### 5.3 YouTube recognition profile

Identify and test these separately:

**Bottom navigation**
- Home.
- Shorts.
- Subscriptions.
- You/Library.

Suppress only the Shorts destination.

**Home and feed shelves**
- Detect the Shorts shelf/container, not an entire Home section.
- Remove/suppress the shelf while preserving surrounding normal-video cards.
- Re-evaluate after feed refresh and scroll.

**Shorts player**
- Recognize the vertical Shorts viewing state from multiple signals, including its control/navigation structure and screen context.
- Prevent the Shorts surface from remaining usable.
- Do not accidentally block ordinary vertical videos or ordinary video playback.

**Search and subscriptions**
- Preserve the search field and ordinary search results.
- Filter only results confidently identified as Shorts.
- Preserve ordinary videos, channel pages, playlists, history and subscription navigation.
- Do not hide a whole search results page because one Short appears in it.

### 5.4 Version and locale profiles

Keep selectors in versioned data/configuration where practical instead of scattering hard-coded strings across the service.

For every supported app version, record:
- App package and version.
- Known resource IDs and labels.
- Expected hierarchy signature.
- Target bounds/relative geometry where relevant.
- Positive examples and negative examples.
- Tested Android version, display density, orientation and locale.
- Test result and confidence threshold.

Never assume Instagram and YouTube keep stable internal resource IDs. Treat every app update as a compatibility event.

---

## 6. Implementation phases and exit criteria

Do not attempt every surface at once. Each phase must produce a testable APK and a clear pass/fail report before the next phase begins.

### Phase 0 — Repository and baseline audit

Tasks:
1. Inspect the Android project structure and current branch.
2. Identify the app entry point, manifest, Gradle configuration, existing AccessibilityService, settings and build workflow.
3. Record the current app package, min/target SDK and supported Android versions.
4. Identify existing code that already detects foreground apps or tracks Instagram/YouTube usage.
5. Preserve existing functionality; do not rewrite unrelated UI.
6. Create a baseline build and record current test results.

Exit criteria:
- Project builds before filtering changes.
- Existing behaviour and known bugs are documented.
- No unrelated screens are changed.

### Phase 1 — Reliable AccessibilityService foundation

Tasks:
1. Implement or stabilize the service lifecycle.
2. Declare only required event types, metadata and target packages.
3. Verify that the service starts, reconnects and stops correctly.
4. Detect Instagram and YouTube foreground transitions.
5. Retrieve fresh active-window trees safely.
6. Add event debouncing and bounded traversal.
7. Clear all state and overlays when leaving target apps.
8. Add local diagnostic counters without collecting screen content.

Exit criteria:
- Service reliably detects both apps on the physical test device.
- No repeated event loop, crash, ANR or obvious battery drain.
- No overlays appear yet.
- Other apps are unaffected.

### Phase 2 — Recognition-only prototype

Tasks:
1. Build the node snapshot reader.
2. Capture structural signatures for Instagram Home, Explore/Search, Reels, DMs, Stories and profile.
3. Capture structural signatures for YouTube Home, Shorts, Search, Subscriptions and ordinary video player.
4. Add confidence scoring and negative examples.
5. Log only rule IDs, node counts, confidence and app version — not screen text or private content.
6. Test after scrolling, tab navigation, loading, refresh and returning from another app.

Exit criteria:
- The engine can distinguish target screens from allowed screens on the test device.
- False-positive rate is low enough to proceed.
- Unknown screens safely produce no suppression.
- A written recognition matrix exists for each app.

### Phase 3 — Instagram navigation suppression

Tasks:
1. Suppress the Reels bottom-navigation destination.
2. Suppress the Explore/Search bottom-navigation destination.
3. Ensure Home, Messages and Profile remain independently tappable.
4. Detect Explore/Search when reached through a secondary route and suppress that destination screen.
5. Verify overlays do not cover the status bar, Stories row, feed controls or neighbouring tabs.
6. Test light/dark themes, orientation and different screen sizes.

Exit criteria:
- Instagram opens normally to Home.
- Reels and Explore/Search destinations are not usable/visible.
- Home, Stories, DMs and profiles work normally.
- No warning or replacement page is shown.
- No stale overlay remains after navigation.

### Phase 4 — Instagram Home-feed Reels suppression

Tasks:
1. Collect examples of ordinary posts, ordinary video posts, sponsored posts and Reel feed items.
2. Build a conservative Reel classifier.
3. Identify the full target card/container.
4. Prototype the least intrusive suppression technique.
5. Verify normal feed scrolling and post interaction around suppressed items.
6. Test that Stories, ordinary videos, likes, comments and DMs are not affected.

Exit criteria:
- Reels are suppressed in the Home feed.
- Ordinary photo and video posts remain visible and usable.
- No broad feed masking, accidental post suppression or broken scrolling.
- If the current Instagram build cannot be filtered cleanly, document the exact failure and keep the rule disabled rather than damaging the feed.

### Phase 5 — YouTube Shorts suppression

Tasks:
1. Suppress the Shorts bottom-navigation destination.
2. Suppress Shorts shelves on Home and other recognized surfaces.
3. Recognize and suppress the Shorts player/feed.
4. Filter Shorts cards from search results without hiding normal results.
5. Preserve Subscriptions, channels, playlists, History and ordinary playback.
6. Verify that ordinary portrait videos are not misclassified.

Exit criteria:
- YouTube opens normally.
- No Shorts tab, shelf or usable Shorts feed remains in tested surfaces.
- Normal video search, playback, subscriptions and channel navigation work.
- No ordinary video is hidden by the Shorts classifier.

### Phase 6 — Reliability, performance and compatibility

Tasks:
1. Test cold start, warm start, app switching and service reconnection.
2. Test app process death and service process recreation.
3. Test Android dark/light mode, font scaling, display density and orientation.
4. Test at least two available Instagram/YouTube app versions when feasible.
5. Test the user's Samsung Android device as the primary physical device.
6. Measure event processing time, CPU activity and battery impact.
7. Verify no overlay remains after crashes, service disablement or app updates.
8. Add a safe compatibility switch: disable a broken rule profile until updated.

Exit criteria:
- No persistent overlays.
- No meaningful impact on normal app responsiveness.
- No crashes or ANRs in the regression test.
- All enabled rules pass the preservation tests.

### Phase 7 — Privacy, Play policy and release readiness

Tasks:
1. Explain the AccessibilityService purpose in the app before opening Android Settings.
2. State exactly what the service can inspect and what it does with that information.
3. Obtain affirmative user consent.
4. Process the minimum information locally and discard snapshots after classification.
5. Do not store or transmit screen text, DMs, passwords, screenshots or browsing history.
6. Complete the relevant Play Console Accessibility declaration and policy review.
7. Do not set `isAccessibilityTool=true` unless the app genuinely qualifies as a disability-support accessibility tool.
8. Verify all listing and in-app disclosures match the real implementation.
9. Test service disablement and user control.

Exit criteria:
- Privacy and disclosure review is complete.
- Play Console declaration requirements are understood and met.
- No misleading accessibility-tool designation.
- Release build passes all functional and policy checks.

---

## 7. Test matrix

Every rule must have both positive and negative tests.

| App | Target case | Expected result |
|---|---|---|
| Instagram | Launch app | Opens original app on Home |
| Instagram | Reels bottom tab | Hidden/suppressed |
| Instagram | Explore/Search tab | Hidden/suppressed |
| Instagram | Reel in Home feed | Suppressed |
| Instagram | Ordinary photo post | Visible and usable |
| Instagram | Ordinary video post | Visible and usable |
| Instagram | Stories row and viewer | Works |
| Instagram | Direct messages | Works |
| Instagram | Profile | Works |
| Instagram | Message search | Works |
| YouTube | Launch app | Opens original app |
| YouTube | Shorts bottom tab | Hidden/suppressed |
| YouTube | Shorts shelf | Suppressed |
| YouTube | Shorts player/feed | Suppressed |
| YouTube | Short in search results | Filtered when confidently identified |
| YouTube | Normal search | Works |
| YouTube | Ordinary video result | Visible and playable |
| YouTube | Subscriptions | Works |
| YouTube | Channel page | Works |
| YouTube | Playlist / History | Works |
| Both | Leave app | All Hide Features overlays cleared |
| Both | Unknown/new UI state | No unsafe suppression |
| Both | App update changes UI | Broken rule profile fails safely |

Also test:
- English and at least one additional device locale.
- Light and dark mode.
- Portrait and landscape.
- Different font scales and display densities.
- Slow network/loading transitions.
- Rapid tab changes and repeated scrolling.
- Accessibility service manually disabled and re-enabled.

---

## 8. Risks and engineering controls

| Risk | Control |
|---|---|
| Instagram/YouTube changes UI | Versioned rule profiles and regression tests |
| Text labels vary by language | Combine IDs, descriptions, hierarchy and geometry |
| A normal video is mistaken for a Reel/Short | Multi-signal classifier; video shape/duration alone is insufficient |
| Overlay covers allowed controls | Narrow bounds, hit-area tests and immediate cleanup |
| Stale AccessibilityNodeInfo | Reacquire current nodes after UI changes |
| Excessive event processing | Package filtering, debounce and bounded traversal |
| Samsung background restrictions stop service | Test lifecycle and provide transparent setup guidance if needed |
| Accessibility permission concern | Clear disclosure, affirmative consent and local-only processing |
| Google Play policy rejection | Review current policy and declaration before release |
| Social app update breaks filters | Fail open; disable only the affected rule profile |
| Layout gap remains after covering a tab/card | Prototype alternatives and explicitly measure visual quality; never claim structural deletion |

### Key technical truth

A third-party AccessibilityService cannot directly edit another app's private layout tree. A visual mask can make a control disappear to the user, but it may not cause the underlying layout to reflow. The prototype must prove the quality of each target surface. Do not promise that every surface can be structurally removed before testing it on the real apps.

---

## 9. Repository and code organization proposal

Adapt these paths to the actual Android project after the baseline audit; do not create duplicate modules if equivalent code already exists.

```text
app/src/main/
  AndroidManifest.xml
  java/.../
    accessibility/
      HideFeaturesAccessibilityService.kt
      AccessibilityEventRouter.kt
      ActiveWindowSnapshotReader.kt
    recognition/
      ScreenState.kt
      NodeSnapshot.kt
      RecognitionResult.kt
      ConfidenceScorer.kt
    rules/
      FeatureRule.kt
      RuleEngine.kt
      InstagramRuleProfile.kt
      YouTubeRuleProfile.kt
    overlay/
      AccessibilityOverlayController.kt
      OverlayTarget.kt
    diagnostics/
      LocalDiagnosticRecorder.kt
    settings/
      FeaturePreferences.kt
```

Suggested tests:
- Unit tests for rule evaluation and confidence thresholds.
- Snapshot-based tests for known accessibility hierarchies.
- Negative tests proving allowed screens do not match blocked rules.
- Instrumented tests for service lifecycle and overlay cleanup.
- Physical-device regression tests for actual Instagram and YouTube.

---

## 10. Definition of done

Hide Features is not complete merely because the service detects Instagram or YouTube, or because a warning appears after a tap.

The first release of native filtering is complete only when:

1. The user launches the original Instagram and YouTube apps directly.
2. Instagram's Reels destination and feed Reels are suppressed.
3. Instagram's Explore/Search destination is suppressed.
4. YouTube's Shorts destination, shelves and Shorts feed are suppressed.
5. Normal Instagram posts, Stories, DMs and profiles still work.
6. Normal YouTube videos, search, subscriptions, channels, playlists and history still work.
7. No browser, redirect, replacement UI or warning page is used.
8. No unrelated screen is hidden.
9. All overlays clean up correctly.
10. The tested build, app versions, device and known limitations are documented.

**Build order:** service foundation → recognition-only engine → Instagram navigation → Instagram feed → YouTube Shorts → regression and release compliance.

Do not start by building all filters at once. First prove reliable detection and safe cleanup; then implement one visible surface at a time.

---

## 11. Source references

1. SocialLite — Android native-app filtering overview: https://sociallite.app/for-android/
2. SocialLite — FAQ, Android Accessibility behaviour and native-app distinction: https://sociallite.app/faq/
3. SocialLite — feature-control matrix for Instagram and YouTube: https://sociallite.app/parents/platforms/
4. SocialLite — Google Play listing: https://play.google.com/store/apps/details?id=com.sociallite.android
5. SocialLite — Instagram guide (describes an optimized view; not proof of the native Android implementation): https://sociallite.app/how-to-remove-reels-from-instagram/
6. SocialLite — YouTube Shorts guide (describes a focused view; not proof of the native Android implementation): https://sociallite.app/block-youtube-shorts/
7. Android Developers — AccessibilityService API: https://developer.android.com/reference/android/accessibilityservice/AccessibilityService
8. Android Developers — AccessibilityNodeInfo API: https://developer.android.com/reference/android/view/accessibility/AccessibilityNodeInfo
9. Android Developers — AccessibilityEvent API: https://developer.android.com/reference/android/view/accessibility/AccessibilityEvent
10. Android Developers — AccessibilityServiceInfo API: https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo
11. Google Play — Accessibility API and sensitive-data policy: https://support.google.com/googleplay/android-developer/answer/16558241?hl=en-IN
12. Google Play — Use of the AccessibilityService API: https://support.google.com/googleplay/android-developer/answer/10964491

---

**Next engineering action:** Audit the Android project in this repository, compare its current implementation with this architecture, and begin Phase 0 without changing unrelated UI.


---

## Implementation sequencing update — 2026-12-03

The repository audit found that the original Phase 1 delivery was a native Android shell only; it did not yet contain the AccessibilityService lifecycle described in the initial phase table. To avoid claiming that service lifecycle validation had already happened, implementation has been sequenced as follows:

- **Delivered Phase 1:** native Android project foundation, reproducible CI APK build, and physical-device installation/launch verification.
- **Current Phase 2:** opt-in, package-scoped AccessibilityService observer plus recognition-only prototype for candidate Instagram Reels/Explore and YouTube Shorts navigation controls. No filtering actions or overlays are active.
- **Phase 2 exit remains pending:** automated unit tests/build and physical-device hierarchy validation must pass before moving to any suppression implementation.

The original technical architecture and later feature phases remain the design target. The phase labels above supersede the earlier assumption that the service foundation was already part of the delivered Phase 1.


## 2026-12-03 update — Instagram content-surface reconnaissance

The navigation-only prototype is not equivalent to the target product experience. A new reconnaissance step records a bounded, local-only structural signature of resource IDs, class names, hierarchy depth, click/scroll flags and bounds, plus coarse label categories. It does not persist raw visible text or private content. The signature is used to identify Instagram Home-feed Reel containers and the active Explore surface on the actual test device before any broader overlay is enabled. See docs/PHASE_4_INSTAGRAM_SURFACE_RECOGNITION.md.
