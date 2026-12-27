# Quest-Typen und Ziele

Die [Kategorie](../quests/definition.md#kategorie) ordnet eine Quest für die Anzeige ein:
`FARMING`, `FIGHTING` oder `EXPLORATION`. Was der Spieler tatsächlich tun muss, bestimmt
der ausdrücklich angegebene `type` des einzelnen Objectives.

| Objective-Typ | Zieldefinition | Beispiel |
| --- | --- | --- |
| `BLOCK_BREAK` | `target` mit einem Blockschlüssel | `minecraft:stone` |
| `BLOCK_BREAK` | alternativ `tag` mit einem Block-Tag | `minecraft:logs` |
| `ENTITY_KILL` | `target` mit einem lebenden Entity-Typ | `minecraft:zombie` |
| `COMPLETE_ENCOUNTER` | `encounter` mit einer Encounter-ID | `morwens_end` |
| `DISCOVER_STRUCTURE` | `target` mit einem unterstützten Strukturtyp | `VILLAGE` |
| `VISIT_LOCATION` | `area` mit einer ID aus `areas.yml` | `old_watchtower` |
| `TALK_TO_NPC` | `npc` mit einer ID aus `npcs.yml` | `miner` |
| `DELIVERY` | `npc` und `item` | `miner` und `oak_log` |
| `CRAFT_ITEM` | `item` mit einem Gegenstandsschlüssel | `minecraft:iron_pickaxe` |

Minecraft-Schlüssel und Tags sind kleingeschrieben; `minecraft:` darfst du weglassen. Es gibt
keine zusätzliche Liste von Adventara-Aliasnamen für Blöcke oder Gegner.
Strukturtypen und Aktionstypen werden weiterhin in Großbuchstaben geschrieben.

## Vorhandene Ziele suchen

Der Admin-Befehl `/adventara admin targets` (Recht `adventara.admin.targets`)
bietet drei Kategorien:

```text
/adventara admin targets block
/adventara admin targets block iron
/adventara admin targets block iron 2
/adventara admin targets block - 3
/adventara admin targets entity zombie
/adventara admin targets structure
```

Die Ausgabe ist alphabetisch sortiert und enthält höchstens 15 Einträge pro
Seite. Die Zahl am Ende wählt die Seite der gefilterten Liste; `-` als Filter
blättert durch die vollständige Liste. Der Filter ist ein einzelnes Wort ohne
Namespace, z. B. `iron` statt `minecraft:iron`.
Für `block` werden Blöcke und Block-Tags angezeigt. Ein vorangestelltes
`#` markiert **in dieser Ausgabe** einen Tag. In der Quest-YAML schreibst du
beispielsweise `tag: minecraft:logs` ohne dieses Zeichen.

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
