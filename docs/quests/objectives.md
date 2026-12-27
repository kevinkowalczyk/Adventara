# Objectives und Ziele

Objectives beschreiben, was ein Spieler für eine Quest tun muss. Jedes Ziel hat
seinen eigenen Fortschritt. Die Quest wird `READY`, sobald alle Ziele erfüllt sind.
Mit dem Pflichtfeld `type` legst du fest, welche Aktion zählt:

| Typ | Was der Spieler tun muss |
| --- | --- |
| `BLOCK_BREAK` | einen bestimmten Block oder Blöcke einer Tag-Gruppe abbauen |
| `ENTITY_KILL` | einen bestimmten Minecraft-Gegnertyp besiegen |
| `COMPLETE_ENCOUNTER` | einen konfigurierten Encounter erfolgreich abschließen |
| `DISCOVER_STRUCTURE` | eine unterstützte Struktur entdecken |
| `VISIT_LOCATION` | ein benanntes Gebiet aus `areas.yml` erreichen |
| `TALK_TO_NPC` | nach der Annahme mit einem bestimmten NPC sprechen |
| `DELIVERY` | Gegenstände bei einem NPC abgeben |
| `CRAFT_ITEM` | Gegenstände selbst herstellen |

Jedes Ziel steht unter `objectives` unter seinem eigenen Key. Dieser Key ist der
dauerhafte Schlüssel des Ziels innerhalb der Quest; die Reihenfolge im Journal ist die
der Datei. `title` ist der sichtbare Name. `amount` gibt die benötigte Anzahl an und muss positiv sein.
Schreibe den Typ immer ausdrücklich hin; es gibt keinen Standardtyp.

## Einen bestimmten Block abbauen

```yaml
objectives:
  quarry_stone:
    title: Mine Stone for the Watchtower
    type: BLOCK_BREAK
    target: minecraft:stone
    amount: 24
```

Dieses Ziel zählt ausschließlich Stein. Granit, Andesit und Bruchstein zählen
nicht dafür. Verwende den Minecraft-Schlüssel in Kleinbuchstaben,
beispielsweise `minecraft:oak_log` oder `minecraft:wheat`; `minecraft:` darfst du
weglassen. Du kannst alle auf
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
  gather_timber:
    title: Gather Logs for the Barricades
    type: BLOCK_BREAK
    tag: minecraft:logs
    amount: 16
  gather_iron:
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
  defeat_zombies:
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

Mit `area` begrenzt du ein Tötungsziel auf ein Gebiet aus [`areas.yml`](./areas.md).
Lege dort zuerst den Ort an:

```yaml
areas:
  oakwood_village:
    name: Oakwood Village
    world: world
    center:
      x: 70
      z: 50
    radius: 20
```

Dieses vollständige Beispiel kannst du danach als `quests/area_test.yml` speichern:

```yaml
id: area_test
name: Defend Oakwood Village
description: Defeat three zombies within Oakwood Village.

objectives:
  zombies_in_area:
    title: Defeat Zombies in Oakwood Village
    type: ENTITY_KILL
    target: minecraft:zombie
    area: oakwood_village
    amount: 3

rewards:
  items:
    bread: 2
```

Passe Welt und Position an deinen Server an. Danach kannst du die Quest über
`/quests` aktivieren. Drei passende Tötungen erfüllen das Ziel; beim Abschluss
erhält der Spieler zwei Brote.

Entscheidend ist der Todesort des Gegners, nicht die Position des Spielers.
Die Kreisgrenze zählt mit. Im Beispiel zählt X 90, Z 50; X 91, Z 50 zählt nicht.
Gleiche Koordinaten in einer anderen Welt zählen ebenfalls nicht.

Das Journal zeigt den Gegnertyp und Fortschritt. Hat das Gebiet einen `name`, erscheint
zusätzlich `Location: Oakwood Village`. Ohne Namen werden Welt, Mittelpunkt und
Radius angezeigt. Ohne `area` zählt der Gegnertyp überall, und das Journal enthält
keinen zusätzlichen Ortshinweis.

`area` ist bei `ENTITY_KILL` und `VISIT_LOCATION` erlaubt und nennt immer eine ID;
ein Gebiet direkt in der Quest gibt es nicht.

## Einen Encounter erfolgreich abschließen

```yaml
id: ruins_victory
name: Victory at the Ruins
description: Win the battle at the ruins.

objectives:
  win_the_fight:
    title: Win the Battle at the Ruins
    type: COMPLETE_ENCOUNTER
    encounter: morwens_end

rewards:
  money: 50
```

