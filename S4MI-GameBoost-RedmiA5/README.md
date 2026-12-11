# S4MI GameBoost — Redmi A5 Edition

A native Android starter project for safe gaming diagnostics.

## Target device
- Xiaomi / Redmi A5
- Xiaomi lists Android 15 (Go Edition), Unisoc T7250, 720 × 1640 display and up to 120 Hz refresh rate. Actual region/configuration and OTA state may vary.
- This app does not require root or Shizuku.

## Features
- Reads the display's reported refresh rate (not game FPS).
- Shows a snapshot of available system memory.
- Reads battery temperature where the device exposes it.
- Reads Android thermal status on API 29+.
- Runs three TCP connection-time samples against Cloudflare DNS, Google DNS and Google.
- Provides safe gaming/network checklists.

## Important limitations
1. Ordinary Android apps are sandboxed. This app cannot read another game's exact FPS or control its CPU/GPU clocks.
2. The network test measures TCP connection setup time, not the game's UDP ping. A game's own network telemetry is the best source for in-game ping.
3. It cannot force 120 FPS. The display supports up to 120 Hz for supported apps, but the game, graphics hardware, thermals and system policy determine actual frame rate.
4. Profiles are recommendations, not privileged system modifications. No app-killing, hidden settings writes, VPN tricks or unsafe thermal overrides are performed.

## Build
1. Install Android Studio (current stable) on a computer.
2. Open this folder as an existing Gradle project.
3. Use JDK 17.
4. Allow Gradle to sync and download dependencies.
5. Connect the Redmi A5 with USB debugging enabled, or use Android Studio's device pairing.
6. Select the `app` run configuration and press Run.

The project uses Android Gradle Plugin 8.7.3, Kotlin 2.0.21, compile SDK 35 and min SDK 26.

## Package
`com.sami.gameboost`


## Build an APK using only your Android phone (GitHub Actions)

This project includes `.github/workflows/build-apk.yml` for a cloud build. You do not need Android Studio or a computer.

1. In your phone browser, sign in to GitHub and create a new repository.
2. Upload the contents of this project ZIP to the repository (extract the ZIP first if GitHub's upload page does not accept folders).
3. Commit the files to the `main` branch.
4. Open the repository's **Actions** tab. If GitHub asks, enable workflows.
5. Open **Build S4MI GameBoost APK**, choose **Run workflow**, and run it on `main` (a push to `main` also starts a build).
6. Wait for the workflow to finish successfully.
7. Open the completed workflow run, scroll to **Artifacts**, and download `S4MI-GameBoost-debug-apk`.
8. Extract the downloaded artifact ZIP. Tap `app-debug.apk` to install it. Android may ask you to allow installs from that browser or file manager; only enable that permission for the app you are using to install the APK.

The build artifact is a debug APK, suitable for personal testing. It is not a Play Store release and is not signed with a private release key.
