# Voraussetzungen

Unter `requires` legst du fest, wann eine Quest für einen Spieler freigeschaltet werden
kann. Alle Angaben müssen gleichzeitig erfüllt sein (UND-Verknüpfung). Ohne `requires`
gibt es keine Voraussetzungen.

```yaml
requires:
  quests: [timber_for_the_barricades]
  skills:
    WOODCUTTING: 5
```

## Abgeschlossene Quests

`quests` ist eine Liste von Quest-IDs. Jede dieser Quests muss den Status `COMPLETED`
haben; es reicht nicht, sie nur zu aktivieren oder auf `READY` zu bringen. Quests, die
sich im Kreis voraussetzen, meldet Adventara beim Start.

## Skill-Level

`skills` ordnet jedem Skill das Mindestlevel zu. Unterstützte Skills sind `MINING`,
`WOODCUTTING`, `COMBAT` und `FARMING`. Der Spieler muss mindestens das angegebene Level
besitzen.

## Annahme bei einem NPC

Soll der Spieler die Quest bei einem NPC annehmen, steht das nicht unter `requires`, sondern
unter [`start`](./definition.md#wie-der-spieler-die-quest-erhalt):

```yaml
start:
  type: NPC
  npc: farmer
```

Soll der Spieler *nach* der Annahme der Quest mit einem NPC sprechen, verwende stattdessen
ein Ziel vom Typ [`TALK_TO_NPC`](./objectives.md#mit-einem-npc-sprechen). `start` (und
die interne Voraussetzung `TalkToNpcRequirement`) bestimmen nur die Freischaltung und
Annahme; das Gespräch zur Annahme zählt nie für ein `TALK_TO_NPC`-Ziel derselben Quest.
