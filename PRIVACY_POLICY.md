# ReelX Privacy Policy

**Effective Date:** December 31, 2026  
**Application:** ReelX (`com.imayx.reelx`) — *"Just Scroll."*

ReelX is a third-party, content-only video viewer for Android.

## 1. Data ReelX Does Not Collect
- No accounts, registration, user profiles, or creator tools.
- No video uploads, likes, comments, or messaging.
- No analytics, advertising SDKs, telemetry, or tracking identifiers.
- No extraction, caching for redistribution, or uploading of third-party video files.

## 2. Third-Party Websites
ReelX loads original content directly inside Android WebView from:
- `https://tik.porn/`
- `https://www.xxxfollow.com/`

These websites operate independently and may set cookies, require age verification, require login, or apply their own privacy policies and terms. ReelX does not bypass age verification, consent dialogs, security warnings, or anti-bot protections.

## 3. On-Device Storage
- Local preferences (Clean Mode, Private Browsing toggle, last selected source, and privacy notice acknowledgement) are stored exclusively on-device in `SharedPreferences` (`reelx_prefs`).
- Cloud backup and device transfer are disabled (`android:allowBackup="false"`, `data_extraction_rules.xml`).

## 4. User Controls
Open **Controls** inside ReelX at any time to:
- Toggle **Clean Mode**
- Toggle **Private Browsing** (uses an isolated ephemeral AndroidX WebKit multi-profile when supported by the device's WebView; otherwise disables cache/form saving and clears session cookies on toggle/exit)
- **Clear browsing history** (history, cache, form data, WebStorage)
- **Clear website cookies** (across default and per-source WebView profiles)

## 5. Security
- HTTPS-only (`cleartextTrafficPermitted="false"`, `MIXED_CONTENT_NEVER_ALLOW`).
- Safe Browsing enabled on API 26+.
- `allowFileAccess`, `allowContentAccess`, `allowFileAccessFromFileURLs`, and `allowUniversalAccessFromFileURLs` disabled.
- No unrestricted `@JavascriptInterface` bridge exposed to third-party pages.
- SSL/TLS certificate errors are strictly canceled and never bypassed.
