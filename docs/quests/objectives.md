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

Mit `area` kannst du ein Tötungsziel auf einen Kreis in einer Welt beschränken:

```yaml
objectives:
  - key: defend_village
    title: Besiege Goblins im Dorf
    target: GOBLIN
    amount: 20
    area:
      world: world
      center:
        x: 120
        z: -340
      radius: 20
```

`center` legt mit `x` und `z` den Mittelpunkt fest. `radius` ist der Abstand
vom Mittelpunkt in Blöcken und muss größer als null sein. `world` enthält den
Namen der Welt. Die Höhe spielt keine Rolle. Im Beispiel zählt der gesamte
horizontale Kreis mit einem Radius von 20 Blöcken.

Entscheidend ist die Position des Gegners beim Tod, einschließlich der
Kreisgrenze. Die Position des Spielers beeinflusst die Prüfung nicht.
Ohne `area` zählt das Ziel passende Gegner weiterhin überall.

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
