# Quest-Typen und Ziele

`questType` ordnet eine Quest für die Anzeige ein: `FARMING`, `FIGHTING` oder
`EXPLORATION`. Was der Spieler tatsächlich tun muss, bestimmt der ausdrücklich
angegebene `type` des einzelnen Objectives.

| Objective-Typ | Zieldefinition | Beispiel |
| --- | --- | --- |
| `BLOCK_BREAK` | `target` mit einem Blockschlüssel | `minecraft:stone` |
| `BLOCK_BREAK` | alternativ `tag` mit einem Block-Tag | `minecraft:logs` |
| `ENTITY_KILL` | `target` mit einem lebenden Entity-Typ | `minecraft:zombie` |
| `DISCOVER_STRUCTURE` | `target` mit einem unterstützten Strukturtyp | `VILLAGE` |
| `DELIVERY` | `npc` und `item` | `miner` und `oak_log` |

Minecraft-Schlüssel und Tags sind vollständig und kleingeschrieben. Es gibt
keine zusätzliche Liste von Adventara-Aliasnamen für Blöcke oder Gegner.
Strukturtypen und Aktionstypen werden weiterhin in Großbuchstaben geschrieben.

## Vorhandene Ziele suchen

Das Kommando `/targets` bietet drei Kategorien:

```text
/targets BLOCK_BREAK
/targets BLOCK_BREAK iron
/targets BLOCK_BREAK iron 2
/targets ENTITY_KILL zombie
/targets DISCOVER_STRUCTURE
```

Die Ausgabe ist alphabetisch sortiert und enthält höchstens 15 Einträge pro
Seite. Die Zahl am Ende wählt die Seite der gefilterten Liste.
Für `BLOCK_BREAK` werden Blöcke und Block-Tags angezeigt. Ein vorangestelltes
`#` markiert **in dieser Ausgabe** einen Tag. In der Quest-YAML schreibst du
beispielsweise `tag: minecraft:logs` ohne dieses Zeichen.
Wenn der Filter einen vollständigen Schlüssel enthält, setze ihn in
Anführungszeichen: `/targets BLOCK_BREAK "minecraft:iron"`.

## Häufig verwendete Block-Tags

- `minecraft:logs`: Holzstämme und die im Tag enthaltenen Holzvarianten
- `minecraft:leaves`: Blätter
- `minecraft:wool`: Wollblöcke
- `minecraft:coal_ores`, `minecraft:iron_ores`, `minecraft:gold_ores`
- `minecraft:diamond_ores`, `minecraft:emerald_ores`, `minecraft:redstone_ores`
- `minecraft:lapis_ores`

Die tatsächlich verfügbaren Tags und ihre Mitglieder hängen von Serverversion
und Datapacks ab. Ein Tag muss als Block-Tag vorhanden sein.

## Strukturen

Adventara unterstützt derzeit `VILLAGE` und `ANCIENT_CITY`. Eine konkrete
Struktur zählt beim ersten Entdecken, nicht bei jedem Besuch.

Ausführliche Beispiele, Gebietsdefinitionen und Abgaben stehen unter
[Objectives und Ziele](../quests/objectives.md).
