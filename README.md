# Volume OSD — tiny Android volume % overlay

A minimal Android app (no libraries, no ads, no tracking) that flashes the
**media volume percentage** on screen — over any app, including fullscreen
games — whenever you change the volume. Runs indefinitely as a foreground
service.

## How it works
- A **foreground service** keeps it alive (ongoing low-priority notification).
- A `VOLUME_CHANGED_ACTION` **broadcast receiver** fires the instant media
  volume changes (no polling → ~zero idle CPU).
- A `WindowManager` **overlay** (`TYPE_APPLICATION_OVERLAY`) draws the `%`
  on top of everything, then auto-hides after 1.5 s. It's `NOT_TOUCHABLE`,
  so it never steals taps from your game.

## Build the APK (no toolchain needed — GitHub builds it for you)
1. Create a new GitHub repo and upload the contents of this `volume-osd/`
   folder (so `settings.gradle` and `.github/` are at the repo root).
2. GitHub **Actions** runs automatically on push. Open the **Actions** tab,
   wait for the green check, open the run, and download the
   **`volume-osd-apk`** artifact (a zip containing `app-debug.apk`).
3. Copy `app-debug.apk` to your phone.

## Install & run on the phone
1. Open the APK → allow **install from unknown sources** when prompted.
2. Launch **Volume OSD** → tap **Grant overlay permission** → allow.
3. Tap **Start**.
4. (Recommended for gaming) Android Settings → Apps → Volume OSD →
   **Battery → Unrestricted**, so the OS never freezes the service.

Now change the volume in any app — the `Volume NN%` chip flashes near the top.

## Tweak
- `HIDE_AFTER_MS` in `VolumeService.java` — how long the chip stays (ms).
- `lp.gravity` / `lp.y` — where it appears on screen.
- Text size / colors are in `buildOverlayView()`.

## Notes
- It's a **debug-signed** APK — fine for sideloading, no Play Store / signing
  needed. (`gradle assembleRelease` would need your own keystore.)
- `VOLUME_CHANGED_ACTION` is a long-standing system broadcast. It works on
  virtually all devices; if some OEM ROM ever stops sending it, the fallback
  is a `ContentObserver` on `Settings.System` (ask and I'll add it).