`encounter` verweist auf eine Encounter-ID aus dem Ordner `encounters/`.
`amount` darf nur `1` sein und kann weggelassen werden. Felder wie `target`, `tag`,
`npc`, `item` oder `area` sind bei diesem Typ nicht erlaubt.

Entscheidend ist ein Kampf, der während der aktiven Quest mit dem Ergebnis
`COMPLETED` endet. Ein früherer Sieg, ein fehlgeschlagener Versuch oder ein
anderer Encounter geben keinen Fortschritt. Ein erneuter Sieg nach einem früheren
Abschluss desselben Encounters zählt jedoch für die aktive Quest.

## Strukturen entdecken

```yaml
objectives:
  find_village:
    title: Find a Village for the Watch
    type: DISCOVER_STRUCTURE
    target: VILLAGE
    amount: 1
```

Derzeit unterstützt Adventara `VILLAGE` und `ANCIENT_CITY`. Diese Strukturtypen
werden in Großbuchstaben geschrieben. Eine konkrete Struktur zählt pro Spieler
nur bei ihrer ersten Entdeckung; ein erneuter Besuch erhöht den Zähler nicht.

## Einen bestimmten Ort erreichen

Mit `VISIT_LOCATION` lässt sich ein selbst gebauter Ort ohne Vanilla-Struktur als
Ziel nutzen. Lege das Gebiet zuerst in [`areas.yml`](./areas.md) an:

```yaml
areas:
  old_watchtower:
    name: Old Watchtower
    world: world
    center:
      x: 120
      z: -340
    radius: 20
```

Danach verweist die Quest auf diese ID:

```yaml
id: scout_the_watchtower
name: Scout the Old Watchtower
description: Reach the ruined watchtower above the road.

objectives:
  reach_the_watchtower:
    title: Scout the Old Watchtower
    type: VISIT_LOCATION
    area: old_watchtower

rewards:
  money: 15
```

`area` ist hier Pflicht; `target`, `tag`, `npc` und `item` sind nicht erlaubt.
`amount` ist ohne Angabe `1` und darf nur `1` sein.

Das Ziel zählt einmalig bei Ankunft im horizontalen Kreis (einschließlich Rand,
Höhe wird ignoriert). Eine andere Welt zählt nie. Neben normaler Bewegung werden
auch Teleports, Portale, Weltwechsel, Respawn, eine Aktivierung innerhalb des
Gebiets sowie der Login bei bereits aktiver Quest geprüft. Ein erneutes Betreten
zählt nicht erneut.

Im Journal zeigt das Ziel das Gebiet an (mit `Location: Old Watchtower`, wenn
ein `name` gesetzt ist) und bietet über die Wegführung eine Route zum Mittelpunkt.
Auch die Kampagnenübersicht führt zu diesem Ort.

## Mit einem NPC sprechen

Mit `TALK_TO_NPC` verlangt eine Quest nach ihrer Annahme ein Gespräch mit einem
bestimmten NPC aus `npcs.yml`:

```yaml
id: warn_the_council
name: Warn the Council
description: Speak to Bram and Rowan about the scouts on the road.

objectives:
  warn_bram:
    title: Warn Bram
    type: TALK_TO_NPC
    npc: miner
  warn_rowan:
    title: Warn Rowan
    type: TALK_TO_NPC
    npc: farmer

rewards:
  money: 10
```

`npc` ist Pflicht und muss in `npcs.yml` existieren; `target`, `tag`, `item` und
`area` sind nicht erlaubt. `amount` ist ohne Angabe `1` und darf nur `1` sein.

Das Ziel zählt genau einmal, sobald der Dialog des NPCs oder – falls kein Dialog
verfügbar ist – ersatzweise das Quest-Menü des NPCs tatsächlich geöffnet wird.
Weiterklicken zwischen Dialogknoten zählt nicht erneut. Mehrere `TALK_TO_NPC`-Ziele
mit verschiedenen NPCs werden getrennt im Journal geführt; die Wegführung zeigt
wie bei Abgabezielen auf den nächsten noch offenen NPC.

**Unterschied zu `start` und Voraussetzungen (`requires`):** `start: { type: NPC }`
(intern `TalkToNpcRequirement`) steuert, *wo und wie* eine Quest freigeschaltet und
angenommen wird. `TALK_TO_NPC` ist dagegen ein *Ziel nach der Annahme*. Die aktiven
Ziele werden vor dem Öffnen des Dialogs oder Quest-Menüs erfasst; deshalb kann das
Gespräch, in dem eine Quest angenommen wird, dieselbe Quest niemals sofort erfüllen.

## Gegenstände bei einem NPC abgeben

