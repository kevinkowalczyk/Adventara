# Objectives und Ziele

Objectives beschreiben, was ein Spieler für eine Quest tun muss. Jedes Ziel hat
seinen eigenen Fortschritt. Die Quest wird `READY`, sobald alle Ziele erfüllt sind.
Mit dem Pflichtfeld `type` legst du fest, welche Aktion zählt:

| Typ | Was der Spieler tun muss |
| --- | --- |
| `BLOCK_BREAK` | einen bestimmten Block oder Blöcke einer Tag-Gruppe abbauen |
| `ENTITY_KILL` | einen bestimmten Minecraft-Gegnertyp besiegen |
| `DISCOVER_STRUCTURE` | eine unterstützte Struktur entdecken |
| `DELIVERY` | Gegenstände bei einem NPC abgeben |

`key` ist der dauerhafte Schlüssel des Ziels innerhalb der Quest. `title` ist
sein sichtbarer Name. `amount` gibt die benötigte Anzahl an und muss positiv sein.
Schreibe den Typ immer ausdrücklich hin; es gibt keinen Standardtyp.

## Einen bestimmten Block abbauen

```yaml
objectives:
  - key: quarry_stone
    title: Mine Stone for the Watchtower
    type: BLOCK_BREAK
    target: minecraft:stone
    amount: 24
```

Dieses Ziel zählt ausschließlich Stein. Granit, Andesit und Bruchstein zählen
nicht dafür. Verwende den vollständigen Minecraft-Schlüssel in Kleinbuchstaben,
beispielsweise `minecraft:oak_log` oder `minecraft:wheat`. Du kannst alle auf
deinem Server vorhandenen Blocktypen verwenden; eine fest vorgegebene Liste
von Adventara-Zielnamen ist nicht erforderlich.

Ein Gegenstand wie `minecraft:diamond_sword` ist kein Blockziel. Luft zählt
ebenfalls nicht als Ziel. Denke bei der Auswahl an die Spielbarkeit: Bedrock
ist zwar ein Block, lässt sich im gewöhnlichen Survival-Spiel aber nicht abbauen.

Die bisherigen Abbauregeln bleiben bestehen: Beim regulären Abbau zählen keine
vom Spieler platzierten Blöcke. Pflanzen wie Weizen zählen erst, wenn sie voll
ausgewachsen sind. Das Questziel verändert keine Skill-XP; auch ein Block ohne
Skill-Belohnung kann für die Quest zählen.

## Mehrere Blockarten mit einem Tag zusammenfassen

Ein Minecraft-Tag fasst mehrere Blocktypen zusammen. Mit `tag` statt `target`
kannst du beispielsweise verschiedene Holzarten gemeinsam zählen:

```yaml
objectives:
  - key: gather_timber
    title: Gather Logs for the Barricades
    type: BLOCK_BREAK
    tag: minecraft:logs
    amount: 16
  - key: gather_iron
    title: Mine Iron Ore
    type: BLOCK_BREAK
    tag: minecraft:iron_ores
    amount: 8
```

`minecraft:logs` zählt die im Tag enthaltenen Stämme und Holzvarianten.
`minecraft:iron_ores` zählt normales Eisenerz und Tiefenschiefer-Eisenerz.
Welche Blöcke ein Tag enthält, wird von deiner Minecraft-Version und deinen
Datapacks bestimmt. Verwende einen vorhandenen **Block-Tag**, keinen Item-Tag.

Ein Blockziel benötigt genau eines der Felder `target` oder `tag`. Für Questziele
steht vor dem Tag kein `#`: Schreibe `tag: minecraft:logs`.
Nach Änderungen an Datapacks starte den Server neu, damit die von Adventara
beim Start erfassten Tag-Mitgliedschaften zur Serverkonfiguration passen.

Ein Gruppenziel und ein Einzelziel dürfen nebeneinander stehen: Ein Eichenstamm
kann das Ziel mit `tag: minecraft:logs` und das Ziel mit
`target: minecraft:oak_log` jeweils um eins erhöhen.

## Einen Gegnertyp besiegen

```yaml
objectives:
  - key: defeat_zombies
    title: Defeat the Goblin Scouts
    type: ENTITY_KILL
    target: minecraft:zombie
    amount: 5
```

Der Schlüssel benennt den tatsächlichen Minecraft-Typ. Im sichtbaren Titel
kannst du Zombies weiterhin als Goblins beschreiben. Andere Beispiele sind
`minecraft:skeleton`, `minecraft:pillager` oder `minecraft:spider`.
Spieler und nicht lebende Entities wie Pfeile sind keine Gegnerziele.
Die Tötung muss weiterhin einem Spieler zugeordnet werden können.

### Den Kampf auf ein Gebiet begrenzen

Mit `area` begrenzt du ein Tötungsziel auf einen horizontalen Kreis. Dieses
vollständige Beispiel kannst du als `quests/area_test.yml` speichern:

