# Aufbau einer Questdatei

Jede YAML-Datei im Ordner `quests/` definiert genau eine Quest. Adventara lädt
`.yml`- und `.yaml`-Dateien beim Serverstart und prüft die Felder und Verweise.
Eine gültige Definition wird anschließend für das Spiel geladen. Die technischen
Schlüssel sollten nach der Veröffentlichung stabil bleiben.

```yaml
id: supplies_for_the_watch
name: Supplies for the Watch
description: Bring eight oak logs to the miner for Ashwood's watch posts.

start:
  type: NPC
  npc: miner

requires:
  quests: [timber_for_the_barricades]

objectives:
  deliver_oak_logs:
    title: Deliver Oak Logs to the Miner
    type: DELIVERY
    npc: miner
    item: oak_log
    amount: 8

rewards:
  items:
    bread: 4
  money: 12
```

## Felder

| Feld          | Pflicht | Bedeutung                                                                     |
|---------------|---------|-------------------------------------------------------------------------------|
| `id`          | ja      | eindeutiger, stabiler technischer Schlüssel                                   |
| `name`        | ja      | sichtbarer Name der Quest                                                     |
| `description` | ja      | sichtbare Beschreibung                                                        |
| `category`    | nein    | `FARMING`, `FIGHTING` oder `EXPLORATION`; wird sonst aus den Zielen abgeleitet |
| `deprecated`  | nein    | markiert eine alte Definition; Standard ist `false`                           |
| `start`       | nein    | wie der Spieler die Quest erhält; Standard ist das Quest-Journal              |
| `requires`    | nein    | [Voraussetzungen](./requirements.md); weglassen bedeutet keine                |
| `objectives`  | ja      | [messbare Ziele](./objectives.md), je ein Eintrag unter seinem Key            |
| `rewards`     | ja      | mindestens eine [Belohnung](./rewards.md)                                     |

## Wie der Spieler die Quest erhält

`start.type` kennt drei Werte:

| Typ        | Bedeutung                                                                       |
|------------|---------------------------------------------------------------------------------|
| `JOURNAL`  | normale Annahme über das Quest-Menü; gilt auch ohne `start`                     |
| `NPC`      | Angebot im Quest-Menü des NPCs unter `npc`; dort freischalten und annehmen      |
| `DIALOGUE` | Annahme nur über eine Dialogantwort mit `ACCEPT_QUEST`                          |

```yaml
start:
  type: NPC
  npc: miner
```

