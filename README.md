# Phases

A private, on-device "Wrapped" for any music app. It listens to what's playing
(via Android's media sessions), stores plays locally, and shows your stats.
No account, no server, no ads.

## Get the APK without Android Studio
1. Create a free account at github.com and make a **New repository** (any name).
2. Click **uploading an existing file**, drag in everything from this folder
   (including the hidden `.github` folder), and commit.
3. Open the **Actions** tab -> "Build APK" -> wait ~5 min for the green tick.
4. Open that run, download the **Phases-debug-apk** artifact, unzip it.
5. Send `app-debug.apk` to your phone, tap it, allow "install unknown apps".

## First launch
Open the app -> **Grant access** -> enable Phases under Notification access.
Then play music in LastWave (or anything). Plays count after 30 seconds.
If plays stop being logged after a while, set the app's battery usage to
"Unrestricted" in Android settings (some phones kill background services).

## What's in the app
- **Home**: liquid-glass dashboard with a moon that fills as you listen (full at 100 plays), stats, top artists/tracks, recent plays.
- **Wrapped**: swipeable story cards; the moon advances one phase per card.
- **Share**: 4 share-card designs, sent straight to Instagram Stories, WhatsApp, Snapchat or any app.
- **Import**: Spotify (extended or account data), YouTube Music (Google Takeout) and CSV (Last.fm etc.).

## Updating without uninstalling
Builds are signed with the fixed key `app/phases-test.keystore` (keep that file in the repo!),
and versionCode grows with every GitHub build, so new APKs install over the old app.
The very first time you move to this key you must uninstall once. After that, updates just work.
