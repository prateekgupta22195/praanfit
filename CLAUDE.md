# praanfit

Monorepo for the PraanFit app (package `com.pg.praanfit`) and its supporting assets.

---

## Product Specification

> This section is platform-agnostic. Use it as the canonical spec when building PraanFit for any new platform.

### Purpose

PraanFit is a fitness companion app that helps users maintain healthy habits throughout their day and track their physical activity. It combines health reminders, a GPS running tracker, workout videos, and curated workout playlists in a single app.

### Core Principles

- **Health-first** — nudge users toward healthy habits (hydration, eye rest, stretching, walking) with smart reminders.
- **Active lifestyle** — provide tools for running tracking with GPS and step counting.
- **Content-rich** — offer workout videos and curated playlists to motivate exercise.
- **Privacy-conscious** — minimize data collection; local storage where possible.
- **Cross-platform** — Android, iOS, and web landing page from a single monorepo.

### Target Users

Fitness-conscious users who want a single app to manage their daily health habits, track runs, discover workout content, and play exercise music. Suitable for beginners and intermediate fitness enthusiasts.

---

### Screens & Flows

#### 1. Onboarding (first launch only)
Three steps:
1. Select gender (male/female)
2. Enter weight (kg)
3. Set sleep time (bedtime and wake-up, default 23:00–07:00); no reminders show during it

After completion, move to the main app. Preferences stored locally.

#### 2. Home Screen (Health Reminders)
Displays 4 health reminder cards:
- **Stay Hydrated** — water intake reminders (default: every 2 hours)
- **Look Far** — eye rest reminders (default: every 30 minutes)
- **Stretch Hard** — stretching reminders (default: twice daily)
- **Walk Around** — walking reminders (default: twice daily)

Each card shows an icon, title, description, interval, and an on/off toggle.

Each card also has a "Full screen" option (off by default): the reminder opens over the lock
screen like an alarm, with Done and Snooze 10 min. On Android it rings for 30 seconds, and shows as a
notification if the phone is in use or the permission is missing. On iOS it is a system alarm
(AlarmKit, iOS 26+ only); older iPhones don't show the option.

The sleep time is shown above the cards and can be changed there.

#### 3. Videos Screen
Displays a scrollable list of workout videos with thumbnails, titles, and channel names.

#### 4. Running Screen
- Full-screen Google Maps view
- Start/Stop FAB button
- Real-time stats card when running (time, steps, distance)
- Route polyline drawn on map
- History button to view past runs

#### 5. Running History
- List of completed runs with date, duration, steps, and distance.

#### 6. Playlist Screen
- List of curated workout playlists with track counts.
- Play button to open in Spotify.

---

### Features

| Feature | Description |
|---|---|
| **Health Reminders** | 4 configurable periodic reminders via WorkManager (Android) / UNNotification (iOS) |
| **Running Tracker** | GPS + step counter + Google Maps polyline. Foreground service for background tracking |
| **Workout Videos** | Curated video list (YouTube API integration planned) |
| **Workout Playlists** | Curated playlists (Spotify API integration planned) |
| **Running History** | Room/CoreData persisted run records with stats |
| **Dark Mode** | Follows system preference. Material You dynamic colors on Android 12+ |
| **Onboarding** | One-time gender/weight/sleep time collection |

---

### Navigation Structure

```
Onboarding (first launch)
└── Main App (TabBar / BottomNav)
    ├── Home (Health Reminders)
    ├── Videos (Workout Videos)
    ├── Running
    │   └── Running History
    └── Playlist (Workout Playlists)
```

---

## Subdirectories

> This is a **true monorepo**: Android, iOS, and web sources all live here as
> regular tracked files. No git submodules.

### `praanfit-android/`
Android app built with Kotlin + Jetpack Compose + Material 3. Modernized stack:
- **UI**: Jetpack Compose + Material 3 + Navigation Compose
- **DI**: Hilt
- **DB**: Room (KSP)
- **Preferences**: DataStore
- **Async**: Kotlin Coroutines + Flow
- **Build**: AGP 8.7.3, Kotlin 2.1.0, KSP, compileSdk 36, minSdk 24, targetSdk 36
- `app/src/main/java/com/pg/praanfit/` — all Kotlin source code
- `app/build.gradle` — version code/name live here; bump both when releasing
- Current version: `1.0.0` (versionCode 1)

