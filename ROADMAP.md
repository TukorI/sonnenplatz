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
- Duale Release-Architektur: Google Play Billing via RevenueCat (`src/play`) + F-Droid-kompatible Offline-Einmal-Freischaltung (`-PfossBuild=true`, `src/foss`)
- Balkonüberdachung/Loggia-Regler (`40°–90°`), dynamisches Kamera-FOV aus Camera2-Sensordaten, Horizont-Editor außerhalb der Kamera sowie Wohnungs-Gruppierung mit mehrseitigem PDF-Raumbericht und R8-Release-Optimierung (`v1.1`)

## Nächste Schritte

- Echte Geräte-Screenshots und Demo-Galerie in `docs/screenshots/` & `fastlane/metadata/android/` sowie Feature Graphic (`1024×500`)
- Signiertes GitHub-Release (`v1.1.0`)
- Einreichung auf F-Droid und im Google Play Store
