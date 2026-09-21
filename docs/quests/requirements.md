# Voraussetzungen

Requirements bestimmen, ob eine Quest für einen Spieler freigeschaltet werden
kann. Mehrere Einträge müssen gleichzeitig erfüllt sein.

## Abgeschlossene Quest

```yaml
requirements:
  - type: QUEST
    quest: timber_for_the_barricades
```

`quest` ist die ID der vorausgesetzten Quest.

## Skill-Level

```yaml
requirements:
  - type: SKILL
    skill: WOODCUTTING
    level: 5
```

Unterstützte Skills sind `MINING`, `WOODCUTTING`, `COMBAT` und `FARMING`.

## NPC-Interaktion

```yaml
requirements:
  - type: TALK_TO_NPC
    npc: farmer
```

`npc` verweist auf eine ID aus `npcs.yml`. Dieses Requirement ist an eine
Interaktion gebunden: Die Quest wird im Kontext des passenden NPCs angeboten.

## Keine Voraussetzungen

```yaml
requirements: []
```

Verwende eine leere Liste ausdrücklich. So ist sofort erkennbar, dass die Quest
bewusst keine Requirements hat.
