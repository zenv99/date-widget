# Date Widget

> Absolutely unacceptable that I had to make this myself.

Android has no clean, date-only widget like iOS. So here's one: no time, no ads, no tracking, no internet, zero permissions.

A small home-screen widget in the style of the iOS Calendar date tile: a rounded white square, a red all-caps weekday (`SAT`) at the top, and a large black day number (`5`) filling most of the tile. No month. No clock.

![Preview mock of the light Date Widget tile, labelled MOCK](docs/preview-light.png)

<p align="center"><sub>Preview mock — rendered with the same layout math the widget uses. Not a device screenshot.</sub></p>

![Preview mock of the optional dark Date Widget tile, labelled MOCK](docs/preview-dark.png)

<p align="center"><sub>Optional dark variant (white numeral on a dark tile). Also a mock.</sub></p>

## Install

The signed APK is on the [Releases](https://github.com/zenv99/date-widget/releases) page. Current release: [v1.2](https://github.com/zenv99/date-widget/releases/tag/v1.2) (`DateWidget-1.2.apk`).

**SHA-256** of `DateWidget-1.2.apk`:

```
baafbdfa510ea814b52ae45ae60f58fc22841c537711493a1cfec662332b5a85
```

On a Pixel or other Android 8+ phone:

1. Download the APK from the release page.
2. Open it. If Android asks, allow installing from that source (unknown apps).
3. Install Date Widget. There is no launcher icon — the app only provides a widget. Version 1.2 installs over 1.0 and 1.1 (same signing key).
4. Long-press an empty spot on the home screen, tap **Widgets**, find **Date Widget**, and drop it on the home screen.
5. It defaults to a 1×1 light tile. Resize if you want; the typography is recomputed from the widget’s size so the proportions stay the same.
6. An optional Light / Dark screen may appear when you add it, and you can reopen it later (Android 12+) by long-pressing the widget. Light is the default.
7. Tapping the widget does nothing.

## Privacy

- **Zero permissions.** `aapt dump permissions DateWidget-1.2.apk` prints only the package name, with no `uses-permission` lines:

```
package: tech.archon.datewidget
```

  The raw proof is in [`docs/aapt-permissions.txt`](docs/aapt-permissions.txt).

- **No internet.** The merged manifest does not request `INTERNET`, and the DEX contains no HTTP, socket, WebView, or analytics classes.
- **No ads, no analytics, no crash reporters.**
- **Works offline.** Two `TextClock` views (`EEE` and `d`) update themselves at midnight and on timezone/locale changes. No alarm permission is used.
- Backup is disabled (`android:allowBackup="false"`).

Package name: `tech.archon.datewidget`. minSdk 26, targetSdk 36. versionName 1.2, versionCode 3.

## Typography

The layout matches the iOS Calendar date tile. For a square tile of short side **S**:

- Weekday: Inter SemiBold, iOS red `#FF3B30`, all caps, font size **0.17 × S**, cap tops at **0.13 × S**
- Day number: Inter Display Light, black (or white in the dark variant), font size **0.64 × S**, glyph top just below the weekday (gap **0.09 × S**)
- Corner radius **0.22 × S**
- `includeFontPadding` is off. Sizes are set in `COMPLEX_UNIT_DIP` from the widget’s min/max width and height and recomputed in `onAppWidgetOptionsChanged`, so 1×1 and a resized tile look the same.
- A two-digit day such as **28** is capped by the available width so it stays inside the rounded corners.

Apple’s SF Pro is not bundled (its license is limited to Apple platforms). The fonts are referenced as `android:fontFamily="@font/..."`. On API 26+ this often works in `RemoteViews`, but some launchers ignore app-bundled fonts and fall back to the system sans-serif. The layout, colors, and date formats are unchanged either way.

Layout-accurate mocks of SAT/5 and WED/28 at 56 dp and 110 dp are in [`docs/preview-fit-wed-28.png`](docs/preview-fit-wed-28.png). A side-by-side with the iOS-style reference mock is in [`docs/preview-compare-1.2.png`](docs/preview-compare-1.2.png).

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
  --out DateWidget-1.2.apk \
  app/build/outputs/apk/release/app-release-unsigned.apk

apksigner verify --verbose DateWidget-1.2.apk
```

`local.properties`, `keys/`, keystores, and password files are gitignored and are not part of this repository. The APK attached to the GitHub release is the official signed build.

## How it works

- One `AppWidgetProvider`, default size 1×1, resizable down to 1×1 (~40 dp).
- Rounded white tile (about 22% corner radius).
- Optional configure activity for a dark tile. It is not a launcher activity.
- Per-widget preferences only (light/dark). No accounts, no network.

## License

[Apache License 2.0](LICENSE). Inter is under the [SIL Open Font License 1.1](fonts/OFL.txt).

## Virus scan (v1.2)

VirusTotal: **0/66** security vendors flagged `DateWidget-1.2.apk` (SHA-256 `baafbdfa510ea814b52ae45ae60f58fc22841c537711493a1cfec662332b5a85`).
[Full VirusTotal report](https://www.virustotal.com/gui/file/baafbdfa510ea814b52ae45ae60f58fc22841c537711493a1cfec662332b5a85)

![VirusTotal 0/66](docs/virustotal-1.2.png)
