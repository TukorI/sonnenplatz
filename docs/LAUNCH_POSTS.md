# Community-Launch-Texte (Vorlagen)

Passe die Texte gerne etwas an deinen eigenen Ton an und füge 2–3 echte Screenshots (z. B. Kuppel, Kamera-Overlay, Spot-A/B-Vergleich) hinzu — Beiträge mit echten Fotos bekommen deutlich mehr Rückmeldungen.

> **Wichtig:** Immer zuerst die jeweiligen Subreddit-/Forum-Regeln zu Eigenprojekten prüfen. Am besten ehrlich, kurz und ohne Werbesprech posten.

---

## 1. Wohnungs- & Umzugs-Communities (`r/wohnen`, `r/de`, Foren)

**Titel:** Ich habe eine kostenlose, komplett offline Android-App gebaut, mit der man bei Wohnungsbesichtigungen Sonne, Winterlicht & Blendung am Fenster prüfen kann

**Text:**
> Hallo zusammen,
>
> bei Wohnungsbesichtigungen (vor allem im Sommer oder bei bewölktem Himmel) habe ich mich oft gefragt: *Kommt im Winter überhaupt noch Sonne ins Wohnzimmer, oder blockiert das Nachbargebäude alles?*
>
> Deshalb habe ich **SonnenPlatz** als kleines Open-Source-Hobbyprojekt für Android (MIT-Lizenz) gebaut:
> - Smartphone ans Fenster halten → Kompass & Dachkanten-Winkel messen (oder manuell einstellen)
> - Live-Kamera-Overlay zeigt den Sonnenbogen (Heute, 21. Juni, 21. Dez) und Blend-Zeiten direkt über dem Nachbardach
> - 12-Monats-Sonnenprofil & Schreibtisch-Blendcheck
> - Spot A vs. Spot B Vergleich mit PDF-/PNG-Export für die Besichtigung
>
> Die App ist **komplett offline, ohne Konto, ohne Werbung und ohne GPS-Berechtigung** (39 Städte weltweit mit Suche sowie Breiten- & Längengrad-Regler wählt man einfach manuell).
>
> Quellcode & Release: https://github.com/TukorI/sonnenplatz
>
> *(Hinweis: Die Werte sind Modellrechnungen für einen guten Orientierungswert.)* Würde mich sehr über ehrliches Feedback freuen — was fehlt euch bei Besichtigungen am meisten?

---

## 2. Zimmerpflanzen-Communities (`r/zimmerpflanzen`, `r/houseplants` EN)

**Titel (DE):** Kostenlose Offline-App (Open Source) zum Checken von Fensterlicht, Lux & Pflanzenabstand

**Text (DE):**
> Hey zusammen,
>
> ich habe für mich eine werbefreie Android-App (**SonnenPlatz**) entwickelt, um einzuschätzen, wie viel echte Sonne ein Fenster über das ganze Jahr abbekommt — inklusive Live-Luxmeter (über den Lichtsensor vom Handy) und Abstands-Check für 10 gängige Zimmerpflanzen (z. B. Monstera, Bogenhanf, Calathea, Efeutute, Basilikum) samt Suche und Filtern (*Haustierfreundlich*, *Pflegeleicht*).
>
> Komplett offline, ohne Account und ohne Tracking: https://github.com/TukorI/sonnenplatz
>
> Welche Pflanzenprofile würdet ihr euch als Nächstes wünschen?

**Title (EN — `r/houseplants`):** I built a free, offline, open-source Android app to check window sunlight across the year, lux readings & plant distance

**Text (EN):**
> Hi everyone!
>
> I made **SonnenPlatz** (MIT license, Android) to estimate how much direct sun a window actually gets from winter to summer — including opposite-building shading, a live camera sun-arc overlay, ambient lux reading, and distance suggestions for 10 common houseplants (Monstera, Snake Plant, Pothos, Calathea, Fiddle Leaf Fig, etc.).
>
> No ads, no account, no internet permission, no GPS required. Available in English & German.
>
> Repo & APK: https://github.com/TukorI/sonnenplatz
>
> I'd love to hear which plants or features would make it more useful for you!

---

## 3. Balkonkraftwerk-Communities (`r/Balkonkraftwerk`, Akkudoktor-Forum)

**Titel:** Kleine Open-Source-Android-App zum schnellen Vor-Ort-Check von Ausrichtung, Dachkanten-Schatten & relativem Balkon-PV-Potenzial

**Text:**
> Hallo zusammen,
>
> wer vor dem Kauf eines Balkonkraftwerks kurz prüfen will, wie stark das gegenüberliegende Haus oder ein Winkel die tiefstehende Wintersonne frisst: Ich habe **SonnenPlatz** (Open Source, MIT, Android) gebaut.
>
> Man peilt kurz die Dachkante an (auch per Live-Kamera-Sonnenbogen für Juni/Dezember) und sieht sofort:
> - direkte Sonnenstunden im 12-Monats-Verlauf
> - grobe Orientierung für ein 800-Wp-Balkonkraftwerk (% vom unverschatteten Süd-Optimum)
> - Vergleich von zwei Montagespots (A vs. B) inkl. PDF/PNG-Export
>
> Läuft komplett offline ohne Konto/Werbung: https://github.com/TukorI/sonnenplatz
>
> Hinweis: Bewusst nur eine schnelle, orientierende Modellrechnung — ersetzt natürlich kein PVGIS für die Detailplanung, hilft aber direkt auf dem Balkon. Feedback zur Einschätzung & Verschattung ist sehr willkommen!

---

## 4. Open-Source- / Android-Communities (`r/fossdroid`, `r/androidapps`, Mastodon)

**Title:** [OC] SonnenPlatz – Offline, privacy-first sun path, glare, plant light & balcony solar scanner (MIT, no GPS/internet)

**Text:**
> Hi all,
>
> Sharing **SonnenPlatz**, a free & open-source Android app (Kotlin + Jetpack Compose, MIT license) built with zero tracking, zero ads, no account, no `INTERNET` permission, and no GPS permission.
>
> **What it does:**
> - Window & balcony aiming with compass + tilt sensors (or manual calibration), plus 39 global cities and latitude/longitude sliders
> - Live CameraX overlay projecting seasonal sun arcs (today, Jun 21, Dec 21), horizon/roofline, level guide, freeze lock, custom horizon profile (`+ Horizon`), and glare hours (nothing is saved)
> - 12-month sun profile + interactive time scrubber
> - Desk glare check, 10 searchable/filtered houseplant profiles (+ ambient lux sensor), relative 800 Wp balcony solar estimate
> - Spot A/B comparison with local PDF/PNG report sharing, home-screen widget & German/English localization
>
> GitHub: https://github.com/TukorI/sonnenplatz
>
> *(F-Droid submission is prepared as the next step.)* Happy to hear any feedback, bug reports, or PRs!
