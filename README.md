<p align="center">
  <img src="docs/reelx-logo.png" alt="ReelX Logo" width="140" />
</p>

# ReelX — Just Scroll.

A minimal, AMOLED-friendly, content-only Android video viewer built in **Kotlin + Material 3 + Android WebView** (`com.imayx.reelx`, v2.1).

- **20 video sources** accessible via the clean **left-side 3-dot/line provider menu** (unobstructed full-screen center).
- **Auto-muted playback** with native Mute/Unmute icon, **direct MP4/WebM Download** button, **ad-network/cosmetic filter**, **full-screen AMOLED app loading overlay**, and optional `Tik.Porn` promo signup card skipped.
- See [docs/IMAYX_ADS_BACKEND_PROMPT.md](docs/IMAYX_ADS_BACKEND_PROMPT.md) for the `imayx.in` backend ad-gated watch-time prompt.

ReelX loads original video/reel feeds directly inside Android WebView from:
- **Tik.Porn** — `https://tik.porn/`
- **XXXFollow** — `https://www.xxxfollow.com/`

No accounts, no uploads, no creator tools, no custom likes/comments/messaging, no fake feeds, and no video extraction.

---

## Architecture

| File | Responsibility |
| --- | --- |
| `MainActivity.kt` | Edge-to-edge AMOLED immersive host, floating source switcher pill, hardware media volume routing, fullscreen HTML5 video container, offline/error overlays, Controls bottom sheet, privacy dialog, lifecycle management. |
| `WebViewManager.kt` | Caches independent WebView instances per source and privacy mode; configures HTTPS-only, Safe Browsing, disabled file/universal access, no unrestricted `@JavascriptInterface`, renderer crash recovery (`onRenderProcessGone`), and per-profile cookie isolation via AndroidX `ProfileStore` (when supported). |
| `WebsiteManager.kt` | Selects site adapters, enforces HTTPS navigation allowlists, injects/removes Clean Mode CSS/JS, and performs non-invasive layout/feed health checks. |
| `VideoPlaybackManager.kt` | Uses `IntersectionObserver` + `MutationObserver` to auto-play the single most-visible `<video>`, pause off-screen/sibling videos, preserve `currentTime` in memory across scroll/tab switches, and respect user-initiated pauses. |
| `SourceManager.kt` | Manages `TIK_PORN` and `XXX_FOLLOW` definitions, active source switching, and persistence via `SettingsManager`. |
| `SettingsManager.kt` | Local-only `SharedPreferences` (`reelx_prefs`) for Clean Mode, Private Browsing, last selected source, and privacy notice state. |
| `PrivacyManager.kt` | Clears history/cache/form data/WebStorage and cookies (including named WebView profiles when supported), handles Private Browsing teardown, and provides the Privacy Policy text. |
| `adapters/WebsiteAdapter.kt` | Shared adapter interface and safe CSS/JS injection builder (never forces display overrides on age gates, consent dialogs, or modals). |
| `adapters/TikPornAdapter.kt` | Dedicated selectors for `https://tik.porn/`. |
| `adapters/XXXFollowAdapter.kt` | Dedicated selectors for `https://www.xxxfollow.com/`. |

---

## Real-World Website Notes & Limitations

Inspected against live public HTTP headers and markup (no anti-bot bypass):

1. **`https://tik.porn/`**
   - Returns `X-Frame-Options: SAMEORIGIN`, so cross-origin `<iframe>` embedding is disallowed; ReelX loads it directly as a top-level page inside Android WebView.
   - Uses hashed CSS-modules classes (`-5kXAG_header`, `JlqO6q_footer`, `TrEHZW_footer`, `tMG-6W_menuWrapper`, `lXbNoq_sidebar`, `KPkzdq_comment_container`). `TikPornAdapter` pairs observed classes with substring attribute selectors to tolerate minor hash updates while preserving `.swiper`, `[class*="_player"]`, `video`, `.seekBarContainerTarget`, dialogs, age/consent/login prompts, and `.Toastify`.
2. **`https://www.xxxfollow.com/`**
   - Uses `horizontal-menu-module__` and `index-module__` CSS-module classes.
   - `XXXFollowAdapter` hides only non-essential navigation/header/promo/tab chrome and explicitly preserves `index-module__ageVerif`, `index-module__ageFilter`, `index-module__loggedOutBtn`, `index-module__swipeWrap`, `index-module__video`, `index-module__noSoundBtn`, and `index-module__btnMenuVolumeWrap`.
3. **WebView Multi-Profile Support**
   - Full cookie/storage isolation between `Tik.Porn`, `XXXFollow`, and **Private Browsing** requires WebView `MULTI_PROFILE` support (Chromium WebView 118+ via `androidx.webkit:webkit:1.12.1`). On older WebViews, ReelX gracefully falls back to `CookieManager`, disables caching/form saving, and clears session cookies when exiting Private Browsing.
4. **CSS-Module Churn & Autoplay**
   - Because both sites use hashed CSS-module builds, future site redesigns may temporarily change class names; disabling **Clean Mode** in **Controls** immediately restores the full original interface.
   - Autoplay with audio is subject to Android WebView / website autoplay policies; hardware volume controls always target `STREAM_MUSIC`, and the original site's mute/play controls remain intact.
5. **No Next-Video API / No Extraction**
   - ReelX never fabricates a feed API or extracts/downloads video stream URLs; vertical scrolling uses each website's native Swiper/scroll feed directly.

---

## Project Configuration

- **Package name:** `com.imayx.reelx`
- **App name:** `ReelX` (`Just Scroll.`)
- **Version:** `1.0` (`versionCode = 1`)
- **minSdk:** `24`
- **compileSdk / targetSdk:** `35`
- **AGP / Kotlin / Gradle:** `8.7.3` / `2.0.21` / `8.9`
- **UI:** Native Material 3 (AMOLED `#000000`), ViewBinding

---

## Build Instructions

### Option 1: Android Studio (Recommended)
1. Install **Android Studio Ladybug (2024.2.1+)** or newer with **Android SDK Platform 35** and **JDK 17**.
2. Open the `ReelX` directory.
3. Let Gradle sync (`gradle-8.9-bin.zip` configured in `gradle/wrapper/gradle-wrapper.properties`).
4. Connect an Android device (API 24+) or start an emulator.
5. Click **Run** (`app`), or build an APK via **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

### Option 2: Gradle CLI
If using the command line (generate wrapper script once with Gradle installed, or invoke `gradle` directly):

```bash
gradle wrapper --gradle-version 8.9
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

For a signed release build, configure a signing keystore in `app/build.gradle.kts` (do not commit keystores) and run:

```bash
./gradlew assembleRelease
```

### Option 3: AIDE / AndroidIDE
- **AndroidIDE** (recommended on-device IDE) supports AGP 8.x, Kotlin DSL (`build.gradle.kts`), Material 3, and AndroidX out of the box — open the `ReelX` folder directly.
- Classic legacy **AIDE** has limited Kotlin DSL / AGP 8.x / Material 3 support; if compiling in legacy AIDE, port `build.gradle.kts` to Groovy `build.gradle` with older compatible AGP/support versions.

---

## Privacy

See [PRIVACY_POLICY.md](PRIVACY_POLICY.md).
