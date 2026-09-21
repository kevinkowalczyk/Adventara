# Erste eigene Quest

In dieser Anleitung entsteht eine eigenständige Quest, bei der ein Spieler
acht Weizen erntet und anschließend Brot erhält.

## 1. Datei anlegen

Erstelle im Ordner `quests/` die Datei `harvest_for_bakery.yml`:

```yaml
id: harvest_for_bakery
name: Harvest for the Bakery
description: Harvest wheat for the village bakery.
questType: FARMING
deprecated: false

objectives:
  - key: harvest-wheat
    title: Harvest Wheat
    target: WHEAT
    amount: 8

rewards:
  - name: BREAD
    amount: 4

requirements: []
```

## 2. Definition verstehen

- `id` ist der dauerhaft eindeutige technische Schlüssel.
- `name` und `description` werden Spielern angezeigt.
- `questType` ordnet die Quest fachlich ein.
- `deprecated: false` aktiviert die Definition.
- `objectives` enthält hier genau ein Fortschrittsziel.
- `rewards` wird nach Abschluss vergeben.
- `requirements: []` bedeutet, dass keine weitere Voraussetzung besteht.

## 3. Quest testen

Starte den Server neu, öffne `/quests` und suche die Quest. Aktiviere sie und
ernte vollständig ausgewachsenen Weizen. Nach acht passenden Ereignissen ist
die Quest bereit zum Abschluss.

Wenn sie nicht erscheint, prüfe zuerst die Serverkonsole und anschließend die
[Fehlerbehebung](../troubleshooting/index.md).

## Nächste Schritte

- weitere [Objectives](../quests/objectives.md) hinzufügen
- eine [Voraussetzung](../quests/requirements.md) definieren
- die Quest in eine [Kampagne](./first-campaign.md) aufnehmen