### `praanfit-ios/`
iOS app (SwiftUI, Xcode project). Minimum deployment: iOS 17.
- `praanfit-ios/` — Swift source files (`Core/` pure logic, `Services/`, `Spotify/`, `Features/`)
- `praanfit-iosTests/` — unit tests for `Core/`
- `praanfit-ios.xcodeproj/` — Xcode project; both folders are synced, so new files need no project edit
- `Info.plist` — permission texts and URL scheme
- Reminders are daily repeating notifications (iOS allows 64 pending), not countdowns as on Android.
- Maps are Apple Maps; runs are stored with SwiftData; Spotify uses `spotify/ios-sdk`.
- `.github/workflows/ios-ci.yml` — simulator build and tests on PRs touching iOS
- Bundle ID: `com.pg.praanfit`, Development Team: `59QB947L58`
- Built/published via Codemagic (`codemagic.yaml`) on macOS runners.

### `praanfit-backend/`
Spring Boot 3.4 + Kotlin 2.1 backend API server. Fetches workout videos and playlists
from the YouTube Data API v3, stores them in PostgreSQL, and serves them to the mobile apps.
- **Stack**: Spring Boot 3.4.1, Kotlin 2.1.0, JPA/Hibernate, PostgreSQL, Retrofit (YouTube API)
- **Endpoints**:
  - `GET /videos/all` — all videos
  - `GET /videos?page=&size=` — paginated videos (sorted by publishedAt desc)
  - `GET /playlists/all` — all playlists (lite projection)
  - `GET /playlists?id=` — single playlist with videos
- **Cron**: Fetches latest videos from configured YouTube channels every 24h; playlists on startup.
- **Config**: `application.yml` reads from env vars: `DATABASE_URL`, `DATABASE_USERNAME`,
  `DATABASE_PASSWORD`, `YOUTUBE_API_KEY`, `YOUTUBE_CHANNEL_ID`, `YOUTUBE_PLAYLIST_IDS`.
- Run with `./gradlew bootRun` (requires PostgreSQL running locally with `db_praanfit` database).
- Current version: `0.0.1-SNAPSHOT`

### `praanfit-web-preview/`
**Next.js 15 (App Router) + React 19 + TypeScript** landing page / app preview site.
- `app/page.tsx`, `app/layout.tsx` — main page + layout
- Routes: `contact/`, `privacy/`, `terms/`
- SEO: `app/sitemap.ts`, `app/robots.ts`
- Run with `npm run dev`; build with `npm run build`

### `fastlane/`
Fastlane automation for Android Play Store uploads.
- `Appfile` — package name and Google Play JSON key path
- `Fastfile` — `sync_metadata`, `upload_metadata`, `deploy_internal`, `promote_to_production`

### `metadata/`
Single source of truth for store listing content.
- `descriptions/en-US/` — canonical: `title.txt`, `short.txt`, `full.txt`
- `assets/screenshots/` — platform-specific screenshots
- `brand/` — brand color palette
- `legal/` — privacy policy, terms

### `deploy/`
Docker Compose deployment for the backend on the production VPS.
- `docker-compose.yml` — praanfit-backend + PostgreSQL containers with health checks and resource limits
- `.env.example` — template for secrets (copy to `.env` on the server)
- `server-setup.sh` — one-time server bootstrap: installs Docker, creates dirs, issues SSL certs

### `.github/workflows/`
- `android-ci.yml` — debug build + lint on PRs touching the Android app
- `web-deploy.yml` — rsync static Next.js build + nginx config to the VPS on push to main
- `backend-deploy.yml` — rsync backend source, docker compose build + restart on the VPS on push to main

### `codemagic.yaml`
iOS CI/CD pipeline — builds, signs, and uploads to TestFlight.

### `Gemfile`
Ruby gem dependencies for Fastlane. Run `bundle install` before using any Fastlane lanes.

---

## Deployment Architecture

The VPS runs both freememory.app and praanfit.app, fully isolated:

```
┌─── VPS ──────────────────────────────────────────────┐
│                                                      │
│  nginx (host)                                        │
│  ├── freememory.app → /var/www/freememory  (static)  │
│  ├── praanfit.app    → /var/www/praanfit    (static) │
│  └── api.praanfit.app → proxy_pass :8080   (Docker)  │
│                                                      │
│  Docker Compose (/opt/praanfit/deploy/)              │
│  ├── praanfit-backend  (Spring Boot, port 8080)      │
│  └── praanfit-db       (PostgreSQL, internal only)   │
│                                                      │
└──────────────────────────────────────────────────────┘
```

**Isolation guarantees:**
- Static sites can't crash — they're just files served by nginx.
- Each nginx server block is independent — one site's failure doesn't affect others.
- Backend runs in Docker with `restart: unless-stopped` and resource limits (768M RAM, 1 CPU).
- PostgreSQL runs in its own container with a persistent volume.
- Backend crash → nginx returns 503 JSON on api.praanfit.app; freememory.app and praanfit.app unaffected.
