# LocalWrapped

A private, on-device "Wrapped" for any music app. It listens to what's playing
(via Android's media sessions), stores plays locally, and shows your stats.
No account, no server, no ads.

## Get the APK without Android Studio
1. Create a free account at github.com and make a **New repository** (any name).
2. Click **uploading an existing file**, drag in everything from this folder
   (including the hidden `.github` folder), and commit.
3. Open the **Actions** tab -> "Build APK" -> wait ~5 min for the green tick.
4. Open that run, download the **LocalWrapped-debug-apk** artifact, unzip it.
5. Send `app-debug.apk` to your phone, tap it, allow "install unknown apps".

## First launch
Open the app -> **Grant access** -> enable LocalWrapped under Notification access.
Then play music in LastWave (or anything). Plays count after 30 seconds.
If plays stop being logged after a while, set the app's battery usage to
"Unrestricted" in Android settings (some phones kill background services).
