# Changelog

Alle nennenswerten Änderungen an **SonnenPlatz** werden in dieser Datei dokumentiert.

## [1.1.0] - Balkon-Überhang, PV 2.0, Berichts-Export & F-Droid Launch

### Neu
- **100 % Free & Open Source ohne Einschränkungen:** Alle Funktionen stehen direkt nach der Installation vollständig und dauerhaft zur Verfügung — ganz ohne Abos, ohne In-App-Käufe, ohne Kontozwang und komplett ohne `INTERNET`-Berechtigung.
  - **Umfassender Funktionsumfang:** Fenster-Scanner, 39 weltweite Städte + Breiten-/Längengrad-Regler, Live-Kamera-Overlay inkl. opt-in AR-Schnappschuss, 12-Monats-Sonnenprofil, Blend-Check, 10 Standardpflanzen + eigene Pflanzenprofile (bis zu 100), anpassbarer Balkon-PV-Rechner, Spot A vs. B Vergleich, Home-Screen-Widget, lokaler Orts-Speicher (bis zu 200 Räume), lokales JSON-Backup sowie mehrseitiger PDF- & PNG-Berichtsexport inkl. eigenem Berichtskopf und optionalem Fotoanhang.
- **Physikalisches Clear-Sky-Einstrahlungsmodell & Balkon-PV 2.0:** Berechnet Direkt- und Diffusstrahlung (Peak `W/m²`, Tagesdosis `kWh/m²`, optimale Neigung sowie 12-Monats-kWh-Ertragsgrafik für Wp, Neigung und Strompreis).
- **Opt-in AR-Schnappschuss & PDF-Fotoanhang:** Speichert auf aktiven Klick auf „Foto“ ein lokales Bild mit eingebrannten Sonnenbögen, Horizontlinie und Blend-Zeiten im App-Cache (zum direkten Teilen oder als optionale Fotoseite im PDF-Bericht).
- **Lokales JSON-Backup (SAF):** Vollständiger Export und Import von Orten, eigenen Pflanzen, Horizontprofilen und Einstellungen als JSON-Datei über die Android-Dateiauswahl.
- **Balkonüberdachung / Loggia-Beschattung (`40°–90°`):** Optionaler Regler für oben liegende Überstände (blockiert steile Sommer-Mittagssonne, sichtbar in Himmelskuppel und Kamera-AR-Overlay).
- **Dynamisches Kamera-FOV & Horizont-Editor außerhalb der Kamera:** Liest Sensorgröße und Brennweite direkt aus Camera2-Characteristics aus und ergänzt im Scanner einen Dialog zum Bearbeiten/Löschen einzelner Horizontpunkte ohne offene Kamera.
- **Wohnungs-Gruppierung & mehrseitiger PDF-Bericht:** Gespeicherte Räume lassen sich Wohnungen zuordnen, filtern und automatisch als gruppierte Seite 2 im PDF-Besichtigungsbericht exportieren.
- **Exakte IANA-Zeitzonen & Release-Optimierung:** Exakte Sommer-/Winterzeitumstellung via `java.time.ZoneId` (Core Library Desugaring), R8 Code-/Resource-Shrinking für Release-Builds sowie `versionCode 2` / `versionName 1.1.0`.
- **F-Droid- & IzzyOnDroid-Bereitstellung:** Saubere, reproduzierbare Release-APKs (`SonnenPlatz-v1.1.0.apk`) ohne Google-Abhängigkeiten, ohne Tracker und mit minimalen Berechtigungen (nur optionale Kamera).
- **Dokumentation & Nutzungsbedingungen:** Zweisprachige Nutzungsbedingungen (`TERMS.md`) und Datenschutzinformationen (`PRIVACY.md`) für 100 % Offline-Betrieb aktualisiert.

## [1.0.0] - Erste Veröffentlichung

### Neu
- **Fenster- & Balkon-Peiler:** Live-Sensor-Peilung (Kompass + Dachkanten-Neigung), Kompass-Unruhe-Hinweis zur 8er-Kalibrierung und manuelle Feinjustierung mit interaktiver Himmels- & Fensterkuppel.
- **Standort & Koordinaten ohne GPS:** 39 Städte (DACH, Europa & weltweit) mit Sofortsuche, manuellen Breiten- (`-60°..70°`) und Längengrad-Reglern (`-180°..180°`) sowie Südhalbkugel- und lokaler Zeitzonen-Unterstützung.
- **Live-Kamera-Overlay:** Projiziert Sonnenbögen (Heute, 21. Juni, 21. Dez), Horizontlinie, Roll-Wasserwaage, Einfrieren-Funktion, individuelles Mehrpunkt-Horizontprofil (`+ Horizont`) und Blend-Zeiten direkt über das Kamerabild — ohne Speicherung von Aufnahmen.
- **12-Monats-Sonnenprofil & Zeitreise:** Tageszeit-Simulation (04:00–22:00 Uhr) für *Heute*, *21. Juni*, *21. März* und *21. Dezember* sowie klickbare, TalkBack-freundliche Monatsübersicht.
- **Praxis-Analysen:**
  - *Schreibtisch & Monitor:* Blendrisiko-Einstufung, kritische Monate und Tipps zur Tisch-Ausrichtung.
  - *Zimmerpflanzen & Licht:* Bewertung von 10 gängigen Pflanzen inkl. Suche, Filtern (*Haustierfreundlich*, *Pflegeleicht*), Fensterabstand und Live-Luxmeter.
  - *Balkon-Solar (800 Wp):* Relatives Jahrespotenzial und Neigungstipps.
  - *Wohnungs-Check:* Gesamtwertung mit Winter-/Sommer-Durchschnitt.
- **Spot A vs. Spot B & Export:** Zwei Fenster/Räume speichern, direkt vergleichen und den Besichtigungs-Bericht samt 12-Monats-Grafik als **PDF oder PNG-Bild** teilen.
- **Home-Screen-Widget, Onboarding & Einstellungen:** Kompaktes Startbildschirm-Widget (*SonnenPlatz Heute*), 3-schrittige Einführung beim ersten Start sowie Einstellungs-Menü mit direkter Sprachwahl (System / DE / EN) und Daten-Reset.
- **Datenschutz & Open Source:** Komplett lokal, ohne Konto, ohne Werbung und ohne GPS-Berechtigung, unter MIT-Lizenz (`app.sonnenplatz`).
