# Quest-Typen und Ziele

Alle Werte werden in YAML exakt in Großbuchstaben geschrieben.

## Quest-Typen

- `FARMING`
- `FIGHTING`
- `EXPLORATION`

Der Quest-Typ klassifiziert die Quest. Welche Aktion Fortschritt erzeugt, legt
der `type` und bei `PROGRESS` das `target` des jeweiligen Objectives fest.
`DELIVERY`-Objectives verwenden stattdessen einen NPC und einen Materialnamen;
sie haben kein `target` (siehe [Objectives](../quests/objectives.md)).

## Gegner

`GOBLIN`, `ORC`, `ORC_RAIDER`, `DESERT_GOBLIN`, `ARCHER`, `FROST_ARCHER`,
`DARK_ARCHER`, `SPIDER`, `VENOM_SPIDER`, `ALIEN`, `WRAITH`, `SWARM_MITE`,
`HAG`, `OOZE`, `EMBER_OOZE`, `FLAME_SPIRIT`, `SPECTER`, `BOAR_BEAST`,
`MERFOLK`, `NIGHT_STALKER`, `SEA_SENTINEL`, `SEA_TITAN`, `VAULT_KEEPER`,
`SPRITE`, `CULTIST`, `WARLOCK`, `BANDIT`, `BEAST_OF_WAR`, `SWARM_BUG`,
`ANCIENT_HORROR`, `DEMON_LORD`, `DRAGON`

Einige Namen bilden Minecraft-Entities auf eine erzählerische Bezeichnung ab;
beispielsweise steht `GOBLIN` für einen Zombie. Verwende beim Erstellen neuer
Inhalte deshalb die von Adventara implementierte Bezeichnung.

Beispiele:

| Target   | Zählt             |
|----------|-------------------|
| `GOBLIN` | getötete Zombies  |
| `BANDIT` | getötete Pillager |
| `ARCHER` | getötete Skelette |

## Passive und neutrale Kreaturen

`COW`, `PIG`, `SHEEP`, `CHICKEN`, `RABBIT`, `HORSE`, `WOLF`, `CAT`,
`VILLAGER`, `BEE`, `FOX`, `PANDA`, `TURTLE`, `DOLPHIN`, `SQUID`,
`POLAR_BEAR`, `LLAMA`, `PARROT`, `OCELOT`, `MUSHROOM_COW`

## Blöcke und Ressourcen

`WOOD`, `STONE`, `COAL`, `IRON`, `GOLD`, `DIAMOND`, `EMERALD`, `REDSTONE`,
`LAPIS`, `NETHERITE`, `SAND`, `DIRT`, `GRAVEL`, `CLAY`, `ICE`, `OBSIDIAN`,
`LEAVES`, `WOOL`

Vom Spieler platzierte Blöcke werden nicht als natürlich abgebaute Ressourcen
gezählt. Das verhindert einfaches Platzieren und erneutes Abbauen zum Farmen von
Questfortschritt.

Beispiele:

| Target  | Zählt                                        |
|---------|----------------------------------------------|
| `WOOD`  | abgebaute Holzstämme verschiedener Baumarten |
| `STONE` | Stein, Bruchstein und Tiefenschiefer         |
| `COAL`  | Kohleerz und Tiefenschiefer-Kohleerz         |

## Pflanzen

`WHEAT`, `CARROT`, `POTATO`, `BEETROOT`, `PUMPKIN`, `MELON`, `SUGAR_CANE`,
`CACTUS`, `MUSHROOM`, `NETHER_WART`

Bei Pflanzen mit Wachstumsstadien zählt nur eine vollständig ausgewachsene
Pflanze als Fortschritt.

Beispiele: `WHEAT` zählt ausgewachsenen Weizen, `CARROT` ausgewachsene Karotten
und `POTATO` ausgewachsene Kartoffeln.

## Exploration

- `ANCIENT_CITY`
- `VILLAGE`

Exploration zählt konkrete Strukturen, nicht bloß Chunk-Besuche. Eine bereits
entdeckte Struktur löst für denselben Spieler kein weiteres Discovery-Ereignis
aus.
