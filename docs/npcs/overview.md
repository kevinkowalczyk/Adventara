# NPCs

NPCs werden zentral in `npcs.yml` konfiguriert. Quests referenzieren sie über
eine stabile, technische ID.

```yaml
npcs:
  - id: miner
    displayName: "Miner"
    world: world
    x: 122.0
    y: 64.0
    z: -340.5
    yaw: 90.0
    dialogues:
      - miner_intro
      - miner_after_delivery
```

| Feld          | Bedeutung                                           |
|---------------|-----------------------------------------------------|
| `id`          | eindeutiger technischer Schlüssel für Questverweise |
| `displayName` | sichtbarer Name des NPCs                            |
| `world`       | exakter Name der Minecraft-Welt                     |
| `x`, `y`, `z` | Position in dieser Welt                             |
| `yaw`         | horizontale Blickrichtung                           |
| `dialogues`   | optionale Liste von Dialog-IDs aus `dialogues/`     |

Eine Quest bindet einen NPC so ein:

```yaml
requirements:
  - type: TALK_TO_NPC
    npc: miner
```

Verwende in Questdefinitionen immer `id`, niemals `displayName`. Stelle außerdem
sicher, dass die konfigurierte Welt beim Laden des Plugins existiert.

Wenn `dialogues` gesetzt ist, prüft Adventara beim Rechtsklick die Bedingungen
der aufgeführten Dialoge und zeigt den passendsten an. Die Antwort
`OPEN_QUESTS` öffnet das NPC-Quest-Menü. Ohne passenden Dialog öffnet sich das
Quest-Menü direkt. Eine Datei `dialogues/miner_intro.yml` muss für den ersten
Verweis vorhanden sein. Eine Anleitung zum Erstellen von Dialogen findest du
unter [Dialoge für NPCs](../dialogues/overview.md).

Während des Gesprächs bleibt der Spieler stehend an seiner Position und
kann sich nicht fortbewegen. Die Antworten erscheinen im Chat. W markiert die
vorherige, S die nächste Antwort; die Markierung erscheint zusätzlich in der
Aktionsleiste. Die Sprungtaste (standardmäßig Leertaste) bestätigt die Antwort.
Mit der Schleichtaste kann der Spieler das Gespräch jederzeit beenden. Beim
Ende des Dialogs sowie beim Verlassen, Tod oder Teleportieren wird die
Bewegungssperre entfernt.

## Questgespräch und Gegenstandsabgabe

Ein `TALK_TO_NPC`-Requirement sorgt dafür, dass eine Quest beim angegebenen NPC
angeboten und durch die Interaktion freigeschaltet werden kann. Es prüft nicht,
ob der Spieler Gegenstände im Inventar hat.

Für eine Abgabe verwendest du ein Objective vom Typ `DELIVERY`:

```yaml
objectives:
  - key: deliver_ore
    title: Deliver Iron Ore
    type: DELIVERY
    npc: miner
    item: iron_ore
    amount: 12
```

Der Spieler muss die Quest aktivieren und sie bei diesem NPC abgeben. Auch
Teilabgaben werden als Fortschritt gespeichert. Eine vollständige Definition
steht in der [Anleitung für Delivery-Quests](../guides/delivery-quest.md).
