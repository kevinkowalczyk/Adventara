# Erster Serverstart

## 1. Startprotokoll prüfen

Nach dem ersten Start sollte Adventara ohne Fehler geladen werden. Fehlerhafte
YAML-Syntax, unbekannte IDs und ungültige Verweise meldet Adventara in der
Serverkonsole. Behebe solche Meldungen, bevor Spieler den Server betreten.

## 2. Standardinhalte auswählen

Beim ersten Start kopiert Adventara die mitgelieferten Quests, Kampagnen, Dialoge,
Encounter, NPCs, Belohnungen und Achievements in den Plugin-Datenordner. Vorhandene Dateien bleiben bei späteren Starts erhalten,
damit eigene Änderungen nicht überschrieben werden. Ob die Standardinhalte
geladen werden, steuerst du in `config.yml`:

```yaml
default-content:
  enabled: true
```

Setze den Wert vor dem ersten produktiven Start auf `false`, wenn du nur eigene
Inhalte verwenden möchtest. Eigene Dateien werden weiterhin geladen. Dateien für
Inhalte, die du nicht nutzt, brauchst du nicht anzulegen; siehe
[Optionale Dateien und Ordner](../configuration/general.md#optionale-dateien-und-ordner).

## 3. Menüs öffnen

- `/adventara` (oder `/adv`) öffnet das Hauptmenü, `/adventara help` listet alle Befehle.
- `/quests` öffnet das Quest-Journal.
- `/skills` öffnet das Skillmenü.

Die Standardinhalte bieten neun unabhängige Quests und zwei kleine Kampagnen.
Starte eine Kampagne, um ihre beiden Aufgaben im Journal zu sehen. Für die
Annahme ist kein NPC-Gespräch nötig. Die
[Testanleitung](../guides/bundled-quests.md) beschreibt die Aufgaben und Orte.

## 4. Änderungen übernehmen

Bearbeite die Dateien nur bei gestopptem Server und starte ihn anschließend neu.
So ist eindeutig, welche Definitionen beim Start geladen und validiert wurden.