```yaml
objectives:
  deliver_oak_logs:
    title: Deliver Oak Logs to the Miner
    type: DELIVERY
    npc: miner
    item: oak_log
    amount: 16
```

`npc` verweist auf einen Eintrag in `npcs.yml`. `item` ist ein Materialname wie
`oak_log`; `minecraft:oak_log` bedeutet dasselbe.
Delivery-Ziele benötigen weder `target` noch `tag`.

Quest und Ziel müssen aktiv sein. Der Spieler interagiert mit dem angegebenen
NPC, und passende Gegenstände werden aus seinem normalen Inventar entnommen.
Teilabgaben bleiben gespeichert: Nach vier abgegebenen Stämmen steht das Ziel
auf `4/16`, und beim nächsten Besuch fehlen noch zwölf. Überzählige Gegenstände
werden nicht abgezogen. Siehe auch die [Delivery-Anleitung](../guides/delivery-quest.md).

## Gegenstände herstellen

```yaml
objectives:
  craft_pickaxes:
    title: Craft Three Iron Pickaxes for Bram
    type: CRAFT_ITEM
    item: minecraft:iron_pickaxe
    amount: 3
```

`item` benennt einen auf dem Server vorhandenen Gegenstand in Kleinbuchstaben;
`minecraft:` darfst du weglassen. `minecraft:air` und unbekannte Schlüssel
werden beim Laden abgelehnt. `amount` muss positiv sein (Standard ist `1`).
Crafting-Ziele erlauben weder `target`, `tag`, `npc` noch `area`.

Gezählt wird die tatsächlich entnommene Menge eines Spielers aus dem
Ergebnisfeld der Werkbank oder des eigenen Crafting-Felds:

- Normale Klicks, Hotbar-Tasten (auf ein leeres Zielslot), Offhand-Tausch
  (bei leerer Zweithand) und `Q` auf dem Ergebnisfeld (bei leerer Hand)
  zählen eine Rezeptausgabe. `Strg+Q` bei leerer Hand stellt in einer Schleife
  alle laut Zutaten möglichen Durchgänge her und zählt sie unabhängig vom
  freien Inventarplatz.
- Rezepte mit mehreren Ergebnissen zählen alle erzeugten Einheiten der
  entnommenen Ausgabe (z. B. vier Bretter pro Stamm).
- Shift-Klicks zählen alle Rezeptdurchgänge, begrenzt durch den kleinsten
  Zutatenstapel im Crafting-Feld und den freien Platz im Spielerinventar.
  Passt der letzte Durchgang nur teilweise ins Inventar, stellt Minecraft ihn
  trotzdem her und wirft den Rest aus – er zählt daher mit. Ist das Inventar
  komplett voll, zählt nichts.
- Vorschauen (`PrepareItemCraftEvent`), abgebrochene Events, volle Hände am
  Cursor, belegte Zielslots und automatische Crafter-Blöcke zählen nicht.
  Inventaränderungen werden nicht zusätzlich gezählt.
- Hat ein konfiguriertes Item nach dem Serverstart kein Crafting-Rezept
  (Rezepte aus Öfen, Schmelzöfen, Räucheröfen, Lagerfeuern, Steinsägen oder
  Schmiedetischen lösen kein Crafting-Event aus), gibt Adventara eine Warnung
  in der Konsole aus und startet trotzdem.

### Beispiel: Werkzeugauftrag für Bram

Dieses vollständige Beispiel kannst du als `quests/brams_pickaxes.yml` speichern:

```yaml
id: brams_pickaxes
name: Tools for Bram
description: Craft three iron pickaxes for Bram.

objectives:
  craft_pickaxes:
    title: Craft Three Iron Pickaxes for Bram
    type: CRAFT_ITEM
    item: minecraft:iron_pickaxe
    amount: 3

rewards:
  items:
    bread: 3
```

Ohne explizites `category` wird für `CRAFT_ITEM` automatisch `FARMING`
abgeleitet. Nach zwei hergestellten Spitzhacken steht das Ziel auf `2/3`;
die dritte Spitzhacke setzt die Quest auf `READY`.

## Mehrere Ziele und gültige Konfigurationen

Alle acht Objective-Typen lassen sich in einer Quest kombinieren. Die Quest
wird erst fertig, wenn alle ihre erforderliche Anzahl erreicht haben.
Jeder Key darf innerhalb der Quest nur einmal vorkommen. Ohne Gebiet darf dieselbe
Kombination aus Aktion und Ziel, Tag, Encounter beziehungsweise hergestelltem
Gegenstand nicht doppelt vorkommen.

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
