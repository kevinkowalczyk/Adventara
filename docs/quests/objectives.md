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

Jedes `PROGRESS`-Objective einer Quest benötigt einen eigenen `target`-Wert.
Zwei getrennte Fortschrittsziele mit demselben Target in einer Quest werden bei
der Validierung abgelehnt. Erstelle dafür ein gemeinsames Objective mit der
gewünschten Gesamtmenge. Mehrere `DELIVERY`-Objectives dürfen dagegen eigene
Abgaben definieren.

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