`npc` ist bei `NPC` Pflicht und bei den anderen Typen nicht erlaubt. Es verweist auf
eine ID aus `npcs.yml`. Die Quest wird beim passenden NPC angeboten; sind alle
übrigen Voraussetzungen erfüllt, schaltet ein Shift-Linksklick im NPC-Menü sie frei
und nimmt sie zugleich an. Im Journal lässt sie sich nicht annehmen. Dabei werden
keine Gegenstände entnommen; dafür dient ein Ziel vom Typ
[`DELIVERY`](./objectives.md#gegenstande-bei-einem-npc-abgeben).

Eine Quest mit `DIALOGUE` bleibt aus den Quest-Menüs ausgeblendet, solange sie nicht
angenommen wurde. Nach der Annahme ist sie dort für Fortschritt und Abgabe sichtbar.
Die Antwort mit `ACCEPT_QUEST` erscheint erst, wenn alles unter `requires` erfüllt ist.
Eine Schritt-für-Schritt-Anleitung steht unter
[Dialoge für NPCs](../dialogues/overview.md#quest-method).

## Kategorie

`category` ist eine grobe Einordnung für die Anzeige. Meist kannst du sie weglassen:

| Ziele der Quest                                                | abgeleitete Kategorie |
|----------------------------------------------------------------|-----------------------|
| nur `ENTITY_KILL` und/oder `COMPLETE_ENCOUNTER`                | `FIGHTING`            |
| nur `DISCOVER_STRUCTURE`, `VISIT_LOCATION` und/oder `TALK_TO_NPC` | `EXPLORATION`      |
| nur `BLOCK_BREAK`, `CRAFT_ITEM` und/oder `DELIVERY`            | `FARMING`             |

Passen die Ziele zu verschiedenen Kategorien, etwa Abbauen und Kämpfen, musst du
`category` angeben. Ein angegebener Wert gilt immer.

## Schreibweise von Minecraft-Namen

Bei `target`, `tag` und `item` darfst du `minecraft:` weglassen: `stone` und
`minecraft:stone` sind dasselbe Ziel. Strukturen wie `VILLAGE` haben keinen Namespace.

## Regeln für IDs und Keys

Verwende für IDs am besten kleingeschriebene ASCII-Zeichen, Ziffern und
Unterstriche, zum Beispiel `supplies_for_the_watch`. Objective-Keys sind innerhalb
einer Quest eindeutig und sollten dauerhaft stabil sein.

Ändere veröffentlichte IDs oder Objective-Keys nicht nur aus optischen Gründen:
Gespeicherter Status und Fortschritt referenzieren diese technischen Schlüssel.
Den sichtbaren `name` oder `title` kannst du dagegen anpassen.

## Veraltete Quests

Mit `deprecated: true` bleibt die Questdefinition für Historie und Datenabgleich
bekannt, wird aber nicht mehr für neue Spieler geladen. Wie gespeicherte Daten
veralteter oder fehlender Definitionen behandelt werden, steuerst du über
`orphaned-quest-data.mode` in `config.yml`. `KEEP` ist der sichere Standard;
Löschmodi können gespeicherten Fortschritt dauerhaft entfernen.

## Änderungen testen

Lege die Datei im Datenordner `plugins/Adventara/quests/` ab und starte den
Server neu. Werden IDs, Objective-Keys oder NPC-IDs nicht gefunden, nennt die
Serverkonsole die fehlerhafte Definition. Das Plugin lädt ungültige
Questdefinitionen nicht als spielbare Quests.

## Umstieg vom alten Format

Quest- und Encounter-Dateien im alten Format werden nicht mehr gelesen. Findet Adventara
solche Dateien, startet das Plugin nicht und nennt alle alten Dateien des betroffenen
Ordners mit „uses the old quest format“ beziehungsweise „old encounter format“. Quests
werden vor Encountern geprüft. Es wird nichts übersprungen, daher geht durch alte Dateien
kein Spielerfortschritt verloren.

Vorhandene Dateien in `plugins/Adventara/quests/` und `plugins/Adventara/encounters/`
werden beim Update **nicht überschrieben**. Ersetze sie oder stelle sie um:

- Unveränderte mitgelieferte Dateien löschst du; Adventara kopiert beim Start die neue
  Fassung. `areas.yml` wird ebenfalls angelegt, wenn sie fehlt.
- Eigene oder geänderte Dateien stellst du nach der Tabelle um.

| Alt                                                  | Neu                                                        |
|------------------------------------------------------|------------------------------------------------------------|
| `questType: FARMING`                                 | `category: FARMING`, meist ganz weglassen                  |
| `method: DEFAULT`                                    | weglassen                                                  |
| `method: DIALOGUE`                                   | `start: { type: DIALOGUE }`                                |
| Requirement `TALK_TO_NPC` mit `npc`                  | `start: { type: NPC, npc: miner }`                         |
| Requirement `QUEST` mit `quest`                      | `requires: { quests: [first_quest] }`                      |
| Requirement `SKILL` mit `skill` und `level`          | `requires: { skills: { MINING: 3 } }`                      |
| `requirements: []`, `deprecated: false`              | weglassen                                                  |
| `objectives:` als Liste mit `- key: stone`           | `objectives:` mit dem Key als Eintrag: `stone:`            |
| `area:` mit `displayName`, `world`, `center`, `radius` | Eintrag in [`areas.yml`](./areas.md) und `area: north_road` |
| Belohnung `name: diamond`, `amount: 1`               | `rewards: { items: { diamond: 1 } }`                       |
| Belohnung `name: MONEY`, `amount: 50`                | `rewards: { money: 50 }`                                   |
| Belohnung `name: SKILL_XP_MINING`, `amount: 90`      | `rewards: { skill-xp: { MINING: 90 } }`                    |
| Encounter `spawn.world` und `spawn.center`           | `spawn.area`; `spawn.radius` kann bleiben                  |

Der Spielerfortschritt bleibt erhalten, solange IDs und Objective-Keys gleich bleiben.
