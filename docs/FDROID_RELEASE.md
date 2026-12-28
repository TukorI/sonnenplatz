# GitHub Release & F-Droid-Checkliste

Diese Anleitung führt dich Schritt für Schritt von deinem aktuellen Stand bis zum **ersten signierten GitHub Release** und zur **F-Droid-Einreichung**.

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

## 3. Erstes GitHub Release (`v1.0.0`) veröffentlichen

1. Auf GitHub unter **Releases → Draft a new release** gehen.
2. Tag **`v1.0.0`** wählen/erstellen (Target: `main`).
3. Titel: `SonnenPlatz v1.0.0`
4. Text aus [`CHANGELOG.md`](../CHANGELOG.md) einfügen und auf **Publish release** klicken.
5. Der Workflow `.github/workflows/release.yml` baut automatisch die signierte APK (`SonnenPlatz-v1.0.0.apk`) und hängt sie ans Release an.

*(Alternativ vorher per Terminal taggen & pushen: `git tag v1.0.0 && git push origin v1.0.0` — dann Release auf GitHub anlegen oder erst Release erstellen, damit `gh release upload` es sofort findet.)*

## 4. Vor dem F-Droid-Antrag prüfen

- [x] **Open-Source-Lizenz:** MIT (`LICENSE`) vorhanden
- [x] **Komplett Google-frei:** keine Firebase-, Play-Services-, Werbe- oder Tracking-Bibliotheken
- [x] **`dependenciesInfo { includeInApk = false }`** bereits in `app/build.gradle.kts` gesetzt (wichtig für F-Droid-Scans)
- [x] **Fastlane-Metadaten:** `fastlane/metadata/android/de-DE/` & `en-US/` vorhanden
- [ ] **Echte Screenshots** in `fastlane/metadata/android/de-DE/images/phoneScreenshots/` ablegen
- [ ] **App-Icon (512 × 512 px)** optional als `fastlane/metadata/android/de-DE/images/icon.png` ablegen
- [x] **Paketname:** Auf `app.sonnenplatz` umgestellt (vor dem allerersten Store-Upload final prüfen — danach nicht mehr änderbar)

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
  - versionName: '1.0'
    versionCode: 1
    commit: v1.0.0
    subdir: app
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: '1.0'
CurrentVersionCode: 1
```

> **Hinweis:** Prüfe beim Einreichen, dass das Tag `v1.0.0` exakt denselben Stand wie `versionName`/`versionCode` hat. F-Droid-Reviewer helfen bei Bedarf bei `gradle:`/`srclibs:`-Details.
