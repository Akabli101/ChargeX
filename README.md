# ChargeX

A personal, offline-first Android charging animation app.

## Features in the first build
- Favorite or random animation selection
- Five built-in character concepts
- Live battery percentage
- Local preferences; no account or backend
- Charging connect/disconnect broadcast handling
- Full-screen notification intent for lock-screen presentation
- GitHub Actions debug APK build

## Build
Run `gradle assembleDebug` with JDK 17 and Android SDK installed. GitHub Actions builds the debug APK on pushes to `main` and on manual workflow dispatch.

## Android behavior note
Android 14 and some manufacturer battery managers restrict full-screen intents and background activity launches. Grant ChargeX notification and full-screen access where offered. Actual lock-screen behavior must be verified on the target device.
