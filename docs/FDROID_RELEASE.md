# F-Droid & IzzyOnDroid Release-Checkliste

Diese Anleitung führt dich Schritt für Schritt zum **signierten GitHub Release**, zur **IzzyOnDroid-Aufnahme** und zur **offiziellen F-Droid-Einreichung (`fdroiddata`)** mit 100 % Google-, Billing-, OkHttp- und `INTERNET`-freiem FOSS-Build.

> **Architektur (Play vs. FOSS ohne Product-Flavors):**
> - **Standard-Build (Google Play):** Enthält `src/play/` (RevenueCat + Google Play Billing) für optionale Abos.
> - **FOSS-Build (`-PfossBuild=true`):** Kompiliert ausschließlich `src/foss/` (`FossSubscriptionRepository`) — **ohne** `com.revenuecat.purchases`, **ohne** Google Play Billing, **ohne** Coil/OkHttp und **ohne** `INTERNET`-Berechtigung — und bietet eine **dauerhafte, kostenlose Offline-Einmal-Freischaltung** direkt auf dem Gerät (plus optionalen Link zur freiwilligen Projektunterstützung im Systembrowser).

## 1. Eigenen Release-Keystore erstellen (einmalig!)

> **Wichtig:** Diesen Keystore **niemals** in Git committen und **sicher extern sichern** (z. B. Passwort-Manager + verschlüsseltes Backup). **IzzyOnDroid** verlangt zwingend eine **echte Release-Signatur** (keine Debug-APK!).

```bash
keytool -genkeypair -v \
  -keystore upload.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

Base64-codieren für GitHub Actions Secrets:
- **Linux:** `base64 -w 0 upload.jks`
- **macOS:** `base64 -i upload.jks | tr -d '\n'`
- **Windows PowerShell:** `[Convert]::ToBase64String([IO.File]::ReadAllBytes("upload.jks"))`

## 2. GitHub Repository Secrets eintragen

Unter **GitHub → Settings → Secrets and variables → Actions → New repository secret**:

- `KEYSTORE_BASE64` = Base64-String von `upload.jks`
- `STORE_PASSWORD` = Keystore-Passwort
- `KEY_ALIAS` = `upload`
- `KEY_PASSWORD` = Schlüssel-Passwort
- `REVENUECAT_ANDROID_API_KEY` = öffentlicher RevenueCat Android SDK Key (nur für Play-Builds; wird bei `-PfossBuild=true` ignoriert)

## 3. FOSS-Release lokal bauen & prüfen

```bash
./gradlew assembleRelease -PfossBuild=true
```

### Empfohlene Verifikation vor dem Tagging:
- Merged Manifest ohne `INTERNET`-Berechtigung (`app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml`)
- Keine Klassen von `com.revenuecat`, `com.android.billingclient`, `com.google.android.gms` oder `okhttp3` im FOSS-Build
- `dependenciesInfo { includeInApk = false }` aktiv (kein `DEPENDENCY_INFO_BLOCK` in der APK)
- Optional lokal mit `fdroid scanner` oder `apkanalyzer manifest permissions app-release.apk` gegenprüfen

## 4. Bereits erfüllte F-Droid- & IzzyOnDroid-Anforderungen

- [x] **Open-Source-Lizenz:** MIT (`LICENSE`)
- [x] **Paketname:** `app.sonnenplatz`
- [x] **Version / Tag synchron:** `versionName = "1.1.0"`, `versionCode = 2`, Git-Tag `v1.1.0`
- [x] **100 % FOSS mit `-PfossBuild=true`:** `src/foss` statt `src/play`, kein RevenueCat/Play Billing, kein Coil/OkHttp, keine `INTERNET`-Berechtigung
- [x] **Reproducible-Build-Grundlagen:** `dependenciesInfo { includeInApk = false }`, `vcsInfo { include = false }`, `isCrunchPngs = false` sowie `isPreserveFileTimestamps = false` / `isReproducibleFileOrder = true` gesetzt
- [x] **Ohne Auto-JDK-Download & Keystore-Leak:** `foojay-resolver-convention` aus `settings.gradle.kts` entfernt; `debug.keystore.base64` steht in `.gitignore`
- [x] **Keine Werbung, kein Tracking, keine GPS-/Standortberechtigung**
- [x] **F-Droid-kompatible Einmal-Freischaltung:** Neutrale, klare UI (*„Alle Funktionen kostenlos freischalten“*, *„Kostenlos“*, *„Jetzt kostenlos freischalten“*) — komplett offline ohne Abo oder Zahlungszwang; freiwilliger Link zu Buy Me a Coffee nur optional im Systembrowser
- [x] **Fastlane-Metadaten vollständig (DE & EN):** `title.txt`, `short_description.txt`, `full_description.txt` (FOSS-konform!), `changelogs/2.txt`
- [x] **Store-Grafiken vorhanden (DE & EN):** `icon.png` (512 × 512 px), `featureGraphic.png` (1024 × 500 px) und 7 Screenshots (`1.png`–`7.png` in `phoneScreenshots/`, inkl. Kamera-Overlay-Vorschau)
- [x] **GitHub Actions Release-Workflow:** Erzeugt automatisch `SonnenPlatz-v1.1.0-foss.apk` als Release-Asset (und erstellt das Release bei Bedarf selbst)

## 5. Git-Release `v1.1.0` veröffentlichen

1. Änderungen committen und nach `main` pushen.
2. Auf GitHub ein **Release** mit Tag `v1.1.0` anlegen (oder Tag `v1.1.0` pushen).
3. Warten, bis der Workflow **Release APK** die signierte Datei **`SonnenPlatz-v1.1.0-foss.apk`** (nicht `-debug.apk`!) angehängt hat.
4. Screenshot `7.png` zeigt das Kamera-Overlay im Himmels-Simulator — auf Wunsch später durch ein echtes Fensterfoto ersetzen.

## 6. Einreichung bei IzzyOnDroid (`izzyondroid/repo`)

IzzyOnDroid lädt deine **signierte FOSS-APK direkt aus den GitHub Releases** (meist Aufnahme innerhalb weniger Tage):

Öffne ein neues **App Inclusion Request Issue** unter `https://gitlab.com/IzzyOnDroid/repo/-/issues/new` mit folgenden Angaben:

- **Application ID:** `app.sonnenplatz`
- **Source Code:** `https://github.com/TukorI/sonnenplatz`
- **Release URL:** `https://github.com/TukorI/sonnenplatz/releases`
- **APK Filter / Regex (WICHTIG!):** `.*-foss\.apk` *(damit ausschließlich die saubere FOSS-APK und niemals die Play-APK gezogen wird!)*
- **Update Check:** GitHub Releases / Tags (`v1.1.0`, `versionCode: 2`)
- **Summary:** Offline window sun-path, glare, houseplant light & balcony solar checker (no GPS, no account, no Internet permission in the FOSS APK).
- **License:** MIT
- **Categories:** Science & Education / Tools
- **Fastlane metadata:** Included in repository (`fastlane/metadata/android/{de-DE,en-US}`)
- **AntiFeatures:** Keine im FOSS-Build! (Hinweis: Optionaler externer Spendenlink zu Buy Me a Coffee nur im Browser.)

## 7. Einreichung beim offiziellen F-Droid (`fdroiddata`)

Erstelle einen **Merge Request** unter `https://gitlab.com/fdroid/fdroiddata` mit der Datei `metadata/app.sonnenplatz.yml`:

```yaml
Categories:
  - Science & Education
  - System
License: MIT
AuthorName: Stefan (Tukori)
SourceCode: https://github.com/TukorI/sonnenplatz
IssueTracker: https://github.com/TukorI/sonnenplatz/issues
Changelog: https://github.com/TukorI/sonnenplatz/blob/main/CHANGELOG.md
Donate: https://buymeacoffee.com/tukori

AutoName: SonnenPlatz

RepoType: git
Repo: https://github.com/TukorI/sonnenplatz.git

Builds:
  - versionName: 1.1.0
    versionCode: 2
    commit: v1.1.0
    subdir: app
    prebuild:
      - echo "fossBuild=true" >> ../gradle.properties
      - rm -rf src/play
      - rm -f ../debug.keystore.base64
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 1.1.0
CurrentVersionCode: 2
```

> **Hinweise für das F-Droid-Review:**
> - Die App nutzt `compileSdk 37`, AGP `9.1.1`, Gradle `9.3.1` und Kotlin `2.4.21` (unverändert, passend zur Entwicklungsumgebung).
> - Alle erweiterten Funktionen lassen sich in der FOSS-Edition sofort **kostenlos und offline** freischalten — kein Abo, kein Zahlungszwang, kein externes Tracking.
> - Für **Reproducible Builds** bei F-Droid/IzzyOnDroid ergänze in `fdroiddata` (sobald ein eigenes Release-Signing vorliegt) optional `Binaries: https://github.com/TukorI/sonnenplatz/releases/download/v%v/SonnenPlatz-v%v-foss.apk` und `AllowedAPKSigningKeys: <sha256-deines-release-zertifikats>`.
