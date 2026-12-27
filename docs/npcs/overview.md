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

Ohne NPCs brauchst du die Datei nicht; siehe
[Optionale Dateien und Ordner](../configuration/general.md#optionale-dateien-und-ordner).

Eine Quest bindet einen NPC so ein:

```yaml
start:
  type: NPC
  npc: miner
```

Verwende in Questdefinitionen immer `id`, niemals `displayName`. Die konfigurierte Welt
sollte nach dem Serverstart geladen sein; fehlt sie, gibt Adventara eine Warnung in der
Konsole aus und startet trotzdem.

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

Der Questeintrag `start.type: NPC` sorgt dafür, dass eine Quest im Questmenü des
angegebenen NPCs angeboten und dort in einem Schritt freigeschaltet und angenommen wird. Es prüft nicht,
ob der Spieler Gegenstände im Inventar hat.

Für eine Abgabe verwendest du ein Objective vom Typ `DELIVERY`:

```yaml
objectives:
  deliver_ore:
    title: Deliver Iron Ore
    type: DELIVERY
    npc: miner
    item: iron_ore
    amount: 12
```

Der Spieler muss die Quest aktivieren und sie bei diesem NPC abgeben. Auch
Teilabgaben werden als Fortschritt gespeichert. Eine vollständige Definition
steht in der [Anleitung für Delivery-Quests](../guides/delivery-quest.md).

## Wann erscheinen NPCs?

Ein konfigurierter NPC erscheint als unbeweglicher Dorfbewohner, sobald sein Gebiet
in der Welt geladen ist. Sein sichtbarer Name und seine Blickrichtung stammen aus
`npcs.yml`. Verlässt das Gebiet den geladenen Bereich, wird die Darstellung entfernt;
beim erneuten Laden erscheint der NPC wieder. Gespräche und Questangebote bleiben an
dieselbe NPC-ID gebunden.

Die Welt muss verfügbar sein und die Position sollte auf einer geeigneten Fläche liegen.
Wenn ein NPC nicht erscheint, prüfe zuerst Weltname und Koordinaten und anschließend
die Konsole auf eine Meldung mit seiner ID. Wiederholtes Laden desselben Gebiets soll
keine zusätzlichen Dorfbewohner erzeugen.

Starte den Server nach Änderungen an den NPC-Dateien vollständig neu. Ein Deaktivieren
des Plugins im laufenden Folia-Server kann die sofortige Entfernung aller NPCs nicht
garantieren. Verwende für diesen Ablauf deshalb einen vollständigen Serverneustart.
