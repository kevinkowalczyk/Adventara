# Quest mit NPC

Eine Quest kann erst verfügbar werden, nachdem ein Spieler mit einem bestimmten
NPC gesprochen hat. Dafür wird die NPC-ID als Voraussetzung hinterlegt.

## NPC definieren

Ergänze `npcs.yml`:

```yaml
npcs:
  - id: baker
    displayName: "Baker"
    world: world
    x: 120.5
    y: 64.0
    z: -340.5
    yaw: 90.0
```

## Voraussetzung ergänzen

Füge der Quest folgende Voraussetzung hinzu:

```yaml
requirements:
  - type: TALK_TO_NPC
    npc: baker
```

Der Wert bei `npc` verweist auf die `id`, nicht auf `displayName`. Das ist
wichtig, weil sich der sichtbare Name später ändern darf, ohne Verweise zu
brechen.

Nach einem Neustart wird die Quest bei der Interaktion mit dem NPC angeboten.
Weitere NPC-Felder beschreibt der [NPC-Überblick](../npcs/overview.md).
