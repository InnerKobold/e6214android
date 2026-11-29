# e621 Browser for Android

Native Android port of [e621 Browser for macOS](https://github.com/InnerKobold/e6214mac) built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Jetpack WindowManager**, **Media3 ExoPlayer**, **Coil 3**, and **WorkManager**, optimized for foldables like the **Samsung Galaxy Z Fold 8**.

---

## Releases

### Latest Release: **v1.0.1**
- **GitHub Release Page**: [Release v1.0.1](https://github.com/InnerKobold/e6214android/releases/tag/v1.0.1)
- **Signed Release APK**: `E621Browser-v1.0.1-android.apk` (download from the Releases page and install on Android 10+)

#### What's New in v1.0.1
- **Foldable & Galaxy Z Fold 8 Optimization**:
  - **Cover Screen (Folded, `< 600dp`)**: Single-pane layout with compact bottom navigation, collapsible search/filter bar, and full-screen Post Detail view with predictive back navigation.
  - **Unfolded & Book Mode (`>= 600dp` / vertical hinge)**: Persistent `NavigationRail` + expandable drawer and hinge-aware dual-pane split keeping feed/reader and live **Post Inspector** cleanly on opposite sides of the crease.
  - **Flex / Tabletop Mode (horizontal half-opened hinge)**: Media viewer pinned above the hinge and scrollable metadata, tags, and actions below.
  - **Seamless Fold/Unfold Continuity**: Preserves scroll state, open post, playback, and active downloads across folding and unfolding.
- **Borderless Aspect-Ratio Masonry Grid**: Displays posts edge-to-edge without card borders in a staggered masonry grid matching each upload's natural aspect ratio.
- **100% macOS Feature Parity**: Browse Uploads, My Favorites, e621/e926 switching, live tag autocomplete, swipeable Gallery View with 4.5s slideshow & filmstrip, Quick Look & Fullscreen media viewers, native Media3 `.mp4`/`.webm` video & animated GIF playback, Followed Tags & Followed Pools with WorkManager notifications, SAF pool folder assignments (`001.ext` quick-save), Sequential Pool Downloader, Mass Tag Downloader, and macOS-compatible JSON backup export/import.

---

## Building from Source

```bash
./gradlew testDebugUnitTest assembleRelease
```

The release APK is generated at `app/build/outputs/apk/release/app-release.apk`.
If `keystore.properties` is present in the project root, Gradle signs the release APK automatically.

## Installing via ADB

```bash
adb install -r E621Browser-v1.0.1-android.apk
```
