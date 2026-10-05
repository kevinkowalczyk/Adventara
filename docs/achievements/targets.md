# Zulässige Targets

`requirement.target` muss zum Bedingungstyp passen. Die folgenden Listen sind
vollständig für die aktuell unterstützten Typen. Schreibe Enum-Werte exakt in
Großbuchstaben; IDs müssen exakt ihren Definitionen entsprechen.

## Gesamtziel und konkrete IDs

`target: "*"` misst den Gesamtfortschritt einer Quelle. Die Anführungszeichen sind
notwendig, weil ein unquotiertes Sternchen in YAML einen Alias bezeichnet.
Bei fehlendem `target` gilt ebenfalls `*`.

Das Gesamtziel ist für `QUEST_COMPLETED`, `FIGHTING_QUEST_COMPLETED`,
`WOOD_QUEST_COMPLETED`, `CAMPAIGN_COMPLETED`, `STRUCTURE_DISCOVERED`,
`BLOCK_BROKEN` und `ENTITY_KILLED` erlaubt. Für `SKILL_LEVEL` und
`QUEST_CATEGORY_COMPLETED` musst du ein konkretes Enum-Target angeben.

Bei `QUEST_COMPLETED` darfst du alternativ eine vorhandene Quest-ID angeben,
bei `CAMPAIGN_COMPLETED` eine vorhandene Kampagnen-ID. Dann muss `amount` genau
`1` sein. Diese IDs dürfen ASCII-Buchstaben, Ziffern, Unterstriche, Punkte,
Doppelpunkte und Bindestriche enthalten. Der Validator prüft beim Start, ob die
referenzierte Definition existiert.

`FIGHTING_QUEST_COMPLETED` und `WOOD_QUEST_COMPLETED` akzeptieren ausschließlich
`*`. Für eine bestimmte Quest verwende `QUEST_COMPLETED` mit ihrer ID.

## Quest-Kategorien

Für `QUEST_CATEGORY_COMPLETED`:

- `FARMING`
- `FIGHTING`
- `EXPLORATION`

Diese Werte sind die `questType`-Werte aus Questdefinitionen. Sie haben keinen
Bezug zur frei wählbaren Achievement-Anzeigekategorie `category`.

## Skills

Für `SKILL_LEVEL`:

- `MINING`
- `WOODCUTTING`
- `COMBAT`
- `FARMING`

## Strukturen

Für `STRUCTURE_DISCOVERED`:

- `VILLAGE`
- `ANCIENT_CITY`
- `*` für beide unterstützten Strukturtypen zusammen

## Blöcke und Pflanzen

Für `BLOCK_BROKEN` sind `*` und die folgenden Werte erlaubt. Die Namen sind
fachliche Adventara-Targets; sie können mehrere Minecraft-Materialien bündeln.
Zum Beispiel zählt `WOOD` Holzstämme verschiedener Baumarten.

`WOOD`, `STONE`, `COAL`, `IRON`, `GOLD`, `DIAMOND`, `EMERALD`, `REDSTONE`, `LAPIS`,
`NETHERITE`, `SAND`, `DIRT`, `GRAVEL`, `CLAY`, `ICE`, `OBSIDIAN`, `LEAVES`, `WOOL`

`WHEAT`, `CARROT`, `POTATO`, `BEETROOT`, `PUMPKIN`, `MELON`, `SUGAR_CANE`, `CACTUS`,
`MUSHROOM`, `NETHER_WART`

## Kreaturen

Für `ENTITY_KILLED` sind `*` und die folgenden Werte erlaubt. Verwende die
Adventara-Namen, beispielsweise `GOBLIN` für Zombies; `ZOMBIE` ist kein gültiges
Target. Die erste Tabelle nennt die erzählerischen Namen und ihre Zuordnung.

| Target           | Minecraft-Kreatur |
|------------------|-------------------|
| `GOBLIN`         | Zombie            |
| `ORC`            | Zombified Piglin  |
| `ORC_RAIDER`     | Piglin            |
| `DESERT_GOBLIN`  | Husk              |
| `ARCHER`         | Skeleton          |
| `FROST_ARCHER`   | Stray             |
| `DARK_ARCHER`    | Wither Skeleton   |
| `SPIDER`         | Spider            |
| `VENOM_SPIDER`   | Cave Spider       |
| `ALIEN`          | Creeper           |
| `WRAITH`         | Enderman          |
| `SWARM_MITE`     | Endermite         |
| `HAG`            | Witch             |
| `OOZE`           | Slime             |
| `EMBER_OOZE`     | Magma Cube        |
| `FLAME_SPIRIT`   | Blaze             |
| `SPECTER`        | Ghast             |
| `BOAR_BEAST`     | Hoglin            |
| `MERFOLK`        | Drowned           |
| `NIGHT_STALKER`  | Phantom           |
| `SEA_SENTINEL`   | Guardian          |
| `SEA_TITAN`      | Elder Guardian    |
| `VAULT_KEEPER`   | Shulker           |
| `SPRITE`         | Vex               |
| `CULTIST`        | Vindicator        |
| `WARLOCK`        | Evoker            |
| `BANDIT`         | Pillager          |
| `BEAST_OF_WAR`   | Ravager           |
| `SWARM_BUG`      | Silverfish        |
| `ANCIENT_HORROR` | Warden            |
| `DEMON_LORD`     | Wither            |
| `DRAGON`         | Ender Dragon      |

Außerdem sind diese passiven und neutralen Kreaturen-Targets erlaubt:

`COW`, `PIG`, `SHEEP`, `CHICKEN`, `RABBIT`, `HORSE`, `WOLF`, `CAT`, `VILLAGER`, `BEE`,
`FOX`, `PANDA`, `TURTLE`, `DOLPHIN`, `SQUID`, `POLAR_BEAR`, `LLAMA`, `PARROT`, `OCELOT`,
`MUSHROOM_COW`

Block- und Kreaturen-Targets sind getrennte Mengen: `STONE` ist für
`ENTITY_KILLED` ungültig und `GOBLIN` für `BLOCK_BROKEN`. Struktur-Targets wie
`VILLAGE` gehören zu `STRUCTURE_DISCOVERED` und sind keine Block-Targets.
