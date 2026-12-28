# Roadmap

## Erledigt

- Vollständige deutsche & englische Lokalisierung (`values/` & `values-en/`) inkl. In-App-Sprachwahl
- CI-Workflow für signierte Release-APKs über GitHub Secrets (inkl. Debug-Fallback)
- Kompass-Unruhe-Erkennung mit Kalibrierungshinweis sowie Kamera-Wasserwaage & Einfrieren-Funktion
- Individuelles Mehrpunkt-Horizontprofil (`+ Horizont`) im Kamera-Overlay
- 3-schrittiges Onboarding, Einstellungs-Menü & Home-Screen-Widget (*SonnenPlatz Heute*)
- Pflanzensuche & Filter (*Haustierfreundlich*, *Pflegeleicht*) sowie TalkBack-Beschriftungen im Jahres-Chart
- Erweiterte astronomische, Daten- und UI-Tests (inkl. Extrem-Breitengrade, Südhalbkugel, Längengrad-Versatz & Compose-v2-Regel)
- 39 Städte (DACH, Europa & weltweit) mit Sofortsuche sowie manueller Breiten- (`-60°..70°`) und Längengrad-Feinjustierung (`-180°..180°`) ohne Standortberechtigung
- Optionale Pro-Erweiterungen per Build-Flag (`-PproFeatures=true`: Balkon-PV-Rechner, erweiterter Orts-Speicher mit Notizen/Checkliste, eigene Pflanzenprofile, anpassbare PDF-/PNG-Berichtsköpfe)

## Nächste Schritte

- Echte Screenshots und Demo-Galerie in `docs/screenshots/` & `fastlane/metadata/android/`
- Erstes signiertes GitHub-Release (`v1.0.0`)
- Einreichung auf F-Droid und im Google Play Store

## Langfristig

- Optionale Einmalkauf-Freischaltung (Play Billing) in einer separaten Play-Release-Variante
