# Quest mit Teilabgabe

Mit dem Objective-Typ `DELIVERY` können Spieler Gegenstände bei einem NPC
abgeben. Teilmengen werden sofort als Questfortschritt gespeichert.

## 1. NPC-ID verwenden

In `npcs.yml` ist zum Beispiel dieser NPC definiert:

```yaml
npcs:
  - id: miner
    displayName: "Miner"
    world: world
    x: 120.5
    y: 64.0
    z: -340.5
    yaw: 90.0
```

Im Quest-Objective wird `miner` als technische ID verwendet. `displayName` ist
nur der Name, den Spieler sehen.

## 2. Delivery-Quest definieren

Erstelle `quests/timber_for_the_miner.yml`:

```yaml
id: timber_for_the_miner
name: Timber for the Miner
description: Bring oak logs to the miner so the watch posts can be reinforced.

objectives:
  deliver_oak_logs:
    title: Deliver Oak Logs
    type: DELIVERY
    npc: miner
    item: oak_log
    amount: 16

rewards:
  items:
    iron_ingot: 3
  money: 10
```

`DELIVERY` verwendet `npc` und `item` anstelle von `target`. Der Materialname
ist ein Materialname wie `oak_log`; `minecraft:oak_log` bedeutet dasselbe.

## 3. Teilabgabe im Spiel

Der Spieler aktiviert die Quest und öffnet das Menü des Miners. Eine Abgabe
nimmt höchstens die Menge an, die noch fehlt. Bei 16 benötigten Eichenstämmen
werden beispielsweise zunächst 5 angenommen und als `5/16` gespeichert. Bei
der nächsten Abgabe werden maximal die übrigen 11 angenommen. Liegen mehr als
11 passende Gegenstände im Inventar, bleiben die überschüssigen im Inventar.

Wenn alle Objectives der Quest erfüllt sind, wird sie `READY`. Der Spieler
schließt sie anschließend im Questmenü ab und erhält die Belohnungen.

## Optional: Annahme beim NPC

Soll der Spieler die Quest beim Miner annehmen, füge diesen Block hinzu:

```yaml
start:
  type: NPC
  npc: miner
```

Eine vorherige Quest kannst du zusätzlich über `requires.quests` verlangen; alle
Angaben müssen erfüllt sein. Die
[Voraussetzungen](../quests/requirements.md) erklären die Möglichkeiten.
