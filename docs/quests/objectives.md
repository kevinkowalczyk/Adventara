# Objectives und Ziele

Objectives legen fest, was ein Spieler tun muss. Eine Quest kann mehrere
Objectives enthalten. Jedes Objective hat einen eigenen Fortschrittszähler;
die Quest wird `READY`, wenn alle Objectives ihr Ziel erreicht haben.

Adventara kennt zwei Objective-Typen: `PROGRESS` für Ereignisse im Spiel und
`DELIVERY` für Gegenstände, die bei einem bestimmten NPC abgegeben werden.

```yaml
objectives:
  - key: harvest-wheat
    title: Harvest Wheat
    type: PROGRESS
    target: WHEAT
    amount: 16
```

`type` darf bei `PROGRESS` auch weggelassen werden; das ist der Standard.
Schreibst du den Typ ausdrücklich hin, ist für spätere Leser klar, was das Ziel
zählt.

| Feld     | Bedeutung                                                           |
|----------|---------------------------------------------------------------------|
| `key`    | stabiler technischer Schlüssel innerhalb der Quest                  |
| `title`  | sichtbare Bezeichnung des Ziels                                     |
| `type`   | `PROGRESS` oder `DELIVERY`; Standard ist `PROGRESS`                 |
| `target` | bei `PROGRESS`: Ereignis oder Spielinhalt, der Fortschritt auslöst  |
| `npc`    | bei `DELIVERY`: NPC-ID, der die Gegenstände entgegennimmt           |
| `item`   | bei `DELIVERY`: Minecraft-Materialschlüssel, zum Beispiel `oak_log` |
| `amount` | benötigte Anzahl; sollte immer ausdrücklich gesetzt werden          |
| `area`   | optionales Gebiet für Tötungsziele; Welt, Mittelpunkt und Radius     |

`PROGRESS` benötigt `target`. `DELIVERY` benötigt `npc` und `item` und darf
kein `target` enthalten. Die Validatoren prüfen diese Kombinationen beim Start.

## PROGRESS: Ereignisse im Spiel

```yaml
objectives:
  - key: defeat_goblins
    title: Defeat Goblin Scouts
    type: PROGRESS
    target: GOBLIN
    amount: 5
  - key: harvest_wheat
    title: Harvest Mature Wheat
    target: WHEAT
    amount: 8
```

Im ersten Ziel steht `GOBLIN` für Zombies. Im zweiten zählt nur vollständig
ausgewachsener Weizen. `WOOD` zählt das Abbauen von Holzstämmen; vom Spieler
platzierte Blöcke zählen bei Ressourcen-Zielen nicht. Ziele wie `VILLAGE`
zählen die Entdeckung unterschiedlicher Strukturen, nicht jeden erneuten
Besuch. Die komplette Liste steht in der
[Target-Referenz](../reference/quest-targets.md).

## Tötungsziele auf ein Gebiet begrenzen

Mit `area` kannst du ein Tötungsziel auf einen horizontalen Kreis in einer Welt
beschränken. Dieses vollständige Beispiel kann als `quests/area_test.yml` im
Datenordner des Plugins gespeichert werden:

```yaml
id: area_test
name: Defend Oakwood Village
description: Defeat three zombies within Oakwood Village.
questType: FIGHTING
deprecated: false

objectives:
  - key: zombies_in_area
    title: Defeat Zombies in Oakwood Village
    target: GOBLIN
    amount: 3
    area:
      displayName: Oakwood Village
      world: world
      center:
        x: 70
        z: 50
      radius: 20

rewards:
  - name: BREAD
    amount: 2

requirements: []
```

`GOBLIN` steht für Zombies. Drei passende Tötungen erfüllen das Ziel; beim
Abschluss erhält der Spieler zwei Brote. `requirements: []` macht die Quest
unabhängig von anderen Quests, Skills oder NPC-Gesprächen. Passe den Weltnamen
und die Position an deinen Server an, starte ihn neu und aktiviere die Quest
über `/quests`.

### Felder des Gebiets

| Feld          | Pflicht | Bedeutung                                             |
|---------------|---------|-------------------------------------------------------|
| `displayName` | nein    | sichtbarer Gebietsname im Quest-Journal               |
| `world`       | ja      | Name der Welt, in der Gegner besiegt werden müssen    |
| `center.x`    | ja      | X-Koordinate des Mittelpunkts                         |
| `center.z`    | ja      | Z-Koordinate des Mittelpunkts                         |
| `radius`      | ja      | Abstand vom Mittelpunkt in Blöcken; größer als null   |

Mittelpunkt und Radius müssen vollständige, endliche Zahlen sein.
Nachkommastellen sind erlaubt. Die Höhe spielt keine Rolle; eine Y-Koordinate
wird nicht angegeben.

