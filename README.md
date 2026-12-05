# Date Widget

> Absolutely unacceptable that I had to make this myself.

Android has no clean, date-only widget like iOS. So here's one: no time, no ads, no tracking, no internet, zero permissions.

A small home-screen widget in the style of the iOS Calendar date tile: a rounded white square, a red all-caps weekday (`SAT`) at the top, and a large black day number (`5`) filling most of the tile. No month. No clock. The tile is drawn at app-icon size and centered in a 1×1 cell so it lines up with the icon grid.

![Light and dark 1.4 tiles next to app icons on a dark-wallpaper 1×1 grid](docs/preview-grid-1.4.png)

<p align="center"><sub>1.4 render — light and dark tiles at app-icon size on a 1×1 grid. Not a device screenshot.</sub></p>

## Changelog

- **1.4:** Tap opens the chosen calendar every time, not just once. The tile is drawn at app-icon size in a 1×1 cell so it lines up with the icon grid. Theme adds Auto (follow system), now the default.

## Install

The signed APK is on the [Releases](https://github.com/zenv99/date-widget/releases) page. Current release: [v1.4](https://github.com/zenv99/date-widget/releases/tag/v1.4) (`DateWidget-1.4.apk`).

**SHA-256** of `DateWidget-1.4.apk`:

```
f4b6358899b8af2d7e945c637f2e01849a79ddec57c2d8a55ec0ee25f5d63a81
```

On a Pixel or other Android 8+ phone:

1. Download the APK from the release page.
2. Open it. If Android asks, allow installing from that source (unknown apps).
3. Install Date Widget. There is no launcher icon — the app only provides a widget. Version 1.4 installs over 1.0–1.3 (same signing key). Existing widgets keep working. If you had not picked a theme, Auto (follow system) is used; an earlier Light or Dark choice is kept. If you have not picked an app yet, a tap opens the system calendar.
4. Long-press an empty spot on the home screen, tap **Widgets**, find **Date Widget**, and drop it on the home screen.
5. It defaults to a 1×1 cell with the rounded tile drawn at app-icon size, aligned with the icons around it. Resize if you want; typography stays at **0.17 × S** / **0.64 × S** on the tile.
6. An optional theme and “when tapped, open” screen may appear when you add it, and you can reopen it later (Android 12+) by long-pressing the widget. **Auto** is the default (Light and Dark are still available). Calendar-like apps are listed first; you can also choose **Nothing (do nothing on tap)**.
7. Tapping the widget opens the app you selected, every time. If you skipped the picker, it opens the system calendar (`content://com.android.calendar/time`). If that app has been uninstalled, the tap does nothing.

![Render of the 1.4 configure screen: Auto / Light / Dark and an app picker list](docs/picker-1.4.png)

<p align="center"><sub>Configure screen render — Auto is the default. Not a device screenshot. Installed apps and icons will differ on your phone.</sub></p>

## Privacy

- **Zero permissions.** `aapt dump permissions DateWidget-1.4.apk` prints only the package name, with no `uses-permission` lines:

```
package: tech.archon.datewidget
```

  The raw proof is in [`docs/aapt-permissions.txt`](docs/aapt-permissions.txt). A `<queries>` element is used so the picker can see launchable apps and calendar handlers; that is package visibility, not a permission.

- **No internet.** The merged manifest does not request `INTERNET`, and the DEX contains no HTTP, socket, WebView, or analytics classes.
- **No ads, no analytics, no crash reporters.**
- **Works offline.** Two `TextClock` views (`EEE` and `d`) update themselves at midnight and on timezone/locale changes. No alarm permission is used.
- Backup is disabled (`android:allowBackup="false"`).
- ClamAV 1.4.6 scanned `DateWidget-1.4.apk`: **OK**, 0 infected (signatures up to date).

Package name: `tech.archon.datewidget`. minSdk 26, targetSdk 36. versionName 1.4, versionCode 5.

## Typography

The layout matches the iOS Calendar date tile. For a square tile of short side **S** (the drawn tile, not the full cell):

- Weekday: Inter SemiBold, iOS red `#FF3B30`, all caps, font size **0.17 × S**, cap tops at **0.13 × S**
- Day number: Inter Display Light, black (or white in the dark variant), font size **0.64 × S**, glyph top just below the weekday (gap **0.09 × S**)
- Corner radius **0.22 × S**
- `includeFontPadding` is off. Sizes are set in `COMPLEX_UNIT_DIP` from the icon-sized tile and recomputed in `onAppWidgetOptionsChanged`, so 1×1 and a resized tile keep the same proportions.
- A two-digit day such as **28** is capped by the available width so it stays inside the rounded corners.

Apple’s SF Pro is not bundled (its license is limited to Apple platforms). The fonts are referenced as `android:fontFamily="@font/..."`. On API 26+ this often works in `RemoteViews`, but some launchers ignore app-bundled fonts and fall back to the system sans-serif. The layout, colors, and date formats are unchanged either way.

Layout-accurate mocks of SAT/5 and WED/28 at 56 dp and 110 dp are in [`docs/preview-fit-wed-28.png`](docs/preview-fit-wed-28.png). A side-by-side with the iOS-style reference mock is in [`docs/preview-compare-1.2.png`](docs/preview-compare-1.2.png). Close-ups of the 1.4 light and dark tiles are in [`docs/preview-tile-light-1.4.png`](docs/preview-tile-light-1.4.png) and [`docs/preview-tile-dark-1.4.png`](docs/preview-tile-dark-1.4.png).

## Dependencies and licenses

The app is licensed under the [Apache License 2.0](LICENSE). See [NOTICE](NOTICE) for third-party attribution.

| Component | Role | License |
| --- | --- | --- |
| Date Widget source | this app | Apache-2.0 |
| Inter 4.1 (SemiBold, Display Light) | bundled in `res/font` | SIL Open Font License 1.1 |
| Kotlin standard library 2.1.20 | added by the Kotlin Android plugin | Apache-2.0 |
| JetBrains annotations 13.0 | transitive of kotlin-stdlib | Apache-2.0 |

No AndroidX libraries, no Google Play services, no advertising or analytics SDKs.

Build tools (not shipped in the APK): Android Gradle Plugin 8.10.1, Kotlin 2.1.20, Gradle 8.12, Android SDK 36.

## Build

You need JDK 17+ and an Android SDK (platform 36 and build-tools).

```bash
# Point this at your SDK
echo "sdk.dir=/path/to/android-sdk" > local.properties

./gradlew :app:assembleRelease
# Unsigned APK:
#   app/build/outputs/apk/release/app-release-unsigned.apk
```

Sign it with your own keystore, for example:

```bash
apksigner sign \
  --ks /path/to/your.jks \
  --ks-key-alias youralias \
  --out DateWidget-1.4.apk \
  app/build/outputs/apk/release/app-release-unsigned.apk

apksigner verify --verbose DateWidget-1.4.apk
```

`local.properties`, `keys/`, keystores, and password files are gitignored and are not part of this repository. The APK attached to the GitHub release is the official signed build.

## How it works

- One `AppWidgetProvider`, default size 1×1 (`targetCellWidth/Height` 1, `minWidth/Height` 40 dp). The rounded tile is drawn at app-icon size (56 dp, or the cell if smaller) and centered in the icon slot at the top of the cell so it lines up with neighboring app icons. Typography is unchanged from 1.2 (weekday **0.17 × S**, day **0.64 × S**), where S is the tile, not the cell.
- Themes: Light (iOS-style white tile), Dark (`#1C1C1E` with a red weekday and a white number), and Auto (follows system night mode, updates on `NIGHT_MODE_CHANGED`). Auto is the default when no theme is stored. An earlier Light or Dark choice from 1.2/1.3 is kept.
- Optional configure activity for the theme and for choosing which app opens when you tap the widget. It is not a launcher activity. On Android 12+ you can reopen it by long-pressing the widget (`reconfigurable` + `configuration_optional`).
- Per-widget preferences only (theme and the tap target). No accounts, no network.
- A tap is a broadcast to the widget (`PendingIntent.getBroadcast`, `requestCode = appWidgetId`, `FLAG_IMMUTABLE | FLAG_UPDATE_CURRENT`). The provider then starts the chosen app with `FLAG_ACTIVITY_NEW_TASK` and rebinds the click so the next tap works. If you never chose an app (including widgets updated from 1.2), the widget opens the system calendar. If the chosen app is uninstalled, the tap does nothing. Preferences are removed in `onDeleted`. Every RemoteViews rebuild goes through `updateAppWidget`, which always re-attaches that click PendingIntent.

## License

Copyright 2026 Archon Aerospace Inc.

[Apache License 2.0](LICENSE). Inter is under the [SIL Open Font License 1.1](fonts/OFL.txt).

## Virus scan (v1.2)

VirusTotal: **0/66** security vendors flagged `DateWidget-1.2.apk` (SHA-256 `baafbdfa510ea814b52ae45ae60f58fc22841c537711493a1cfec662332b5a85`).
[Full VirusTotal report](https://www.virustotal.com/gui/file/baafbdfa510ea814b52ae45ae60f58fc22841c537711493a1cfec662332b5a85)

![VirusTotal 0/66](docs/virustotal-1.2.png)
