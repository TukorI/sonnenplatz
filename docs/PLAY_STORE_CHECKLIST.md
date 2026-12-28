# Google Play Store Checkliste

Alles, was du für die kostenlose Veröffentlichung von **SonnenPlatz** im Google Play Store brauchst — bereits so vorbereitet, dass du die Formulare in der Play Console direkt ausfüllen kannst.

## 1. Vor dem ersten Upload (wichtig!)

- [x] **Finale `applicationId`:** Auf `app.sonnenplatz` umgestellt (Google Play prüft die Einmaligkeit beim allerersten Upload; nach dem Upload ist sie nicht mehr änderbar).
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

## 3. Datenschutzerklärung & Datensicherheit (Data Safety)

- **Datenschutzerklärungs-URL:**
  `https://github.com/TukorI/sonnenplatz/blob/main/PRIVACY.md`
- **Data Safety Antworten:**
  - *Erfasst oder teilt deine App Nutzerdaten?* → **Nein**
  - *Werden alle erhobenen Daten verschlüsselt übertragen?* → entfällt (keine Datenübertragung / keine `INTERNET`-Berechtigung)
  - *Möglichkeit zur Datenlöschung anbieten?* → entfällt (keine Konten/Serverdaten)
- **Werbung:** **Nein**, enthält keine Werbung.
- **Zielgruppe:** Alle Altersgruppen (oder ab 13+, da Wohnungs-/Haushaltstool).
- **Berechtigungserklärung:** Nur `CAMERA` (optional, ausschließlich für lokale Live-Vorschau der Sonnenbögen; keine Speicherung oder Übertragung). **Keine** Standort- oder Speicherberechtigung.

## 4. Hinweis für neue persönliche Entwicklerkonten

Bei neu angelegten privaten Google-Play-Konten verlangt Google in der Regel zunächst einen **geschlossenen Test** (z. B. 12 Tester über 14 Tage am Stück), bevor der Produktions-Release freigeschaltet wird. Plane dafür also idealerweise 2–3 Wochen ein — in derselben Zeit kannst du bereits über **GitHub Releases** und **F-Droid** erste echte Nutzer und Feedback sammeln!

## 5. Wichtige Play-Regel bei Open Source & Spenden

- **Keine** direkten „Buy Me a Coffee“- oder Spenden-Links **innerhalb der Play-Store-App** einbauen (auf GitHub, der Website und in F-Droid ist das völlig okay).
- Wenn du später „SonnenPlatz Pro“ (mehr Speicherplätze, anpassbare PDF-Berichte) anbietest, muss die Bezahlung in der Play-Store-Version über **Google Play Billing** laufen.