Im Beispiel zählt der gesamte Kreis mit Mittelpunkt **X 70, Z 50** und
**20 Blöcken Radius** in der Welt `world`. Entscheidend ist die Position des
Gegners beim Tod. Die Kreisgrenze zählt mit; die Position des Spielers ist
unerheblich. Beispielsweise zählt ein Zombie bei X 90, Z 50, während einer
bei X 91, Z 50 außerhalb liegt. Gleiche Koordinaten in einer anderen Welt
zählen ebenfalls nicht.

### Anzeige im Quest-Journal

Das Journal zeigt für jedes Ziel den Gegnertyp und den Fortschritt mit der
benötigten Anzahl. Bei einem Gebiet mit `displayName` kommt der konfigurierte
Name als Zielort hinzu. Für das Beispiel sieht die Anzeige zu Beginn so aus:

```text
Target: Goblin
Location: Oakwood Village
Progress: 0/3
```

`displayName` ist frei wählbar und dient nur der Anzeige. Der Name verweist
nicht auf eine bestehende Struktur oder einen NPC und verändert das Gebiet
nicht. Maßgeblich bleiben `world`, `center` und `radius`.

Wenn du `displayName` weglässt oder einen leeren Namen angibst, zeigt das
Journal stattdessen die Welt, den Mittelpunkt und den Radius:

```text
Target: Goblin
World: world
Center: X 70, Z 50
Radius: 20 blocks
Progress: 0/3
```

Ohne den gesamten `area`-Abschnitt zählt das Ziel passende Gegner weiterhin
überall. Im Journal erscheint dann kein zusätzlicher Ortshinweis.

Gebiete sind für alle Gegner- und Tier-Targets verfügbar, beispielsweise
`GOBLIN`, `ARCHER` oder `COW`. Bei Ressourcen-, Erkundungs- und
`DELIVERY`-Zielen ist `area` nicht erlaubt.

## DELIVERY: Gegenstände bei einem NPC abgeben

```yaml
objectives:
  - key: deliver_oak_logs
    title: Deliver Oak Logs to the Miner
    type: DELIVERY
    npc: miner
    item: oak_log
    amount: 16
```

`npc` muss auf die ID eines Eintrags in `npcs.yml` verweisen. `item` ist ein
Materialname ohne Namespace-Präfix: Schreibe `oak_log`, nicht
`minecraft:oak_log`. Beim Abgeben müssen Quest und Objective aktiv sein, und
der Spieler muss am angegebenen NPC interagieren. Abgezogen werden passende
Gegenstände aus dem normalen Inventar des Spielers.

Teilabgaben sind erlaubt. Hat das Ziel Menge 16 und der Spieler gibt zunächst
4 ab, speichert Adventara `4/16` als normalen Questfortschritt. Beim nächsten
Besuch werden nur noch die fehlenden 12 angenommen. Ein Überangebot wird nicht
abgezogen.

Eine vollständige, spielbare Definition findest du in der
[Anleitung für Delivery-Quests](../guides/delivery-quest.md).

## Mehrere Objectives

```yaml
objectives:
  - key: harvest-wheat
    title: Harvest Wheat
    type: PROGRESS
    target: WHEAT
    amount: 16
  - key: harvest-carrots
    title: Harvest Carrots
    type: PROGRESS
    target: CARROT
    amount: 10
```

Die Quest wechselt erst zu `READY`, wenn alle Objectives erfüllt sind. In einer
Quest können `PROGRESS`- und `DELIVERY`-Objectives kombiniert werden.

Für Ziele ohne Gebiet darf jeder `target`-Wert innerhalb einer Quest nur einmal
vorkommen. Ziele mit `area` dürfen denselben Gegnertyp verwenden und werden
jeweils unabhängig geprüft. Liegt ein getöteter Gegner in mehreren passenden
Gebieten, erhöht er jedes dieser Ziele einmal. Ein zusätzliches Ziel ohne
Gebietsbegrenzung zählt dieselbe Tötung ebenfalls.
Mehrere `DELIVERY`-Objectives dürfen eigene Abgaben definieren.

## Kategorien

- **Gegner und Tiere:** Fortschritt durch passende Entity-Ereignisse
- **Blöcke und Ressourcen:** Fortschritt durch abgebaute natürliche Blöcke
- **Pflanzen:** nur vollständig ausgewachsene Pflanzen zählen
- **Exploration:** Eine konkrete Struktur wird pro Spieler nur einmal entdeckt.

Die vollständige Liste findest du unter
[Quest-Typen und Ziele](../reference/quest-targets.md).

::: tip Technische Keys und sichtbare Titel trennen
Nutze `key` für Stabilität und `title` für lesbare Texte. So kannst du die
Anzeige übersetzen oder umformulieren, ohne gespeicherten Fortschritt zu
verlieren.
:::
