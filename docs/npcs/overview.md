# NPCs

NPCs werden zentral in `npcs.yml` konfiguriert. Quests referenzieren sie über
eine stabile, technische ID.

```yaml
npcs:
  - id: farmer
    displayName: "Farmer"
    world: world
    x: 122.0
    y: 64.0
    z: -340.5
    yaw: 90.0
```

| Feld | Bedeutung |
| --- | --- |
| `id` | eindeutiger technischer Schlüssel für Questverweise |
| `displayName` | sichtbarer Name des NPCs |
| `world` | exakter Name der Minecraft-Welt |
| `x`, `y`, `z` | Position in dieser Welt |
| `yaw` | horizontale Blickrichtung |

Eine Quest bindet einen NPC so ein:

```yaml
requirements:
  - type: TALK_TO_NPC
    npc: farmer
```

Verwende in Questdefinitionen immer `id`, niemals `displayName`. Stelle außerdem
sicher, dass die konfigurierte Welt beim Laden des Plugins existiert.
