# Konfiguration

Adventara trennt die Inhalte nach ihrem Zweck. So kannst du beispielsweise eine
Quest ändern, ohne die allgemeine Serverkonfiguration anzupassen.

| Datei oder Ordner  | Inhalt                           |
|--------------------|----------------------------------|
| `config.yml`       | Standardinhalte und Datenpflege  |
| `messages.yml`     | Benachrichtigungen und Sounds    |
| `quests/`          | Questdefinitionen                |
| `campaigns/`       | Kampagnendefinitionen            |
| `npcs.yml`         | NPCs und Positionen              |
| `dialogues/`       | Gespräche und Antworten für NPCs |
| `encounters/`      | Wellenkämpfe                     |
| `rewards.yml`      | Gegenstände als Questbelohnung   |
| [`areas.yml`](../quests/areas.md) | Gebiete für Quests und Encounter |
| `abilities.yml`    | Fähigkeitswerte nach Skill-Level |
| `xpcurve.yml`      | Levelkurve der Skills            |
| [`achievements.yml`](../achievements/overview.md) | Achievements und Bedingungen |

Kampagnen, NPCs, Dialoge, Encounter, Belohnungen, Gebiete und Achievements sind
[optional](general.md#optionale-dateien-und-ordner): Ein Server nur mit Quests braucht
diese Dateien nicht.

## YAML-Grundregeln

- Einrückungen bestehen aus Leerzeichen, nicht aus Tabulatoren.
- Groß- und Kleinschreibung ist bei Enum-Werten relevant.
- Ein Listeneintrag beginnt mit `-`.
- Texte mit Sonderzeichen können sicherheitshalber in Anführungszeichen stehen.
- IDs müssen exakt mit ihren Referenzen übereinstimmen.

Starte den Server nach Änderungen neu und prüfe die Konsole auf
Validierungsfehler.
