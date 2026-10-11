# Voraussetzungen

Requirements bestimmen, ob eine Quest für einen Spieler freigeschaltet werden
kann. Mehrere Einträge müssen gleichzeitig erfüllt sein (UND-Verknüpfung). Eine
Quest mit Quest- und NPC-Requirement braucht also beides.

## Abgeschlossene Quest

```yaml
requirements:
  - type: QUEST
    quest: timber_for_the_barricades
```

`quest` ist die ID einer anderen Quest. Diese muss den Status `COMPLETED` haben;
es reicht nicht, sie nur zu aktivieren oder auf `READY` zu bringen.

## Skill-Level

```yaml
requirements:
  - type: SKILL
    skill: WOODCUTTING
    level: 5
```

Unterstützte Skills sind `MINING`, `WOODCUTTING`, `COMBAT` und `FARMING`.
Der Spieler muss mindestens das angegebene Level besitzen.

## NPC-Interaktion

```yaml
requirements:
  - type: TALK_TO_NPC
    npc: farmer
```

`npc` verweist auf eine ID aus `npcs.yml`. Dieses Requirement ist an eine
Interaktion gebunden: Die Quest wird beim passenden NPC angeboten. Sind alle
übrigen Voraussetzungen erfüllt, schaltet ein Klick im NPC-Menü die Quest frei
und nimmt sie zugleich an.
Eine Voraussetzung `TALK_TO_NPC` entnimmt noch keine Gegenstände. Für eine
Abgabe verwendest du zusätzlich oder stattdessen ein Objective vom Typ
[`DELIVERY`](./objectives.md#delivery-gegenstaende-bei-einem-npc-abgeben).

## Keine Voraussetzungen

```yaml
requirements: []
```

Verwende eine leere Liste ausdrücklich. So ist sofort erkennbar, dass die Quest
bewusst keine Requirements hat.
