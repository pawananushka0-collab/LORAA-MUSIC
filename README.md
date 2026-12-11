# LORAA MUSIC

A Kotlin + Jetpack Compose Android starter project with a premium dark interface and local music playback.

## Build APK with GitHub Actions

1. Create a GitHub repository named `LORAA-MUSIC`.
2. Upload the contents of this folder to the repository root.
3. Open the repository's **Actions** tab.
4. Select **Build LORAA MUSIC APK**.
5. Press **Run workflow** (or wait for the build triggered by a push).
6. Open the completed workflow run.
7. Under **Artifacts**, download `LORAA-MUSIC-debug-apk`.
8. Extract the ZIP and install `app-debug.apk` on your Android phone.

## Current milestone

- Premium dark Compose interface.
- Home, Explore and Library navigation.
- Android local audio permission.
- MediaStore local music scan.
- Local audio playback using Media3 ExoPlayer.
- Mini-player controls.

## Not implemented yet

Online streaming, accounts, cloud playlists, lyrics, downloads, background MediaSession service and advanced equalizer are later milestones. Online music must come from authorized/licensed providers.

## Important

This starter uses a debug APK for testing. A release APK should be signed with a private signing key before distribution.
