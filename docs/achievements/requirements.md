# Bedingungstypen

`requirement.type` bestimmt, welcher Spielerfortschritt gemessen wird.
`target` grenzt die Quelle ein und `amount` legt die notwendige Schwelle fest.
Typen und Enum-Targets werden exakt in Großbuchstaben geschrieben.

## Verfügbare Typen

| Typ                        | Gemessener Fortschritt                                                          | Zulässiges Target                            |
|----------------------------|---------------------------------------------------------------------------------|----------------------------------------------|
| `QUEST_COMPLETED`          | Anzahl unterschiedlicher abgeschlossener Quests                                 | `*` oder vorhandene Quest-ID                 |
| `QUEST_CATEGORY_COMPLETED` | Anzahl unterschiedlicher abgeschlossener Quests eines Quest-Typs                | `FARMING`, `FIGHTING`, `EXPLORATION`         |
| `FIGHTING_QUEST_COMPLETED` | Anzahl unterschiedlicher abgeschlossener Kampfquests                            | ausschließlich `*`                           |
| `WOOD_QUEST_COMPLETED`     | Anzahl unterschiedlicher abgeschlossener Quests mit einem `minecraft:logs`-Tagziel | ausschließlich `*`                           |
| `CAMPAIGN_COMPLETED`       | Anzahl unterschiedlicher abgeschlossener Kampagnen                              | `*` oder vorhandene Kampagnen-ID             |
| `SKILL_LEVEL`              | Aktuelles Level eines Skills                                                    | `MINING`, `WOODCUTTING`, `COMBAT`, `FARMING` |
| `STRUCTURE_DISCOVERED`     | Anzahl unterschiedlicher entdeckter Strukturen                                  | `*`, `VILLAGE`, `ANCIENT_CITY`               |
| `BLOCK_BROKEN`             | Dauerhafter Zähler zulässiger Blockabbau- und Ernteaktionen                     | `*`, Blockschlüssel oder `#Block-Tag`          |
| `ENTITY_KILLED`            | Dauerhafter Zähler von Kills, die dem Spieler zugeordnet sind                   | `*` oder ein lebender Entity-Schlüssel                |

Alle Block- und Kreaturenwerte stehen in der [Target-Referenz](./targets.md).
Ein konkretes Quest- oder Kampagnen-Target verlangt `amount: 1`. Bei den anderen
Typen ist jede positive Ganzzahlschwelle erlaubt. Skill-Level werden als Level
verglichen; `amount: 10` bedeutet dort mindestens Level 10.

## YAML-Beispiele

Die folgenden Einträge zeigen alle neun Typen. Die konkrete Quest-ID
`timber_for_the_barricades` und Kampagnen-ID `ashwood` sind Beispiele und müssen
vor der Verwendung durch vorhandene IDs ersetzt oder entsprechend definiert
werden. Du kannst diese Einträge unter `achievements` in deine Datei übernehmen.

```yaml
achievements:
  FIRST_QUEST:
    title: First Quest
    description: Complete Timber for the Barricades
    rank: BRONZE
    requirement:
      type: QUEST_COMPLETED
      target: timber_for_the_barricades
      amount: 1
  FARMING_QUESTS:
    title: Farming Quests
    description: Complete five farming quests
    rank: SILVER
    requirement:
      type: QUEST_CATEGORY_COMPLETED
      target: FARMING
      amount: 5
  FIGHTING_QUESTS:
    title: Fighting Quests
    description: Complete five fighting quests
    rank: SILVER
    requirement:
      type: FIGHTING_QUEST_COMPLETED
      target: '*'
      amount: 5
  WOOD_QUESTS:
    title: Wood Quests
    description: Complete five quests with a wood objective
    rank: SILVER
    requirement:
      type: WOOD_QUEST_COMPLETED
      target: '*'
      amount: 5
  ASHWOOD_COMPLETE:
    title: Ashwood Complete
    description: Complete the Ashwood campaign
    rank: GOLD
    requirement:
      type: CAMPAIGN_COMPLETED
      target: ashwood
      amount: 1
  MINING_APPRENTICE:
    title: Mining Apprentice
    description: Reach mining level ten
    rank: BRONZE
    requirement:
      type: SKILL_LEVEL
      target: MINING
      amount: 10
  VILLAGE_EXPLORER:
    title: Village Explorer
    description: Discover three different villages
    rank: SILVER
    requirement:
      type: STRUCTURE_DISCOVERED
      target: VILLAGE
      amount: 3
  STONE_BREAKER:
    title: Stone Breaker
    description: Break one hundred natural stone blocks
    rank: BRONZE
    requirement:
      type: BLOCK_BROKEN
      target: minecraft:stone
      amount: 100
  GOBLIN_HUNTER:
    title: Goblin Hunter
    description: Defeat twenty five goblins
    rank: SILVER
    requirement:
      type: ENTITY_KILLED
      target: minecraft:zombie
      amount: 25
```

## Was zählt als Fortschritt?

Für Quest- und Kampagnenabschlüsse zählt jede ID einmal. Bei Entdeckungen ist die
Kombination aus Welt, Strukturtyp und Struktur-Key entscheidend. Ein weiterer
Besuch derselben Struktur erhöht den Zähler nicht.

Block- und Kill-Zähler zählen dagegen einzelne zulässige Aktionen. Zwei echte
Aktionen zählen unabhängig voneinander. Spielerplatzierte, unbekannt
klassifizierte oder abgebrochene Blockaktionen erzeugen keinen Fortschritt.
Bei Pflanzen mit Wachstumsstadien zählen nur vollständig ausgewachsene Pflanzen.
Ein Tod ohne zugeordneten Spieler erhöht keinen Kill-Zähler.

Nur Block- und Kill-Statistiken werden als zusätzliche Achievement-Zähler
persistiert. Die anderen Typen verwenden die bestehenden Spielerdaten ihrer
jeweiligen Quelle.
