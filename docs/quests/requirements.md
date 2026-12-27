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
