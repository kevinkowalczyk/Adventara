# Belohnungen

Eine Quest benötigt mindestens eine Belohnung. Belohnungen werden vergeben,
sobald der Spieler eine `READY`-Quest abschließt.

```yaml
rewards:
  items:
    emerald: 2
    excalibur: 1
  money: 25
  skill-xp:
    MINING: 90
```

| Feld       | Bedeutung                                                                        |
|------------|----------------------------------------------------------------------------------|
| `items`    | ID eines Gegenstands aus `rewards.yml` (Groß-/Kleinschreibung egal) mit Anzahl   |
| `money`    | Geldmenge                                                                        |
| `skill-xp` | Skill mit Erfahrungsmenge                                                        |

Jede Menge muss eine positive ganze Zahl sein. Ein Teil, den du nicht brauchst, lässt du
weg.

## Geld und Skill-Erfahrung

`money` und `skill-xp` brauchen keinen Eintrag in `rewards.yml`. Unterstützte Skills sind
`MINING`, `WOODCUTTING`, `COMBAT` und `FARMING`.

Mit einer über Vault angebundenen Economy wird `money` auf das Konto des Spielers
gebucht. Ist keine Economy verfügbar, erhält er stattdessen dieselbe Anzahl
Goldnuggets. Lehnt eine vorhandene Economy die Buchung ab, werden keine Goldnuggets
als Ersatz vergeben. Bei `skill-xp` ist die Menge die Grundmenge an Erfahrung;
der bisherige Skill-Multiplikator wird weiterhin angewendet.

In gespeicherten Belohnungen und in Konsolenmeldungen heißen diese Belohnungen `MONEY`
und `SKILL_XP_MINING`, `SKILL_XP_WOODCUTTING`, `SKILL_XP_COMBAT`, `SKILL_XP_FARMING`.

## Gegenstände in `rewards.yml`

Alle Gegenstände, die Quests vergeben, stehen in `plugins/Adventara/rewards.yml`.
Die Datei wird beim ersten Start angelegt und danach nicht mehr überschrieben.
Jeder Eintrag beschreibt einen Gegenstand; wie viele davon vergeben werden, legt
die Quest unter `items` fest.

```yaml
rewards:
  bread:
    item: minecraft:bread
  excalibur:
    item: minecraft:netherite_sword
    name: "Excalibur"
    enchantments:
      - name: minecraft:sharpness
        level: 5
      - name: minecraft:unbreaking
        level: 5
```

| Feld           | Pflicht | Bedeutung                                                                 |
|----------------|---------|---------------------------------------------------------------------------|
| Schlüssel      | ja      | ID, mit der Quests den Gegenstand nennen; Groß-/Kleinschreibung egal      |
| `item`         | ja      | Vanilla-Gegenstand, z. B. `minecraft:bread` oder kurz `bread`             |
| `name`         | nein    | eigener Anzeigename im Inventar und im Quest-Journal                      |
| `enchantments` | nein    | Liste aus `name` (z. B. `minecraft:sharpness`) und `level` (1–255)        |

Die mitgelieferte Datei enthält über 100 fertige Einträge, nach Kategorien sortiert:

| Kategorie | Beispiele |
|---|---|
| Essen | `bread`, `steak`, `golden_carrot`, `golden_apple`, `enchanted_golden_apple` |
| Erze und Wertvolles | `iron_ingot`, `gold_ingot`, `diamond`, `emerald`, `netherite_ingot`, `diamond_block` |
| Bauen und Handwerk | `oak_log`, `cobblestone`, `glass`, `obsidian`, `torch`, `book` |
| Abenteuerbedarf | `arrow`, `ender_pearl`, `firework_rocket`, `spyglass`, `name_tag`, `saddle` |
| Seltene Schätze | `totem_of_undying`, `heart_of_the_sea`, `nether_star`, `echo_shard`, `trial_key` |
| Startausrüstung (Eisen) | `watchman_sword`, `miner_pickaxe`, `woodcutter_axe`, `guard_helmet` … `guard_boots`, `ashwood_shield` |
| Veteranenausrüstung (Diamant) | `bram_blade`, `deepdelver_pickaxe`, `gentle_pickaxe`, `ranger_bow`, `raider_crossbow`, `lucky_rod` |
| Legendär | `excalibur`, `morwens_bane`, `heart_of_the_mountain`, `ember_bow`, `tide_caller`, `skyfall_mace`, `valley_wings` |

Die vollständige Liste steht in der Datei selbst. IDs werden ohne Rücksicht auf
Groß-/Kleinschreibung verglichen. Eine bereits vorhandene `rewards.yml`
wird nicht ersetzt; neue Einträge übernimmst du bei Bedarf aus der Plugin-JAR.

Beim Start prüft das Plugin die Datei und meldet **alle** Fehler mit Pfad, z. B.
`rewards.excalibur.enchantments[2].name: unknown enchantment minecraft:durability`.
Geprüft wird:

- Der Gegenstand und jede Verzauberung existieren auf dem Server.
- Jede Verzauberung passt zum Gegenstand und kommt nur einmal vor.
- IDs sind eindeutig und heißen nicht wie eine eingebaute Belohnung (`money`, `skill_xp_…`).

Stufen über dem Vanilla-Maximum sind erlaubt. Gegenstände werden in volle Stapel
aufgeteilt; eine Anzahl von `3` bei Schwertern ergibt also drei Schwerter.

Eine Quest, die unter `items` eine nicht in `rewards.yml` definierte ID nennt,
besteht die Quest-Validierung nicht. Mit fehlerhafter `rewards.yml` startet das
Plugin nicht. Vergibst du nur Geld und Skill-Erfahrung, brauchst du die Datei nicht.
Bei `default-content.enabled: false` wird sie nicht angelegt.

## Volles Inventar und fehlgeschlagene Vergabe

Vergeben werden zuerst die Gegenstände in der Reihenfolge der Datei, dann Geld, dann
Skill-Erfahrung. Gegenstände,
die nicht mehr ins Inventar passen, werden an der Position des Spielers abgelegt.
Die Anzahl und die Eigenschaften besonderer Gegenstände bleiben dabei erhalten.

Kann eine Belohnung nicht vergeben werden, versucht das Plugin die übrigen
Belohnungen der Liste trotzdem. Die Konsole zeigt, welche Vergabe fehlgeschlagen
ist oder ob Goldnuggets anstelle einer Geldbuchung verwendet wurden. Die Quest
bleibt abgeschlossen, und das Menü weist den Spieler darauf hin, dass noch eine
Belohnung aussteht.

Ausstehende Belohnungen werden gespeichert:

- **Sicher nichts vergeben**, z. B. weil die Economy die Buchung ablehnt:
  Das Plugin versucht es beim nächsten Login erneut.
- **Unklar**, z. B. nach einem Fehler mitten in der Vergabe oder einem Serverabsturz kurz
  danach: Das Plugin wiederholt sie
  nicht, damit nichts doppelt ankommt. Die Konsole nennt Spieler, Quest und Belohnung,
  damit du sie prüfen und selbst nachreichen kannst.

Das Plugin speichert den Abschluss, bevor es Belohnungen vergibt. Deshalb kommen sie einen
kurzen Moment später an, und nach einem Absturz wird keine doppelt vergeben.

Maßgeblich sind Name und Menge zum Zeitpunkt des Abschlusses; spätere Änderungen an der
Quest-Datei wirken sich nicht aus.
