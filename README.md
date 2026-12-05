# SWIPR

**Keep what matters.**

SWIPR (`com.shahi.swipr`) is a lightweight, 100% offline-first Android gallery and swipe-to-organize media manager built with Kotlin and Jetpack Compose in a Nothing OS-inspired minimalist design language.

> **Zero `INTERNET` permission · Zero trackers · Zero cloud uploads**  
> Every scan, swipe decision, undo step, and preference stays strictly on your device.

---

## Screenshots

### Onboarding
| Onboarding 1 | Onboarding 2 (Delete) | Onboarding 2 (Keep) | Onboarding 3 |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/01_onboarding_1.jpg" width="200" alt="SWIPR Onboarding 1" /> | <img src="docs/screenshots/02_onboarding_2_delete.jpg" width="200" alt="SWIPR Onboarding 2 Delete" /> | <img src="docs/screenshots/03_onboarding_2_keep.jpg" width="200" alt="SWIPR Onboarding 2 Keep" /> | <img src="docs/screenshots/04_onboarding_3.jpg" width="200" alt="SWIPR Onboarding 3" /> |

### Album & Organize
| Album (All Media) | Folders | Organize (Card Stack) | Organize (Swipe Left) |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/05_album.jpg" width="200" alt="SWIPR Album screen" /> | <img src="docs/screenshots/06_folders.jpg" width="200" alt="SWIPR Folders screen" /> | <img src="docs/screenshots/07_organize_1.jpg" width="200" alt="SWIPR Organize screen" /> | <img src="docs/screenshots/08_organize_2_delete.jpg" width="200" alt="SWIPR Organize swipe left Delete" /> |

### Organize & Review
| Organize (Swipe Right) | Review (Clean) | Review (Queued) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/09_organize_3_keep.jpg" width="200" alt="SWIPR Organize swipe right Keep" /> | <img src="docs/screenshots/10_review_1_clean.jpg" width="200" alt="SWIPR Review clean state" /> | <img src="docs/screenshots/11_review_2_queue.jpg" width="200" alt="SWIPR Review delete queue" /> |

### Settings & Customization
| Appearance | Typography & Swipes | Media & Filters | Sorting & Progress | About |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/12_settings_1_appearance.jpg" width="175" alt="SWIPR Settings Appearance" /> | <img src="docs/screenshots/13_settings_2_typography.jpg" width="175" alt="SWIPR Settings Typography" /> | <img src="docs/screenshots/14_settings_3_media.jpg" width="175" alt="SWIPR Settings Media" /> | <img src="docs/screenshots/15_settings_4_progress.jpg" width="175" alt="SWIPR Settings Sorting and Progress" /> | <img src="docs/screenshots/16_settings_5_about.jpg" width="175" alt="SWIPR Settings About" /> |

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
4. Official releases share the same release signing key (`com.shahi.swipr`), so newer APKs install directly over older versions while preserving your swipe decisions and settings.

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

---

## Support & Credits

- Built and engineered by **Shahi**
- Optional support (UPI): `waseemshahi@ybl` (also available via QR / Copy / UPI app in **Settings → About → Developer info**)
- Open-source libraries: Jetpack Compose, Material 3, Room, DataStore, Navigation Compose, Media3 ExoPlayer, Coil (Apache 2.0)
- Typefaces: Inter, Cookie, Caveat, Patrick Hand (SIL Open Font License 1.1)
