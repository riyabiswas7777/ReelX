# Copy-Paste Prompt — `imayx.in` Rewarded Watch-Time Backend + ReelX App Integration

Use the prompt below when building the **`imayx.in`** backend & integrating watch-time unlocking into **ReelX**:

---

```text
Build a production-ready backend + Android client integration for imayx.in to manage ad-unlocked watch time for the ReelX Android app ("Just Scroll.").

### Business Rules (Server-Controlled)
1. **New User Free Trial:**
   - Every new device/install ID gets **1 hour (60 min) of free watch time** on first registration.
   - The free-trial duration MUST be configurable from the `imayx.in` Admin Dashboard (e.g., 30 min, 1 hr, 2 hr, etc.) without rebuilding the APK.
2. **Backend-Selected Ad Unlock Hours:**
   - After the free watch time expires, the app locks the video viewer behind a clean AMOLED "Watch an Ad to Unlock" screen.
   - The admin selects from the `imayx.in` backend panel **how many hours/minutes each verified ad watch grants** (e.g., 1 ad = 1 hr / 2 hrs / 4 hrs / 24 hrs) and which ad provider/campaign URL or SDK unit ID to show.
3. **Server-Side Ad Verification (Anti-Tamper):**
   - Never trust the client clock or client-side "ad finished" booleans.
   - Issue a single-use `ad_session_id` (UUID + nonce + expiration) from `POST /api/v1/ads/start`.
   - When the user finishes the ad, verify completion server-side via:
     - Ad-network S2S (Server-to-Server) reward callback with HMAC signature verification, OR
     - Short-lived signed completion token + minimum elapsed watch duration check.
   - Atomically credit `expires_at = max(now, current_expires_at) + reward_minutes` in PostgreSQL/SQLite.
4. **Notification on Verified Ad Watch:**
   - Send an **FCM Push Notification** (and optional WebSocket/poll status update) to the user's device AND show an **in-app confirmation notification/banner**:
     - Title: `Watch Time Unlocked`
     - Body: `You watched the ad — +<X> hour(s) added until <local time>.`
   - Also expose an Admin notification log / event feed on `imayx.in` showing: device hash (privacy-safe), ad session ID, reward granted, timestamp, and verified status.

### Required Backend Endpoints (`https://imayx.in/api/v1`)
- `POST /device/register` — registers anonymous device fingerprint hash (no personal account required), creates trial balance from `settings.free_trial_minutes`, returns signed JWT + `{ remaining_seconds, expires_at, reward_minutes_per_ad, ad_config }`.
- `GET /watch/status` — returns server timestamp, `remaining_seconds`, `expires_at`, `is_locked`, `reward_minutes_per_ad`, active ad config.
- `POST /ads/start` — creates single-use `ad_session_id`, returns ad unit/session payload.
- `POST /ads/callback` — S2S signed callback from ad network confirming full view (idempotent by `ad_session_id`), credits time, triggers FCM notification + app status update.
- `GET /admin/settings` & `PUT /admin/settings` (admin auth required) — edit `free_trial_minutes`, `reward_minutes_per_ad`, `max_ads_per_day`, `ad_enabled`, active ad unit/URL.
- `GET /admin/events` (admin auth required) — audit log of verified ad completions & active watch unlocks.

### Database Schema (PostgreSQL / MySQL)
- `settings`: `id`, `free_trial_minutes` (default `60`), `reward_minutes_per_ad` (default `60`), `ad_enabled`, `ad_provider_config_json`, `updated_at`
- `devices`: `id`, `device_hash` (SHA-256 salted, unique), `fcm_token`, `trial_granted`, `watch_expires_at`, `created_at`, `last_seen_at`
- `ad_sessions`: `id`, `device_id`, `nonce`, `reward_minutes`, `status` (`pending`|`verified`|`expired`|`rejected`), `started_at`, `verified_at`, `provider_tx_id` (unique)

### Android App Integration (ReelX)
- Add `WatchTimeManager.kt` using `HttpURLConnection` / Retrofit (HTTPS-only) calling `https://imayx.in/api/v1`.
- Sync remaining time periodically (every 60s + on `onResume`); compute countdown smoothly from server `expires_at - server_now_offset`.
- When `remaining_seconds <= 0`, pause all WebView videos and show a minimal AMOLED lock screen displaying the backend's `reward_minutes_per_ad` label ("Watch 1 ad to unlock X hr").
- On `FirebaseMessagingService.onMessageReceived` (or immediate poll after ad closes), display a native Android notification + Toast confirming the ad watch was verified and resume playback immediately.
- Handle offline grace briefly if the user already has valid server-signed time left (short-lived signed lease token), without ever allowing indefinite local clock spoofing.
- Comply with all privacy rules: no personal profile/login required, store only anonymous salted device ID + JWT securely via `EncryptedSharedPreferences`.
```
