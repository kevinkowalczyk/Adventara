# Erster Serverstart

## 1. Startprotokoll prüfen

Nach dem ersten Start sollte Adventara ohne Fehler geladen werden. Fehlerhafte
YAML-Syntax, unbekannte IDs oder ungültige Verweise werden in der
Serverkonsole gemeldet. Behebe solche Meldungen, bevor Spieler den Server
betreten.

## 2. Standardinhalte auswählen

Adventara kann Beispielquests und Beispielkampagnen in den Datenordner kopieren.
Das lässt sich in `config.yml` steuern:

```yaml
default-content:
  enabled: true
```

Setze den Wert vor dem ersten produktiven Start auf `false`, wenn du nur eigene
Inhalte verwenden möchtest. Eigene Dateien in `quests/` und `campaigns/`
werden weiterhin geladen.

## 3. Menüs öffnen

- `/quests` öffnet das Questmenü.
- `/skills` öffnet das Skillmenü.

Die mitgelieferte Kampagne „The Ashwood Alarm“ dient als zusammenhängendes
Beispiel für Ziele, Voraussetzungen und Belohnungen.

## 4. Änderungen übernehmen

Bearbeite die Dateien nur bei gestopptem Server und starte ihn danach neu. So
ist eindeutig, welche Definitionen beim Start geladen und validiert wurden.
