# Changelog

All notable changes to **SonnenPlatz** are documented in this file.

## [1.2.0] - Clear-Sky PV 2.0, JSON Backup & AR Snapshot

### New
- **Physics-Based Clear-Sky Irradiance & Balcony PV 2.0:** Computes direct and diffuse solar radiation (peak `W/m²`, daily dose `kWh/m²`, optimal tilt angle, and a 12-month `kWh` yield chart for custom Wp, tilt, and electricity price settings).
- **Opt-In AR Snapshot & PDF Photo Page:** Saves a local snapshot with overlaid sun arcs, horizon profile, and glare times to the app cache only when you actively tap **Photo** — ready to share directly or attach as an optional page to the PDF inspection report.
- **Local JSON Backup (SAF):** Full offline export and import of saved spots, custom plants, horizon profiles, report settings, and preferences via Android's Storage Access Framework (including persisted onboarding state).
- **Consistent Localization (EN/DE):** Unified, fully localized Praxis tips for desk glare, houseplants, balcony solar, and apartment checks.

### Improved & Fixed
- **Cleaner Camera Control Dock:** Reorganized buttons into three uncluttered rows so labels stay readable on narrow (`360 dp`) screens while preserving `48 dp` minimum touch targets.
- **Clearer Camera Privacy Copy:** Updated the camera permission prompt, `PRIVACY.md`, and store metadata to state explicitly that nothing is saved automatically.
- **Code Quality & Lint:** Resolved all Jetpack Compose Lint errors (`LocalContextGetResourceValueCall`) using `stringResource` and `LocalResources.current`.

## [1.1.0] - Balcony Overhang, Multi-Page PDF & F-Droid Edition

### New
- **100% Free & Open Source Out of the Box:** All features are unlocked permanently from first launch — no subscriptions, no in-app purchases, no account, and no `INTERNET` permission.
  - **Full Feature Set:** Window scanner, 39 worldwide city presets + coordinate sliders, live camera overlay, 12-month sun profile, glare check, 10 built-in plants + up to 100 custom plant profiles, customizable balcony PV calculator (`Wp`, tilt, electricity price & `€/year` savings), Spot A vs. B comparison, home-screen widget, local spot vault (up to 200 rooms), and multi-page PDF/PNG report export with custom headers.
- **Balcony Overhang / Loggia Shading (`40°–90°`):** Models overhead overhangs in the sky dome, sun calculations, and live camera overlay.
- **Dynamic Camera Field of View (FOV):** Reads focal length and sensor dimensions directly via Camera2 characteristics.
- **Offline True North:** Automatic geomagnetic declination correction via `GeomagneticField` — without GPS or internet access.
- **Scanner & Horizon Editor:** Shows sunrise/sunset and peak solar elevation, uses a more compact header on narrow (`360 dp`) screens, and lets you edit individual horizon points outside the camera view.
- **Apartment Grouping & Multi-Page PDF:** Group and filter saved rooms by apartment/project and export them as a grouped summary page in PDF reports.
- **Exact IANA Timezones & Release Optimization:** Automatic DST handling via `java.time.ZoneId` (Core Library Desugaring), R8 code/resource shrinking, and `versionCode 2` / `versionName 1.1.0`.

## [1.0.0] - Initial Release

### New
- **Window & Balcony Scanner:** Live sensor aiming (compass + roofline tilt), figure-8 compass stability warning, and manual adjustment with an interactive sky dome.
- **Locations & Coordinates Without GPS:** 39 city presets (DACH, Europe & worldwide) with instant search, manual latitude (`-60°..70°`) and longitude (`-180°..180°`) sliders, Southern Hemisphere support, and local timezone handling.
- **Live Camera Overlay:** Projects sun arcs (today, Jun 21, Dec 21), horizon line, roll level, freeze lock, custom multi-point horizon profile (`+ Horizon`), and glare times over the live camera preview.
- **12-Month Sun Profile & Time Scrubber:** Interactive daytime simulation (`04:00–22:00`) for *Today*, *Jun 21*, *Mar 21*, and *Dec 21*, plus a clickable, TalkBack-friendly monthly summary.
- **Practical Assessments:** Desk monitor glare check, 10 houseplant light matches (with search, pet-safe/low-maintenance filters, window distance & live lux meter), 800 Wp balcony solar potential, and overall apartment verdict.
- **Spot A vs. Spot B & Export:** Compare two windows side by side and share inspection reports with a 12-month chart as **PDF or PNG**.
- **Home-Screen Widget, Onboarding & Settings:** Compact widget (*SonnenPlatz Today*), 3-step onboarding, in-app language switcher (`System / DE / EN`), and local data reset under the MIT license (`app.sonnenplatz`).
