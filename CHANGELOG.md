# Changelog

Alle nennenswerten Änderungen an **SonnenPlatz** werden in dieser Datei dokumentiert.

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
- **Optionale Pro-Module (Build-Flag):** Konfigurierbares Balkonkraftwerk (Wp/Neigung/Strompreis), erweiterter Orts-Speicher mit Notizen & Checkliste, eigene Pflanzenprofile und anpassbare Berichtsköpfe — im Standard-Release deaktiviert, per `-PproFeatures=true` aktivierbar.
- **Datenschutz & Open Source:** Komplett offline, ohne Konto, ohne Werbung, ohne `INTERNET`- und ohne GPS-Berechtigung, unter MIT-Lizenz (`app.sonnenplatz`).
