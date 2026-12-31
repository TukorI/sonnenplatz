# F-Droid & IzzyOnDroid Release-Checkliste

Diese Anleitung führt dich Schritt für Schritt zum **signierten GitHub Release**, zur **IzzyOnDroid-Aufnahme** und zur **offiziellen F-Droid-Einreichung (`fdroiddata`)** mit 100 % Google-, Billing-, Tracker- und `INTERNET`-freiem FOSS-Build.

> **100 % FOSS & Offline-Architektur:**
> SonnenPlatz ist vollständig Open Source (MIT), benötigt **keine `INTERNET`-Berechtigung**, enthält keine Werbe- oder Tracking-Bibliotheken und keine Google-Play-Abhängigkeiten. Alle Funktionen (inkl. lokalem Orts-Speicher für bis zu 200 Räume, PDF-/PNG-Export, individuellem Balkon-PV-Rechner und eigenen Pflanzen) stehen direkt nach der Installation ohne Konto oder Freischaltung zur Verfügung.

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

*(Hinweis: Es werden keinerlei API-Keys oder externe Kontodaten benötigt!)*

## 3. Release lokal bauen & prüfen

```bash
./gradlew assembleRelease
```

### Empfohlene Verifikation vor dem Tagging:
- Merged Manifest ohne `INTERNET`-Berechtigung (`app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml`)
- Keine Klassen von `com.revenuecat`, `com.android.billingclient`, `com.google.android.gms` oder `okhttp3`
- `dependenciesInfo { includeInApk = false }` aktiv (kein `DEPENDENCY_INFO_BLOCK` in der APK)
- Optional lokal mit `fdroid scanner` oder `apkanalyzer manifest permissions app-release.apk` gegenprüfen

## 4. Bereits erfüllte F-Droid- & IzzyOnDroid-Anforderungen

- [x] **Open-Source-Lizenz:** MIT (`LICENSE`)
- [x] **Paketname:** `app.sonnenplatz`
- [x] **Version / Tag synchron:** `versionName = "1.2.0"`, `versionCode = 3`, Git-Tag `v1.2.0`
- [x] **100 % FOSS & Offline:** Kein Google Play Billing, kein RevenueCat, kein OkHttp/Coil, keine `INTERNET`-Berechtigung
- [x] **Reproducible-Build-Grundlagen:** `dependenciesInfo { includeInApk = false }`, `vcsInfo { include = false }`, `isCrunchPngs = false` sowie `isPreserveFileTimestamps = false` / `isReproducibleFileOrder = true` gesetzt
- [x] **Ohne Auto-JDK-Download & Keystore-Leak:** `foojay-resolver-convention` aus `settings.gradle.kts` entfernt; `debug.keystore.base64` steht in `.gitignore`
- [x] **Keine Werbung, kein Tracking, keine GPS-/Standortberechtigung**
- [x] **Vollständig freigeschaltet ab Werk:** Alle Funktionen (Orts-Speicher bis zu 200 Räume, PDF-/PNG-Export, individueller PV-Rechner, JSON-Backup, eigene Pflanzen) direkt nutzbar; freiwilliger Spendenlink zu Buy Me a Coffee nur optional im Systembrowser
- [x] **Fastlane-Metadaten vollständig (DE & EN):** `title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/3.txt`
- [x] **Store-Grafiken vorhanden (DE & EN):** `icon.png` (512 × 512 px), `featureGraphic.png` (1024 × 500 px) und 7 Screenshots (`1.png`–`7.png` in `phoneScreenshots/`, inkl. Kamera-Overlay-Vorschau)
- [x] **GitHub Actions Release-Workflow:** Erzeugt automatisch `SonnenPlatz-v1.2.0.apk` als signiertes Release-Asset (und erstellt das Release bei Bedarf selbst)

## 5. Git-Release `v1.2.0` veröffentlichen

1. Änderungen committen und nach `main` pushen.
2. Auf GitHub ein **Release** mit Tag `v1.2.0` anlegen (oder Tag `v1.2.0` pushen).
3. Warten, bis der Workflow **Release APK** die signierte Datei **`SonnenPlatz-v1.2.0.apk`** (nicht `-debug.apk`!) angehängt hat.
4. Screenshot `7.png` zeigt das Kamera-Overlay im Himmels-Simulator — auf Wunsch später durch ein echtes Fensterfoto ersetzen.

## 6. Einreichung bei IzzyOnDroid (`izzyondroid/repo`)

IzzyOnDroid lädt deine **signierte APK direkt aus den GitHub Releases** (meist Aufnahme innerhalb weniger Tage):

Öffne ein neues **App Inclusion Request Issue** unter `https://gitlab.com/IzzyOnDroid/repo/-/issues/new` mit folgenden Angaben:

- **Application ID:** `app.sonnenplatz`
- **Source Code:** `https://github.com/TukorI/sonnenplatz`
- **Release URL:** `https://github.com/TukorI/sonnenplatz/releases`
- **APK Filter / Regex:** `SonnenPlatz-.*\.apk`
- **Update Check:** GitHub Releases / Tags (`v1.2.0`, `versionCode: 3`)
- **Summary:** Offline window sun-path, glare, houseplant light & balcony solar checker (no GPS, no account, no Internet permission).
- **License:** MIT
- **Categories:** Science & Education / Tools
- **Fastlane metadata:** Included in repository (`fastlane/metadata/android/{de-DE,en-US}`)
- **AntiFeatures:** Keine! (Hinweis: Optionaler externer Spendenlink zu Buy Me a Coffee nur im Systembrowser.)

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
  - versionName: 1.2.0
    versionCode: 3
    commit: v1.2.0
    subdir: app
    prebuild:
      - rm -f ../debug.keystore.base64
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 1.2.0
CurrentVersionCode: 3
```

> **Hinweise für das F-Droid-Review:**
> - Die App nutzt `compileSdk 37`, AGP `9.1.1`, Gradle `9.3.1` und Kotlin `2.4.21` (unverändert, passend zur Entwicklungsumgebung).
> - Alle Funktionen sind ab Werk vollständig freigeschaltet — kein Abo, kein Zahlungszwang, kein externes Tracking.
> - Für **Reproducible Builds** bei F-Droid/IzzyOnDroid ergänze in `fdroiddata` (sobald ein eigenes Release-Signing vorliegt) optional `Binaries: https://github.com/TukorI/sonnenplatz/releases/download/v%v/SonnenPlatz-v%v.apk` und `AllowedAPKSigningKeys: <sha256-deines-release-zertifikats>`.
