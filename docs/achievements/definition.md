# Aufbau der Achievement-Datei

Alle Achievements stehen in einer gemeinsamen `achievements.yml` unter
`achievements`. Der Schlüssel jedes Eintrags ist seine eindeutige, stabile ID.
Er ist unabhängig von Bedingungstyp, Rang und sichtbarem Titel.

```yaml
achievements:
  QUEST_HUNTER:
    title: Quest Hunter
    description: Complete five quests
    category: Quests
    rank: GOLD
    sort-order: 10
    requirement:
      type: QUEST_COMPLETED
      target: "*"
      amount: 5

  QUEST_EXPERT:
    title: Quest Expert
    description: Complete twenty five quests
    category: Quests
    rank: DIAMOND
    sort-order: 20
    prerequisites:
      - QUEST_HUNTER
    requirement:
      type: QUEST_COMPLETED
      target: "*"
      amount: 25
```

## Felder

| Feld | Pflicht | Bedeutung |
| --- | --- | --- |
| Achievement-ID | ja | Eindeutiger, nicht leerer Schlüssel unter `achievements` |
| `title` | ja | Nicht leerer sichtbarer Name |
| `description` | ja | Nicht leere sichtbare Beschreibung |
| `category` | nein | Frei wählbare, nicht leere Anzeigekategorie; Standard `Quests` |
| `rank` | ja | `BEGINNER`, `BRONZE`, `SILVER`, `GOLD` oder `DIAMOND` |
| `sort-order` | nein | Ganzzahl für die Reihenfolge innerhalb der Kategorie; Standard `0` |
| `requirement` | ja | Eine Bedingung mit Typ, Ziel und Schwelle |
| `requirement.type` | ja | Einer der [Bedingungstypen](./requirements.md) |
| `requirement.target` | abhängig vom Typ | Ein [zulässiges Target](./targets.md); bei fehlender Angabe gilt `*` |
| `requirement.amount` | ja | Positive Ganzzahl; bei konkreter Quest- oder Kampagnen-ID genau `1` |
| `prerequisites` | nein | Liste von Achievement-IDs, die bereits freigeschaltet sein müssen |

Die Darstellung sortiert nach Kategorie, `sort-order`, Rang, Titel und ID.
`category` ist ein frei wählbarer Anzeigetext. Das Target von
`QUEST_CATEGORY_COMPLETED` verwendet dagegen einen festen Quest-Typ.

## Voraussetzungen

Alle Einträge unter `prerequisites` gelten gemeinsam. Die IDs müssen in derselben
Achievement-Datei existieren. Selbstreferenzen und Zyklen sind ungültig:
Ein Achievement darf sich nicht direkt oder über andere Einträge voraussetzen.
Lässt du `prerequisites` weg, gibt es keine Voraussetzungen.

## Validierung beim Start

Adventara liest zunächst rohe Konfigurationsobjekte ein und prüft anschließend
die gesamte Datei. Erst nach erfolgreicher Validierung werden typisierte
Domain-Objekte erstellt. Geprüft werden Pflichtfelder, Enum-Werte, Schwellen,
passende Targets, vorhandene Quest- und Kampagnen-IDs, verfügbare
Fortschrittsquellen sowie Achievement-Voraussetzungen und Zyklen.

Der Mapper erzeugt für jede gültige Bedingung einen konkreten Requirement-Typ.
`QUEST_COMPLETED` mit `target: "*"` wird beispielsweise zu
`QuestRequirements.Completed`, eine konkrete Quest-ID dagegen zu
`QuestRequirements.SpecificQuest`. Die Bedingungen prüfen anschließend vorbereitete
Messwerte in einem unveränderlichen `AchievementContext`. Das ändert weder das
YAML-Format noch die zulässigen Typen und Targets. Die Trennung von Messung und
Bedingungsprüfung beschreibt die
[Achievement-Architektur](../architecture/achievements.md#requirement-evaluation).

Semantische Fehler werden gesammelt mit Achievement-ID und Feldpfad ausgegeben,
zum Beispiel:

```text
achievements.QUEST_HUNTER.requirement.target: unknown quest ID missing_quest
```

Ungültige YAML-Strukturen, doppelte Schlüssel, Dezimalzahlen und zu große
Ganzzahlen werden bereits beim Einlesen abgewiesen. `amount` liegt zwischen
`1` und `2147483647`; `sort-order` zwischen `-2147483648` und `2147483647`.
Bei einem Fehler wird die Plugin-Initialisierung abgebrochen. Starte den Server
nach Änderungen neu und prüfe die Konsole.
