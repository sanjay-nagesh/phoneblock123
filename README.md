# PactLock

Lock apps on an Android phone so only a partner can unlock them. The partner needs no app: unlock requests arrive by email with Approve and Deny buttons, so an iPhone (or anything with email) works.

Costs nothing. The backend is a Google Apps Script web app on a free Google account, and GitHub Actions builds the APK.

## How it works

- **Lock**: an Accessibility service sees which app opens. If it's locked, it sends you home and shows the lock screen.
- **Unlock**: the lock screen sends a request to the backend, which emails your partner. They tap Approve (then confirm), and the phone opens the app for the approved minutes.
- **Pact mode**: once started, changing the app list, the backend, or ending the pact needs an approved 10 min edit window.
- **Tamper alerts** (emailed to the partner):
  - Lock service turned off (reported on the next check-in, within ~15 min)
  - Uninstall protection turned off. While it's on, Android refuses to uninstall the app, so this always fires before an uninstall.
  - Fewer apps locked, or pact ended
  - Phone went quiet for 6+ hours (uninstalled, force-stopped, or off)

What it can't stop: safe mode, factory reset, or a determined person with a laptop and ADB. It makes those visible rather than impossible.

## Setup

### 1. Backend (best done by your partner, so you can't edit it)

1. Go to script.google.com > New project. Replace `Code.gs` with `backend/Code.gs`.
2. Run `setup` once (Run menu), allow the permissions, and copy the `APP_KEY` from the log.
3. Project Settings > Script properties: add `PARTNER_EMAIL` (who approves) and `USER_NAME` (your name). Optional: `SILENCE_HOURS` (default 6).
4. Deploy > New deployment > type Web app. Execute as: Me. Who has access: Anyone. Copy the URL ending in `/exec`.

After editing the code later, use Deploy > Manage deployments > edit > New version, so the URL stays the same.

### 2. Phone

1. Download the APK: GitHub > Actions > latest "Build APK" run > Artifacts > PactLock-apk. Unzip it and install the APK (allow installs from unknown sources).
2. Open PactLock and follow the four setup steps (connect, permissions, apps). On Android 13+, if the lock service is greyed out: App info > three dots > Allow restricted settings, then try again. Then tap Start pact on the home screen.
3. Turn off battery optimization for PactLock (App info > Battery > Unrestricted), so check-ins don't stop and cause false "went quiet" alerts.

## Building locally

Open `android/` in Android Studio, or run `./gradlew assembleDebug` there. The signing key is committed on purpose, so every build installs over the last one without uninstalling.

## Project docs

- `docs/business.md`: market, pricing, distribution, Play policy
- `docs/technical-backlog.md`: known bypasses and the prioritized fix list

## Layout

```
backend/Code.gs         Apps Script backend: requests, approvals, alerts
android/app/src/main/   Kotlin app, Jetpack Compose + Material 3
  ui/                   Theme, components, and every screen
  LockService.kt        Accessibility service that blocks locked apps
  BlockActivity.kt      Host for the full-screen lock page
  MainActivity.kt       Host for onboarding, home, picker, settings
  HeartbeatWorker.kt    15 min check-in and approval pickup
  AdminReceiver.kt      Uninstall protection and its alerts
  Api.kt, Requests.kt, Actions.kt, Store.kt, Tamper.kt
```
