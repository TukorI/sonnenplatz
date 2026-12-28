# Mitwirken

Vielen Dank für dein Interesse an SonnenPlatz.

## Entwicklungsumgebung

- Android Studio mit JDK 21
- Android SDK Platform 37
- Android-Gerät oder Emulator ab API 24

## Änderungen einreichen

1. Repository forkern und einen Feature-Branch erstellen.
2. Kleine, zusammenhängende Änderungen vornehmen.
3. Lokale Tests ausführen:

   ```bash
   ./gradlew testDebugUnitTest
   ./gradlew assembleDebug
   ```

4. Einen Pull Request mit kurzer Beschreibung, Testbericht und Screenshots öffnen.

## Hinweise

- Keine echten Standort-, Personen- oder Sensordaten als Testdaten speichern.
- Keine API-Schlüssel, Keystores oder persönlichen Daten committen.
- Berechnungen in `com.example.domain` möglichst durch JUnit-Tests abdecken.
- UI-Tests sollten bestehende Test-Tags wiederverwenden.
- Benutzertexte und Dokumentation bevorzugt auf Deutsch pflegen.
