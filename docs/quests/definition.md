# Aufbau einer Questdatei

Jede YAML-Datei im Ordner `quests/` definiert genau eine Quest. Adventara lädt
`.yml`- und `.yaml`-Dateien beim Serverstart und prüft die Felder und Verweise.
Eine gültige Definition wird anschließend für das Spiel geladen. Die technischen
Schlüssel sollten nach der Veröffentlichung stabil bleiben.

```yaml
id: supplies_for_the_watch
name: Supplies for the Watch
description: Bring eight oak logs to the miner for Ashwood's watch posts.
questType: FARMING
deprecated: false

objectives:
  - key: deliver_oak_logs
    title: Deliver Oak Logs to the Miner
    type: DELIVERY
    npc: miner
    item: oak_log
    amount: 8

rewards:
  - name: BREAD
    amount: 4
  - name: MONEY
    amount: 12

requirements:
  - type: QUEST
    quest: timber_for_the_barricades
  - type: TALK_TO_NPC
    npc: miner
```

## Felder

| Feld           | Pflicht | Bedeutung                                                      |
|----------------|---------|----------------------------------------------------------------|
| `id`           | ja      | eindeutiger, stabiler technischer Schlüssel                    |
| `name`         | ja      | sichtbarer Name der Quest                                      |
| `description`  | ja      | sichtbare Beschreibung                                         |
| `method`       | nein    | Angebotsweg: `DEFAULT` oder `DIALOGUE`; Standard ist `DEFAULT` |
| `questType`    | ja      | `FARMING`, `FIGHTING` oder `EXPLORATION`                       |
| `deprecated`   | nein    | markiert eine alte Definition; Standard ist `false`            |
| `objectives`   | ja      | Liste der messbaren Ziele                                      |
| `rewards`      | ja      | mindestens eine Belohnung                                      |
| `requirements` | nein    | Voraussetzungen; weglassen oder `[]` bedeutet keine            |

`questType` ist eine grobe Kategorie für die Anzeige (`FARMING`, `FIGHTING`
oder `EXPLORATION`). Welche Aktion tatsächlich Fortschritt auslöst, bestimmt
jedes einzelne Objective über seinen Objective-Typ und gegebenenfalls `target`.
Die Objective-Typen sind [BLOCK_BREAK, ENTITY_KILL, DISCOVER_STRUCTURE und DELIVERY](./objectives.md).

`method` legt fest, wie eine Quest angeboten wird. Ohne Angabe gilt `DEFAULT`:
Die Quest folgt dem normalen Freischaltungs- und Quest-Menü-Ablauf. Mit
`DIALOGUE` wird sie über ein NPC-Gespräch angenommen. Solange sie noch nicht
angenommen wurde, bleibt sie aus den Quest-Menüs ausgeblendet. Nach der Annahme
ist sie dort für Fortschritt und Abgabe sichtbar. Eine Schritt-für-Schritt-
Anleitung steht unter [Dialoge für NPCs](../dialogues/overview.md#quest-method).

Mehrere Requirements gelten gemeinsam: Die Quest wird erst freigeschaltet,
wenn **alle** erfüllt sind. Zum Beispiel kann eine Quest sowohl den Abschluss
einer vorherigen Quest als auch ein Gespräch mit einem NPC verlangen.

## Regeln für IDs und Keys

Verwende für IDs am besten kleingeschriebene ASCII-Zeichen, Ziffern und
Unterstriche, zum Beispiel `supplies_for_the_watch`. Objective-Keys sollten
innerhalb einer Quest eindeutig und dauerhaft stabil sein.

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
