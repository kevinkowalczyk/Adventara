# Achievements

In `achievements.yml` definierst du Achievements unter einem eindeutigen
Schlüssel:

```yaml
achievements:
  QUEST_HUNTER:
    title: "Quest Hunter"
    description: "You completed 5 quests"
    rank: GOLD
    requirement:
      type: QUEST_COMPLETED
      amount: 5
```

## Ränge

`BEGINNER`, `BRONZE`, `SILVER`, `GOLD`, `DIAMOND`

## Unterstützte Bedingungen

- `QUEST_COMPLETED` – beliebige abgeschlossene Quests
- `FIGHTING_QUEST_COMPLETED` – abgeschlossene Kampfquests
- `WOOD_QUEST_COMPLETED` – abgeschlossene holzbezogene Quests

`amount` bestimmt die erforderliche Anzahl. Der Schlüssel unter `achievements`
sollte nach der Veröffentlichung stabil bleiben.

## Stabile IDs und Darstellung

Der YAML-Schlüssel ist die ID, nicht der Anforderungstyp. Die bisherigen IDs
`WOODCUTTING_MASTER`, `MONSTER_HUNTER` und `QUEST_HUNTER` bleiben unverändert.
Insbesondere zählt `MONSTER_HUNTER` weiterhin abgeschlossene Fighting-Quests.

`category` gruppiert die Anzeige (Standard für alte Dateien: `Quests`),
`rank` beschreibt den Rang und `sort-order` die Reihenfolge innerhalb der
Kategorie. Danach sortiert die Registry nach Rang, Titel und ID.
`requirement.type` bestimmt die fachliche Quelle, `target` deren Ziel und
`amount` eine positive Ganzzahlschwelle. Für die bisherigen Gesamtzähler
ist `target: "*"` der Standard.

Neue IDs können dieselbe Quelle mit unterschiedlichen Schwellen nutzen:

```yaml
achievements:
  quest_beginner:
    title: Quest Beginner
    description: Complete five quests
    category: Quests
    rank: BRONZE
    sort-order: 10
    requirement: {type: QUEST_COMPLETED, target: "*", amount: 5}
  quest_expert:
    title: Quest Expert
    description: Complete twenty five quests
    category: Quests
    rank: GOLD
    sort-order: 20
    prerequisites: [quest_beginner]
    requirement: {type: QUEST_COMPLETED, target: "*", amount: 25}
```

Voraussetzungen müssen vorhandene IDs referenzieren und dürfen keine Zyklen
bilden. Doppelte IDs und ungültige Pflichtfelder werden beim Laden abgewiesen.
Beim Start werden zunächst rohe Konfigurationsobjekte eingelesen. Anschließend
prüft der Validator die gesamte Datei, einschließlich vorhandener Quest- und
Kampagnen-IDs und verfügbarer Fortschrittsquellen. Erst danach werden typisierte
Domain-Objekte erzeugt. Semantische Fehler werden zusammen mit Achievement-ID und
Feldpfad gesammelt ausgegeben, zum Beispiel
`achievements.quest_beginner.requirement.target: unknown quest ID missing_quest`.
Bei einem Fehler wird die Plugin-Initialisierung abgebrochen. Ungültige
YAML-Strukturen, doppelte Schlüssel sowie Dezimalzahlen oder zu große Ganzzahlen
werden bereits beim Einlesen abgewiesen. `amount` und `sort-order` müssen in den
Wertebereich eines Java-`int` passen.

Eine Änderung von Titel oder Kategorie verändert keine Spielerzuordnung.
IDs nach Veröffentlichung nicht umbenennen; ein ID-Wechsel benötigt eine
explizite Datenmigration. Achievements sind einmalig und vergeben keine
impliziten Belohnungen.

## Weitere Quellen und Ziele

| Typ | Einheit / Quelle | Ziel |
| --- | --- | --- |
| `QUEST_COMPLETED` | Unterschiedliche abgeschlossene Quests; Queststatus | `*` oder konkrete Quest-ID (`amount: 1`) |
| `QUEST_CATEGORY_COMPLETED` | Unterschiedliche abgeschlossene Quests einer Kategorie; Queststatus | `FARMING`, `FIGHTING`, `EXPLORATION` |
| `FIGHTING_QUEST_COMPLETED` | Unterschiedliche Fighting-Quests; Queststatus | `*` |
| `WOOD_QUEST_COMPLETED` | Unterschiedliche Quests mit WOOD-Fortschrittsziel; Queststatus | `*` |
| `CAMPAIGN_COMPLETED` | Unterschiedliche abgeschlossene Kampagnen; Kampagnenstatus | `*` oder konkrete Kampagnen-ID (`amount: 1`) |
| `SKILL_LEVEL` | Aktuelles Level; Skill-Cache | `MINING`, `WOODCUTTING`, `COMBAT`, `FARMING` |
| `STRUCTURE_DISCOVERED` | Unterschiedliche Kombinationen aus Welt, Typ und Struktur-Key; Entdeckungs-Cache | `*`, `VILLAGE`, `ANCIENT_CITY` |
| `BLOCK_BROKEN` | Dauerhafter Zähler zulässiger Abbauaktionen | `*` oder Block-/Ernte-Ziel aus `QuestTargetType`, etwa `STONE` oder `WOOD` |
| `ENTITY_KILLED` | Dauerhafter Zähler zugeordneter Kills | `*` oder Entity-Ziel aus `QuestTargetType`, etwa `GOBLIN` oder `DRAGON` |

Ziele verwenden die fachlichen Mapping-Namen, beispielsweise `GOBLIN` für
Zombies. Block- und Entity-Ziele sind getrennte Mengen. Spielerplatzierte,
unbekannt klassifizierte und abgebrochene Blockaktionen erzeugen keine
zulässigen Abbauereignisse. Ein Tod ohne zugeordneten Spieler erzeugt keinen
Kill-Fortschritt. Zwei echte Aktionen zählen unabhängig voneinander.

Nur Block-/Kill-Statistiken werden zusätzlich gespeichert; deren Schlüssel
besteht aus Typ und Ziel, unabhängig von Achievement-ID und Schwelle.
Erfolge werden nach dem vollständigen Spieler-Load sowie auf relevante
Ereignisse automatisch geprüft. Die GUI zeigt den gespeicherten Status,
auch wenn eine später geänderte Schwelle oder ein sinkender Quellwert die
Anforderung nicht mehr erfüllt. Entfernte Definitionen löschen keine historischen
Freischaltungen.

Bestehende Dateien im Plugin-Datenverzeichnis werden nicht überschrieben.
Neue Beispiele aus der gebündelten `achievements.yml` bei Bedarf ergänzen.
