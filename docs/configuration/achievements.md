# Achievements

Achievements werden in `achievements.yml` unter einem eindeutigen Schlüssel
definiert:

```yaml
achievements:
  QUEST_HUNTER:
    title: "Quest Hunter"
    description: "You completed 5 quests"
    rank: GOLD
    requirement:
      type: QUEST_COMPLETED
      amount: 5
```

## Ränge

`BEGINNER`, `BRONZE`, `SILVER`, `GOLD`, `DIAMOND`

## Unterstützte Bedingungen

- `QUEST_COMPLETED` – beliebige abgeschlossene Quests
- `FIGHTING_QUEST_COMPLETED` – abgeschlossene Kampfquests
- `WOOD_QUEST_COMPLETED` – abgeschlossene holzbezogene Quests

`amount` bestimmt die erforderliche Anzahl. Der Schlüssel unter `achievements`
sollte nach Veröffentlichung stabil bleiben.
