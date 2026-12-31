# SonnenPlatz

![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Version](https://img.shields.io/badge/version-1.2.0-F29E2E)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Min API](https://img.shields.io/badge/API-24%2B-2EA44F)
![License](https://img.shields.io/badge/license-MIT-blue)

SonnenPlatz is a 100% free, open-source, privacy-first Android app built with Kotlin and Jetpack Compose. It blends window orientation, horizon angles, balcony overhangs, ambient lux sensing, camera augmented reality, and astronomical sun paths into an indispensable everyday tool for apartments and balconies — completely offline, with no Internet permission, no ads, no tracking, and no user account under the [MIT License](LICENSE) (`app.sonnenplatz`).

**Tags:** `android` `kotlin` `jetpack-compose` `privacy` `solar-energy` `sustainability` `camera` `plant-care` `balkonkraftwerk` `f-droid` `foss`

## Screenshots

| Scanner | Desk & 12-Month Sun Profile | Houseplants |
| :---: | :---: | :---: |
| ![Scanner](docs/screenshots/01-scanner.png) | ![Desk Glare](docs/screenshots/02-desk-glare-heatmap.png) | ![Plants](docs/screenshots/03-houseplants.png) |

| Balcony Solar | Spot A vs. Spot B | Inspection Report (PDF/PNG) |
| :---: | :---: | :---: |
| ![Balcony Solar](docs/screenshots/04-balcony-solar.png) | ![Compare](docs/screenshots/05-spot-compare.png) | ![Report](docs/screenshots/06-export-report.png) |

<p align="center">
  <img src="docs/screenshots/07-camera-overlay.png" width="260" alt="Camera Overlay (Live View)" /><br />
  <sub><b>Camera Overlay (Live View)</b></sub>
</p>

Store assets (`icon.png`, `featureGraphic.png`, and bilingual screenshots `1.png`–`7.png`) are located in `fastlane/metadata/android/` and in [docs/screenshots](docs/screenshots) (see [docs/screenshots/README.md](docs/screenshots/README.md)).

> All calculations are model-based estimates for guidance and do not replace professional architectural, structural, or photovoltaic engineering assessments. For details, see [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md).

## Features (Complete & Offline)

All features are permanently available from the moment you install the app — no subscriptions, no in-app purchases, no paywalls, and no account:

- **Window & Balcony Scanner:** Live sensor aiming (compass with offline true-north geomagnetic declination via `GeomagneticField` + roofline tilt), figure-8 compass calibration warning, **balcony overhang / loggia shading (`40°–90°`)**, sunrise/sunset & peak solar elevation, plus fine-tuning via an interactive sky dome and standalone horizon point editor.
- **Locations & Coordinates Without GPS:** 39 worldwide city presets with instant search, exact IANA timezones (`java.time.ZoneId` including daylight saving time), and manual latitude (`-60°..70°`) and longitude (`-180°..180°`) sliders with full Southern Hemisphere support.
- **Live Camera Overlay & AR Snapshot:** Overlays seasonal sun arcs (today, summer solstice, winter solstice), dynamic Camera2 lens FOV, roofline obstruction, loggia overhang, **spirit level guide**, **freeze lock**, **custom multi-point horizon profile (`+ Horizon`)**, and glare windows over the camera preview. Nothing is recorded automatically — tapping **Photo** saves a local snapshot directly to app cache, ready to share or attach as a page to the PDF report.
- **Daytime & Season Simulation:** Interactive time scrubber (`04:00–22:00`) for *Today*, *Jun 21*, *Mar 21*, and *Dec 21*, accompanied by a clickable, TalkBack-accessible 12-month direct sunlight and glare profile.
- **Desk & Monitor Glare Check:** Pinpoints low winter sun angles causing screen glare and gives actionable desk positioning tips.
- **Houseplants & Custom Profiles:** Matches 10 popular indoor plants with filters (*Pet-friendly*, *Low-maintenance*), window distance guidance, and live lux meter categorization; plus an integrated manager to create up to 100 custom plant profiles with custom light ranges.
- **Balcony Solar Calculator (PV 2.0):** Physics-based clear-sky irradiance model (direct vs. diffuse split, peak `W/m²`, daily dose `kWh/m²`, optimal tilt angle), customizable system capacity (`400`, `800`, `1200`, `2000 Wp`), tilt (`0°–90°`), and electricity price (`€/kWh`), generating a 12-month `kWh` yield breakdown and estimated annual savings (`€/year`).
- **Spot A vs. Spot B & Spot Vault:** Compare two windows side by side, organize rooms by apartment or project, and store up to 200 rooms locally with custom notes, horizon profiles, and an inspection checklist.
- **Multi-Page PDF & PNG Report Export:** Share detailed inspection reports featuring 12-month bar charts, Spot A vs. B comparison, apartment-grouped room summary (page 2 in PDF), customizable report headers (title, address, notes, checklist), and an optional AR camera photo page as PDF or PNG.
- **Local JSON Backup & Restore (SAF):** Full offline backup export and import of saved spots, custom plants, horizon profiles, and app preferences via Android's Storage Access Framework file picker — without any network access.
- **Home-Screen Widget, Onboarding & Settings:** Compact glanceable widget (*SonnenPlatz Today*), 3-step first-launch onboarding, and settings menu with direct language selection (System / DE / EN) and complete data reset.

## Prerequisites

- Android Studio with JDK 21 (Gradle 9.3.1, AGP 9.1.1, Kotlin 2.4.21)
- Android SDK Platform 37
- Android device or emulator running at least API 24 (Android 7.0)
- Camera permission (optional) for the live camera overlay
- **No `INTERNET` permission**, no location/GPS permission. All calculations and sensor data remain 100% on-device.

## Building from Source

### Windows

```powershell
git clone https://github.com/TukorI/sonnenplatz.git
cd sonnenplatz
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat assembleDebug
```

### macOS / Linux

```bash
git clone https://github.com/TukorI/sonnenplatz.git
cd sonnenplatz
export ANDROID_HOME="$ANDROID_SDK_ROOT"
./gradlew assembleDebug
```

The compiled APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Tests & Linting

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
```

On Windows:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
```

## Release Build

For a signed release APK, export your keystore credentials:

```text
KEYSTORE_PATH=/path/to/upload.jks
STORE_PASSWORD=...
KEY_ALIAS=upload
KEY_PASSWORD=...
```

Then run:

```bash
./gradlew assembleRelease
```

The release APK will be placed at `app/build/outputs/apk/release/app-release.apk`.

For automated signed releases via GitHub Actions (`release.yml`), configure the following **Repository Secrets**:

- `KEYSTORE_BASE64` — Base64-encoded `.jks` keystore (e.g. `base64 -w 0 upload.jks`)
- `STORE_PASSWORD` — Keystore password
- `KEY_ALIAS` — Key alias (default: `upload`)
- `KEY_PASSWORD` — Key password

Pushing a version tag (`v*`) triggers the workflow to attach the release artifact:
- **With Keystore Secrets:** `SonnenPlatz-<tag>.apk`
- **Without Keystore Secrets (Fallback):** `SonnenPlatz-<tag>-debug.apk`

## Support the Project

If **SonnenPlatz** helps you and you'd like to support continued development:

- [Buy Me a Coffee – tukori](https://buymeacoffee.com/tukori)

## Documentation & Policies

- [Changelog](CHANGELOG.md)
- [Privacy Policy (DE/EN)](PRIVACY.md)
- [Terms of Use (DE/EN)](TERMS.md)
- [GitHub Release & F-Droid Checklist](docs/FDROID_RELEASE.md)
- [Community Launch Templates](docs/LAUNCH_POSTS.md)
- [Contributing](CONTRIBUTING.md)
- [Roadmap](ROADMAP.md)
- [Known Limitations](KNOWN_LIMITATIONS.md)
