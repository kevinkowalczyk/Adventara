# Konfiguration

Adventara trennt Inhalte nach Verantwortlichkeit. Dadurch kann beispielsweise
eine Quest geändert werden, ohne die allgemeine Serverkonfiguration zu
berühren.

| Datei oder Ordner | Inhalt |
| --- | --- |
| `config.yml` | Standardinhalte und Datenpflege |
| `messages.yml` | Benachrichtigungen und Sounds |
| `quests/` | Questdefinitionen |
| `campaigns/` | Kampagnendefinitionen |
| `npcs.yml` | NPCs und Positionen |
| `abilities.yml` | Fähigkeitswerte nach Skill-Level |
| `xpcurve.yml` | Levelkurve der Skills |
| `achievements.yml` | Achievements und Bedingungen |

## YAML-Grundregeln

- Einrückungen bestehen aus Leerzeichen, nicht aus Tabulatoren.
- Groß- und Kleinschreibung ist bei Enum-Werten relevant.
- Ein Listeneintrag beginnt mit `-`.
- Texte mit Sonderzeichen können sicherheitshalber in Anführungszeichen stehen.
- IDs müssen exakt mit ihren Referenzen übereinstimmen.

Nach Änderungen sollte der Server neu gestartet und die Konsole auf
Validierungsfehler geprüft werden.
