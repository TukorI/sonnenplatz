# Roadmap

## Erledigt

- Vollständige deutsche & englische Lokalisierung (`values/` & `values-en/`) inkl. In-App-Sprachwahl
- CI-Workflow für signierte Release-APKs über GitHub Secrets (inkl. Debug-Fallback)
- Kompass-Unruhe-Erkennung mit Kalibrierungshinweis sowie Kamera-Wasserwaage & Einfrieren-Funktion
- Individuelles Mehrpunkt-Horizontprofil (`+ Horizont`) im Kamera-Overlay
- 3-schrittiges Onboarding, Einstellungs-Menü & Home-Screen-Widget (*SonnenPlatz Heute*)
- Pflanzensuche & Filter (*Haustierfreundlich*, *Pflegeleicht*) sowie TalkBack-Beschriftungen im Jahres-Chart
- Erweiterte astronomische, Daten- und UI-Tests (inkl. Extrem-Breitengrade, Südhalbkugel, Längengrad-Versatz, Balkonüberdachung, IANA-DST & Compose-v2-Regel)
- 39 Städte (DACH, Europa & weltweit) mit exakten IANA-Zeitzonen (`java.time.ZoneId`), Sofortsuche sowie manueller Breiten- (`-60°..70°`) und Längengrad-Feinjustierung (`-180°..180°`) ohne Standortberechtigung
- 100 % Free & Open Source (MIT) ohne Abos, ohne In-App-Käufe und ohne `INTERNET`-Berechtigung
- Balkonüberdachung/Loggia-Regler (`40°–90°`), dynamisches Kamera-FOV aus Camera2-Sensordaten, Horizont-Editor außerhalb der Kamera sowie Wohnungs-Gruppierung mit mehrseitigem PDF-Raumbericht und R8-Release-Optimierung (`v1.1.0`)
- Physikalisches Clear-Sky-PV-Modell (`W/m²`, `kWh/m²`, 12-Monats-Ertragsgrafik), lokales JSON-Backup (SAF), opt-in AR-Schnappschuss mit PDF-Fotoanhang und durchgängige DE/EN-Lokalisierung (`v1.2.0`)

## Nächste Schritte

- Echte Geräte-Screenshots und Demo-Galerie in `docs/screenshots/` & `fastlane/metadata/android/` sowie Feature Graphic (`1024×500`)
- Signiertes GitHub-Release (`v1.2.0`)
- Einreichung bei IzzyOnDroid und im offiziellen F-Droid (`fdroiddata`)
