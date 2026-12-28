# Google Play Store Checkliste

Alles, was du für die Veröffentlichung von **SonnenPlatz** (Free + optionales **SonnenPlatz Pro** Abo via RevenueCat & Google Play Billing) im Google Play Store brauchst.

## 1. Vor dem ersten Upload & RevenueCat-Verknüpfung

- [x] **Finale `applicationId`:** Auf `app.sonnenplatz` umgestellt (Google Play prüft die Einmaligkeit beim allerersten Upload; nach dem Upload ist sie nicht mehr änderbar).
- [ ] **Google Play Console Produkte anlegen:**
  - Monatsabo (z. B. `sonnenplatz_pro_monthly`) und Jahresabo (z. B. `sonnenplatz_pro_annual`), optional inkl. kostenloser Testphase / Einführungsangebot.
  - Im RevenueCat-Dashboard mit deinem Play-Console-Service-Account verknüpfen.
  - In RevenueCat das Entitlement **`pro`** erstellen und im Default Offering die Standard-Pakete **`$rc_monthly`** sowie **`$rc_annual`** verknüpfen.
- [ ] **`REVENUECAT_ANDROID_API_KEY` setzen:**
  - Den öffentlichen Android SDK Key (`goog_...`) im **Secrets-Panel** (bzw. `.env` / GitHub Actions Secrets) hinterlegen — niemals fest in Kotlin- oder Gradle-Dateien einbauen.
- [ ] **App Bundle (`.aab`) bauen:** Google Play verlangt ein signiertes AAB:
  ```bash
  ./gradlew bundleRelease
  ```
  Datei liegt danach unter `app/build/outputs/bundle/release/app-release.aab`.
- [ ] **Play App Signing** in der Play Console aktivieren (Standard).

## 2. Store-Eintrag (Texte sind fertig!)

Die geprüften Texte liegen bereits in:
- **Deutsch (`de-DE`):** `fastlane/metadata/android/de-DE/`
  - Titel: `SonnenPlatz` (11 / 30 Zeichen)
  - Kurzbeschreibung: `Sonnenstand, Blendung, Pflanzenlicht & Balkon-Solar offline am Fenster prüfen.` (78 / 80 Zeichen)
  - Vollbeschreibung: `full_description.txt`
- **Englisch (`en-US`):** `fastlane/metadata/android/en-US/`
  - Titel: `SonnenPlatz` (11 / 30 Zeichen)
  - Kurzbeschreibung: `Check sun path, glare, plant light & balcony solar offline from any window.` (75 / 80 Zeichen)
  - Vollbeschreibung: `full_description.txt`

### Grafik-Assets, die du noch hochladen musst
- [ ] **App-Symbol:** 512 × 512 px PNG (32-Bit)
- [ ] **Feature Graphic (Funktionsgrafik):** 1024 × 500 px PNG/JPG (z. B. warmes Wohnraum-Motiv + „SonnenPlatz“ Schriftzug)
- [ ] **Telefon-Screenshots:** 2 bis 8 echte Handy-Screenshots (siehe [`docs/screenshots/README.md`](screenshots/README.md))

## 3. Datenschutzerklärung, Nutzungsbedingungen & Data Safety

- **Datenschutzerklärungs-URL:**
  `https://github.com/TukorI/sonnenplatz/blob/main/PRIVACY.md`
- **Nutzungsbedingungen-URL:**
  `https://github.com/TukorI/sonnenplatz/blob/main/TERMS.md`
- **Data Safety Hinweise (In-App-Käufe über Google Play / RevenueCat):**
  - *Kaufverlauf (Purchase history) / anonyme App-Instanz-ID:* Wird ausschließlich für die Abo-Verwaltung und „Käufe wiederherstellen“ via RevenueCat & Google Play Billing übermittelt (verschlüsselt über HTTPS). Keine Konten/Logins, keine Werbung, kein Behavioral-Tracking.
  - *Möglichkeit zur Kontolöschung:* Entfällt, da keine Benutzerkonten angelegt werden (anonyme `$RCAnonymousID`); lokale App-Daten lassen sich direkt in den Einstellungen löschen.
- **Werbung:** **Nein**, enthält keine Werbung.
- **Zielgruppe:** Alle Altersgruppen (oder ab 13+, da Wohnungs-/Haushaltstool).
- **Berechtigungserklärung:**
  - `CAMERA` (optional, ausschließlich für die lokale Live-Vorschau der Sonnenbögen; keine Speicherung oder Übertragung).
  - `INTERNET` (ausschließlich für Google Play Billing / RevenueCat Abo-Abfrage).
  - **Keine** Standort- oder Speicherberechtigung.

## 4. Hinweis für neue persönliche Entwicklerkonten

Bei neu angelegten privaten Google-Play-Konten verlangt Google in der Regel zunächst einen **geschlossenen Test** (z. B. 12 Tester über 14 Tage am Stück), bevor der Produktions-Release freigeschaltet wird. Plane dafür idealerweise 2–3 Wochen ein und teste das Abo in diesem Zuge direkt mit Play-Lizenztestern.

## 5. Wichtige Play-Regel bei Open Source & Spenden

- **Keine** direkten „Buy Me a Coffee“- oder externen Spenden-/Zahlungslinks **innerhalb der Play-Store-App** einbauen (auf GitHub und der Projektseite ist das okay).
- Alle Pro-Funktionen innerhalb der Play-Store-Version laufen ordnungsgemäß über **Google Play Billing** (RevenueCat).
