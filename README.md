# SWIPR

**Keep what matters.**

SWIPR (`com.shahi.swipr`) is a lightweight, 100% offline-first Android gallery and swipe-to-organize media manager built with Kotlin and Jetpack Compose in a Nothing OS-inspired minimalist design language.

> **Zero `INTERNET` permission · Zero trackers · Zero cloud uploads**  
> Every scan, swipe decision, undo step, and preference stays strictly on your device.

---

## Screenshots

| Onboarding | Album | Folders | Organize |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/07_onboarding.jpg" width="210" alt="SWIPR Onboarding screen" /> | <img src="docs/screenshots/01_album.jpg" width="210" alt="SWIPR Album screen" /> | <img src="docs/screenshots/02_folders.jpg" width="210" alt="SWIPR Folders screen" /> | <img src="docs/screenshots/03_organize.jpg" width="210" alt="SWIPR Organize swipe screen" /> |

| Review | Settings | Typography & Swipe Options |
| :---: | :---: | :---: |
| <img src="docs/screenshots/04_review.jpg" width="210" alt="SWIPR Review screen" /> | <img src="docs/screenshots/05_settings.jpg" width="210" alt="SWIPR Settings screen" /> | <img src="docs/screenshots/06_typography.jpg" width="210" alt="SWIPR Typography & Customization" /> |

---

## Key Features

- **Album (Home Gallery)**:
  - Browse all accessible device photos and videos in **All media** or **Folders** mode.
  - 3-column grid and list views, search by filename/folder, and sorting (`Newest first`, `Oldest first`, `Largest first`, `Smallest first`, `Filename A–Z`).
  - Full-screen pager viewer with pinch-to-zoom, double-tap zoom, and manual Media3 video playback (never auto-plays in grids).
- **Organize (Swipe Engine)**:
  - **Swipe right** to keep, **Swipe left** to mark for deletion — with spring physics, subtle haptics, and accessible `Undo` / `Delete` / `Keep` buttons.
  - **Filters**: `All`, `Photos`, `Videos`, `Screenshots`, `Recent`, `Large files`, `Similar` (offline burst & duplicate-size detection), and `Folder` (organize any single device folder with preserved folder progress).
  - Persisted **Undo** and session state in Room across app restarts.
- **Two-Stage Safe Deletion (Review)**:
  - Swiping left never permanently deletes files immediately.
  - Items wait in **Review**, where you can preview, select all/individual items, **Restore**, or explicitly **Delete** via Android's official system confirmation (`MediaStore.createDeleteRequest` on Android 11+ / `RecoverableSecurityException` on Android 10), verifying actual deletion results afterwards.
- **Customization & Typography**:
  - **Themes**: Light, Nothing-style Greyish Dark (default dark), **Pitch black dark mode** (OLED, dark mode only), and System default.
  - **Accents**: 8 presets + Monochrome + Custom 6-digit HEX editor with live preview.
  - **Typography**: Inter body font paired with 5 selectable display fonts (`NType82 Headline`, `NType82 Regular`, `Cookie`, `Caveat`, `Patrick Hand`).

---

## Privacy & Permissions

SWIPR is engineered to operate completely offline:

- `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` / `READ_MEDIA_VISUAL_USER_SELECTED` (Android 13–15+ scoped & partial access)
- `READ_EXTERNAL_STORAGE` (`maxSdkVersion="32"` for Android 10–12)
- **`INTERNET` permission explicitly removed** — verifiable directly via `aapt2 dump permissions`.

---

## Download & Updates (Offline-Friendly)

1. Download the latest signed APK from [**GitHub Releases**](https://github.com/waseemshahi/swipr/releases).
2. *(Optional)* Add this repository to [**Obtainium**](https://github.com/ImranR98/Obtainium) to receive automatic update checks without SWIPR needing internet permission.
3. You can also tap **Settings → About → Check for updates** inside SWIPR to open the Releases page in your device browser.

> **Note for upgrades**: Official releases are signed with the same release key (`com.shahi.swipr`), so newer APKs install cleanly over older versions while keeping your Room swipe decisions and settings intact.

---

## License

Licensed under the [**Apache License 2.0**](LICENSE). See [`LICENSE`](LICENSE) for full terms.

---

## Build from Source

### Requirements
- Android Studio Ladybug+ or JDK 17 + Android SDK Platform 35 (`compileSdk = 35`, `minSdk = 29`, `targetSdk = 35`)

### CLI Build & Tests
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build signed release APK (requires keystore.properties)
./gradlew assembleRelease
```

> **Termux (aarch64) note**: Run with `bash gradlew ...`, set `GRADLE_USER_HOME="$HOME/.gradle"`, and point `android.aapt2FromMavenOverride` in `~/.gradle/gradle.properties` to Termux's native `aapt2`.

---

## Support & Credits

- Built and engineered by **Shahi**
- Optional support (UPI): `waseemshahi@ybl` (also available via QR / Copy / UPI app in **Settings → About → Developer info**)
- Open-source libraries: Jetpack Compose, Material 3, Room, DataStore, Navigation Compose, Media3 ExoPlayer, Coil (Apache 2.0)
- Typefaces: Inter, Cookie, Caveat, Patrick Hand (SIL Open Font License 1.1)
