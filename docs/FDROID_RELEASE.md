# GitHub Release & F-Droid-Checkliste

Diese Anleitung führt dich Schritt für Schritt zum **signierten GitHub Release** und zur **F-Droid-Einreichung** mit 100 % Google- und Billing-freiem FOSS-Build.

> **Architektur (Play vs. F-Droid ohne Product-Flavors):**
> - **Standard-Build (Google Play):** Enthält `src/play/` (RevenueCat + Google Play Billing) für Monats- und Jahresabos ohne eigene Spenden-Links.
> - **F-Droid-Build (`-PfossBuild=true`):** Kompiliert ausschließlich `src/foss/` (`FossSubscriptionRepository`) — **ohne** `com.revenuecat.purchases`, **ohne** Google Play Billing, **ohne** `INTERNET`-Berechtigung — und bietet eine **dauerhafte, kostenlose Offline-Einmal-Freischaltung** direkt auf dem Gerät (plus optionalen Link zur freiwilligen Projektunterstützung im Systembrowser).

## 1. Eigenen Release-Keystore erstellen (einmalig!)

> **Wichtig:** Diesen Keystore **niemals** in Git committen und **sicher extern sichern** (z. B. Passwort-Manager + verschlüsseltes Backup). Ohne ihn kannst du später keine Updates über dieselbe Signatur ausliefern.

```bash
keytool -genkeypair -v \
  -keystore upload.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

Danach die Datei Base64-codieren (für GitHub Actions Secrets):

- **Linux:** `base64 -w 0 upload.jks`
- **macOS:** `base64 -i upload.jks | tr -d '\n'`
- **Windows PowerShell:** `[Convert]::ToBase64String([IO.File]::ReadAllBytes("upload.jks"))`

## 2. GitHub Repository Secrets eintragen

Unter **GitHub → Settings → Secrets and variables → Actions → New repository secret**:

- `KEYSTORE_BASE64` = der Base64-String von `upload.jks`
- `STORE_PASSWORD` = Keystore-Passwort
- `KEY_ALIAS` = `upload`
- `KEY_PASSWORD` = Schlüssel-Passwort
- `REVENUECAT_ANDROID_API_KEY` = öffentlicher RevenueCat Android SDK Key (für Play-Builds; wird bei `-PfossBuild=true` ignoriert)

## 3. F-Droid-kompatible APK lokal bauen & prüfen

```bash
./gradlew assembleRelease -PfossBuild=true
```

## 4. Vor dem F-Droid-Antrag prüfen

- [x] **Open-Source-Lizenz:** MIT (`LICENSE`) vorhanden
- [x] **Komplett Google- & Billing-frei mit `-PfossBuild=true`:** `src/foss` statt `src/play`, kein RevenueCat/Play Billing, keine `INTERNET`-Berechtigung im Manifest
- [x] **F-Droid-kompatible Einmal-Freischaltung:** Pro-Funktionen lassen sich komplett offline und dauerhaft lokal freischalten
- [x] **`dependenciesInfo { includeInApk = false }`** bereits in `app/build.gradle.kts` gesetzt (wichtig für F-Droid-Scans)
- [x] **Fastlane-Metadaten:** `fastlane/metadata/android/de-DE/` & `en-US/` vorhanden
- [ ] **Echte Screenshots** in `fastlane/metadata/android/de-DE/images/phoneScreenshots/` ablegen
- [ ] **App-Icon (512 × 512 px)** optional als `fastlane/metadata/android/de-DE/images/icon.png` ablegen
- [x] **Paketname:** `app.sonnenplatz`

## 5. Entwurf für das F-Droid-Rezept (`fdroiddata`)

Einzureichen als **Merge Request** unter `https://gitlab.com/fdroid/fdroiddata` als Datei `metadata/app.sonnenplatz.yml`:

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
  - versionName: '1.1'
    versionCode: 2
    commit: v1.1.0
    subdir: app
    prebuild:
      - echo "fossBuild=true" >> ../gradle.properties
      - rm -rf src/play
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: '1.1'
CurrentVersionCode: 2
```
