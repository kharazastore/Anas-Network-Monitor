# Anas Network Monitor

**By : Eng Anas Helmy**

A dual-platform network usage monitor for Android and Windows.

## Features
- Network / Wi-Fi name and signal quality when available.
- Download, upload, and combined traffic counters.
- Separate mobile-data counters on Android.
- Locally persisted cumulative usage and daily history.
- Dark navy dashboard.

## Projects
- `android/` — Android app (Kotlin, minSdk 26).
- `windows/` — Windows desktop app (.NET Framework 4.8 / WinForms).
- `.github/workflows/` — CI build workflows.

## Important measurement notes
- Android reads device-wide byte counters exposed by Android's `TrafficStats`. Mobile counters are separate; Wi-Fi is estimated as total minus mobile.
- Counters are sampled and stored locally. A device reboot or counter reset is handled by starting a new baseline; traffic that occurs while the app is not running may not be fully attributed to a day.
- Android may require Location permission and Location services to reveal the Wi-Fi SSID.
- Windows reads interface byte counters. Wi-Fi SSID and signal are read from Windows WLAN command output and may be unavailable for Ethernet.
- This app does not inspect packet contents or send usage history to a server.

## Build
Open `android/` in Android Studio to build the APK.
Open `windows/AnasNetworkMonitor.sln` in Visual Studio and build the Release configuration.
