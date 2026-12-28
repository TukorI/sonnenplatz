# Bekannte Grenzen

- Sonnen- und Beleuchtungswerte sind vereinfachte Modellrechnungen und keine bautechnische Gutachter- oder Energieertragsberechnung.
- Die Horizontanalyse verwendet standardmäßig einen pauschalen Gegenüber-Horizontwinkel (optional verfeinerbar über selbst gesetzte Horizontpunkte im Kamera-Overlay oder direkt im Scanner-Horizont-Editor) sowie optional eine obere Loggia-/Balkonüberdachungs-Grenze, ersetzt aber keine 3D-Gebäudemodellierung.
- Jahreswerte basieren auf monatlich repräsentativen Tagen.
- Lux-Sensorwerte hängen von Sensorqualität, Kalibrierung und Geräteposition ab.
- Kompasswerte können durch Metall, elektrische Geräte oder Magnetfelder verfälscht werden.
- Das Kamerabild wird nicht gespeichert oder ausgewertet.
- Die Balkon-Solarbewertung ist eine orientierende Modellschätzung (Standard: 800-Wp-System).
- Die Sommerzeit-Umstellung nutzt für alle 39 Städte exakte IANA-Zeitzonenregeln (`java.time.ZoneId`); beim manuellen Verschieben des Längengrads bleibt die Zeitzone der gewählten Stadt aktiv.