```yaml
id: area_test
name: Defend Oakwood Village
description: Defeat three zombies within Oakwood Village.
questType: FIGHTING
deprecated: false
objectives:
  - key: zombies_in_area
    title: Defeat Zombies in Oakwood Village
    type: ENTITY_KILL
    target: minecraft:zombie
    amount: 3
    area:
      displayName: Oakwood Village
      world: world
      center:
        x: 70
        z: 50
      radius: 20
rewards:
  - name: bread
    amount: 2
requirements: []
```

Passe Welt und Position an deinen Server an. Danach kannst du die Quest über
`/quests` aktivieren. Drei passende Tötungen erfüllen das Ziel; beim Abschluss
erhält der Spieler zwei Brote.

| Gebietsfeld | Bedeutung |
| --- | --- |
| `displayName` | optionaler sichtbarer Ortsname |
| `world` | Welt, in der die Gegner besiegt werden müssen |
| `center.x`, `center.z` | Mittelpunkt des Kreises |
| `radius` | positiver Radius in Blöcken |

Mittelpunkt und Radius müssen vollständige, endliche Zahlen sein.
Nachkommastellen sind erlaubt. Eine Y-Koordinate wird nicht benötigt.
Entscheidend ist der Todesort des Gegners, nicht die Position des Spielers.
Die Kreisgrenze zählt mit. Im Beispiel zählt X 90, Z 50; X 91, Z 50 zählt nicht.
Gleiche Koordinaten in einer anderen Welt zählen ebenfalls nicht.

Das Journal zeigt den Gegnertyp und Fortschritt. Mit `displayName` erscheint
zusätzlich `Location: Oakwood Village`. Ohne Anzeigenamen werden Welt,
Mittelpunkt und Radius angezeigt. Ohne `area` zählt der Gegnertyp überall,
und das Journal enthält keinen zusätzlichen Ortshinweis.

`area` ist ausschließlich bei `ENTITY_KILL` erlaubt. Der Anzeigename verändert
weder die Geometrie noch die Gegnerzuordnung.

## Strukturen entdecken

```yaml
objectives:
  - key: find_village
    title: Find a Village for the Watch
    type: DISCOVER_STRUCTURE
    target: VILLAGE
    amount: 1
```

Derzeit unterstützt Adventara `VILLAGE` und `ANCIENT_CITY`. Diese Strukturtypen
werden in Großbuchstaben geschrieben. Eine konkrete Struktur zählt pro Spieler
nur bei ihrer ersten Entdeckung; ein erneuter Besuch erhöht den Zähler nicht.

## Gegenstände bei einem NPC abgeben

```yaml
objectives:
  - key: deliver_oak_logs
    title: Deliver Oak Logs to the Miner
    type: DELIVERY
    npc: miner
    item: oak_log
    amount: 16
```

`npc` verweist auf einen Eintrag in `npcs.yml`. `item` ist ein Materialname ohne
Namespace-Präfix: Schreibe `oak_log`, nicht `minecraft:oak_log`.
Delivery-Ziele benötigen weder `target` noch `tag`.

Quest und Ziel müssen aktiv sein. Der Spieler interagiert mit dem angegebenen
NPC, und passende Gegenstände werden aus seinem normalen Inventar entnommen.
Teilabgaben bleiben gespeichert: Nach vier abgegebenen Stämmen steht das Ziel
auf `4/16`, und beim nächsten Besuch fehlen noch zwölf. Überzählige Gegenstände
werden nicht abgezogen. Siehe auch die [Delivery-Anleitung](../guides/delivery-quest.md).

## Mehrere Ziele und gültige Konfigurationen

Alle vier Objective-Typen lassen sich in einer Quest kombinieren. Die Quest
wird erst fertig, wenn alle ihre erforderliche Anzahl erreicht haben.
Jeder `key` muss innerhalb der Quest eindeutig sein. Ohne Gebiet darf dieselbe
Kombination aus Aktion und Ziel beziehungsweise Tag nicht doppelt vorkommen.

Mehrere Kill-Ziele mit eigenen Gebieten sind erlaubt. Liegt ein Gegner in zwei
passenden Gebieten, zählt seine Tötung für beide Ziele jeweils einmal. Ein
zusätzliches unbeschränktes Ziel zählt dieselbe Tötung ebenfalls.

Unbekannte Schlüssel oder Tags, fehlende Typen und widersprüchliche Felder
werden beim Laden mit dem betroffenen Questziel gemeldet. Die bisherigen
Namen wie `WOOD`, `WHEAT` und `GOBLIN` sowie der Typ `PROGRESS` werden nicht mehr
als Questzieldefinition unterstützt. Verwende konkrete Schlüssel oder Tags.
Eine Übersicht und das Suchkommando findest du unter
[Quest-Typen und Ziele](../reference/quest-targets.md).

::: tip Dauerhafte Keys und sichtbare Titel trennen
Ändere `title` für schönere Spielertexte. Ändere veröffentlichte Quest-IDs oder
Objective-Keys nicht nur aus optischen Gründen: Sie gehören zum gespeicherten
Fortschritt. Auch ein anderes Ziel unter einem bestehenden Key verändert die
Bedeutung bereits gesammelten Fortschritts.
:::
