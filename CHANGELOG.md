# Changelog

Alle nennenswerten Änderungen an **SonnenPlatz** werden in dieser Datei dokumentiert.

## [1.1.0] - SonnenPlatz Pro & Google Play Billing

### Neu
- **SonnenPlatz Pro (Einzel-Entitlement `pro`):** Schlanke Free-vs.-Pro-Aufteilung mit Monats- und Jahresabo über **Google Play Billing** und **RevenueCat** — komplett ohne Login-Pflicht dank anonymer App-User-IDs (`$RCAnonymousID`).
  - **Weiterhin kostenlos:** Fenster-Scanner, 39 weltweite Städte + Breiten-/Längengrad-Regler, Live-Kamera-Overlay, 12-Monats-Sonnenprofil, Blend-Check, 10 Standardpflanzen, 800-Wp-Balkon-Solar, Spot A vs. B Vergleich, Home-Screen-Widget und bis zu **2 gespeicherte Orte** im Orts-Speicher.
  - **Pro-Vorteile:** Unbegrenzter Orts-Speicher, PDF-/PNG-Berichtsexport inkl. eigenem Berichtskopf sowie individueller Balkon-PV-Rechner (€/Jahr) und eigene Pflanzenprofile.
- **Kontextbezogene Paywall (`ProPaywallSheet`):** Zeigt die 3 wichtigsten Pro-Vorteile, dynamisch aus dem Play Store geladene Preise (inkl. automatischer Jahres-Ersparnis- & Testphasen-Anzeige), *„Käufe wiederherstellen“* sowie direkte Links zu [PRIVACY.md](PRIVACY.md) und [TERMS.md](TERMS.md).
- **Nahtlose Fortsetzung & Daten-Erhalt:** Auslösende Pro-Aktionen (z. B. Export oder 3. Ort speichern) laufen nach erfolgreichem Kauf direkt weiter; bei Abo-Ablauf bleiben lokal gespeicherte Orte und Pflanzen zum Ansehen und Löschen erhalten.
- **Lokaler Test-Modus & Debug-Fallback:** Ohne hinterlegten `REVENUECAT_ANDROID_API_KEY` lassen sich Paywall, Kauf und Wiederherstellung im Debug-Build direkt testen (inkl. Pro-Status-Karte und Switch in den Einstellungen).
- **F-Droid-kompatible Einmal-Freischaltung (`-PfossBuild=true`):** Separates `src/foss`-Modul ganz ohne Google Play Billing, ohne RevenueCat und ohne `INTERNET`-Berechtigung — Pro lässt sich dort dauerhaft kostenlos offline freischalten (inkl. angepasster `FDROID_RELEASE.md`).
- **Balkonüberdachung / Loggia-Beschattung (`40°–90°`):** Optionaler Regler für oben liegende Überstände (blockiert steile Sommer-Mittagssonne, sichtbar in Himmelskuppel und Kamera-AR-Overlay).
- **Dynamisches Kamera-FOV & Horizont-Editor außerhalb der Kamera:** Liest Sensorgröße und Brennweite direkt aus Camera2-Characteristics aus und ergänzt im Scanner einen Dialog zum Bearbeiten/Löschen einzelner Horizontpunkte ohne offene Kamera.
- **Wohnungs-Gruppierung & mehrseitiger PDF-Bericht:** Gespeicherte Räume lassen sich Wohnungen zuordnen, filtern und automatisch als gruppierte Seite 2 im PDF-Besichtigungsbericht exportieren.
- **Exakte IANA-Zeitzonen & Release-Optimierung:** Exakte Sommer-/Winterzeitumstellung via `java.time.ZoneId` (Core Library Desugaring), R8 Code-/Resource-Shrinking für Release-Builds sowie `versionCode 2` / `versionName 1.1`.
- **Nutzungsbedingungen (`TERMS.md`):** Zweisprachige Nutzungsbedingungen (DE/EN) ergänzt und `PRIVACY.md` für Play- vs. F-Droid-Variante präzisiert.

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
