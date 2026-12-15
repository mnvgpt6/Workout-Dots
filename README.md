# Workout Dots

An Android app that turns your workout days into a dot-grid lock-screen wallpaper and keeps it up to date.

- One dot per day between your **From** and **To** dates. Tap a dot to mark a workout day.
- Optional **target** number of workout days, shown as `12/60 workouts` on the wallpaper.
- The wallpaper is redrawn when you log a workout, when you leave the app, just after midnight every day, after a reboot and if the time or time zone changes.
- **Log workout** Quick Settings tile, so you can log a workout from the notification shade.
- Choose lock screen only, or lock and home screen.

Android 8.0 or newer. No internet permission; everything stays on the phone.

## Build it

**Option A: Android Studio (computer)**
1. Unzip, then File > Open the `WorkoutDots` folder.
2. Let Gradle sync, plug in your phone with USB debugging on, and press Run.
   Or Build > Build APK(s) and copy `app/build/outputs/apk/debug/app-debug.apk` to your phone.

**Option B: GitHub, no computer setup**
1. Create a new GitHub repository and upload the contents of this folder (keep the `.github` folder).
2. Open the repo's **Actions** tab. The "Build APK" workflow runs on every push (or run it by hand).
3. When it finishes, download **WorkoutDots-apk** from the run's page, unzip it and open `app-debug.apk` on your phone.
   Android will ask you to allow installs from that app (your browser or Files app).

## Notes
- Some phones (Xiaomi, Oppo, Vivo, OnePlus, Samsung) stop background apps aggressively. If the wallpaper doesn't move on at midnight,
  set Workout Dots' battery usage to **Unrestricted** in Settings > Apps > Workout Dots > Battery.
- Lock-screen-only wallpaper needs the phone's launcher to support separate lock wallpapers; most do. If yours doesn't, pick "Lock screen and home screen".
