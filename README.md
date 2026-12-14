# PraanFit

Your personal fitness companion. Health reminders, running tracker, workout videos, and curated playlists — all in one app.

## Structure

This is a monorepo containing all platforms:

| Directory | Platform | Stack |
|---|---|---|
| `praanfit-android/` | Android | Kotlin + Jetpack Compose + Material 3 + Hilt |
| `praanfit-ios/` | iOS | SwiftUI + Swift |
| `praanfit-backend/` | Backend API | Spring Boot 3.4 + Kotlin 2.1 + PostgreSQL |
| `praanfit-web-preview/` | Web | Next.js 15 + React 19 + TypeScript |

## Getting Started

### Android
```bash
cd praanfit-android
./gradlew assembleDebug
```
Open `praanfit-android/` in Android Studio.

### iOS
Open `praanfit-ios/praanfit-ios.xcodeproj` in Xcode. Requires Xcode 15.4+ and iOS 17.

### Backend
```bash
cd praanfit-backend
# Create PostgreSQL database: db_praanfit
# Set env vars: YOUTUBE_API_KEY, DATABASE_PASSWORD
./gradlew bootRun
```

### Web
```bash
cd praanfit-web-preview
npm install
npm run dev
```

## Deployment

The VPS runs both freememory.app and praanfit.app, fully isolated:

- **praanfit.app** — static Next.js site at `/var/www/praanfit`, served by nginx
- **api.praanfit.app** — Spring Boot backend in Docker, reverse-proxied by nginx
- **freememory.app** — untouched, independent nginx server block

### First-time server setup

```bash
# On the VPS:
cd /path/to/praanfit
bash deploy/server-setup.sh
```

This installs Docker, creates directories, issues SSL certs, and deploys the nginx config.

### Manual backend deploy

```bash
# On the VPS:
cd /opt/praanfit/deploy
# Edit .env with real credentials first
docker compose up -d
docker compose logs -f praanfit-backend
```

### GitHub Actions (automatic)

Pushes to `main` auto-deploy:
- `praanfit-web-preview/**` changes → rsync static site + reload nginx
- `praanfit-backend/**` changes → docker compose build + restart on server

### Required GitHub repo secrets

| Secret | Description |
|---|---|
| `WEB_DEPLOY_SSH_KEY` | SSH private key authorized on the server |
| `WEB_DEPLOY_HOST` | Server hostname/IP |
| `WEB_DEPLOY_USER` | SSH user with sudo access |
| `PRAANFIT_WEB_PATH` | Web root, e.g. `/var/www/praanfit` |
| `DEPLOY_DIR` | Backend deploy dir, e.g. `/opt/praanfit` |

## CI/CD

- **Android**: GitHub Actions (`android-ci.yml`) — lint + debug build on PRs
- **iOS**: Codemagic (`codemagic.yaml`) — build + TestFlight upload on push to main
- **Web**: GitHub Actions (`web-deploy.yml`) — rsync static build to VPS on push to main
- **Backend**: GitHub Actions (`backend-deploy.yml`) — docker compose build + restart on push to main
- **Play Store**: Fastlane (`fastlane/Fastfile`) — metadata sync + upload

## Features

- **Health Reminders** — Water, eye rest, stretching, walking reminders with configurable intervals
- **Running Tracker** — GPS tracking with Google Maps, step counter, and route history
- **Workout Videos** — Curated workout video library
- **Workout Playlists** — Spotify-integrated exercise playlists
