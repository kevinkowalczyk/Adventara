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
Eine Änderung von Titel oder Kategorie verändert keine Spielerzuordnung.
IDs nach Veröffentlichung nicht umbenennen; ein ID-Wechsel benötigt eine
explizite Datenmigration. Achievements sind einmalig und vergeben keine
impliziten Belohnungen.
