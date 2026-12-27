# Erste eigene Quest

In dieser Anleitung erstellst du eine eigenständige Quest: Der Spieler erntet
acht Weizen und erhält anschließend Brot.

## 1. Datei anlegen

Erstelle im Ordner `quests/` die Datei `harvest_for_bakery.yml`:

```yaml
id: harvest_for_bakery
name: Harvest for the Bakery
description: Harvest wheat for the village bakery.

objectives:
  harvest-wheat:
    title: Harvest Wheat
    type: BLOCK_BREAK
    target: minecraft:wheat
    amount: 8

rewards:
  items:
    bread: 4
```

## 2. Definition verstehen

- `id` ist der dauerhaft eindeutige technische Schlüssel.
- `name` und `description` werden Spielern angezeigt.
- `objectives` enthält hier genau ein Fortschrittsziel mit dem Key `harvest-wheat`.
- `rewards` wird nach dem Abschluss vergeben.
- Weil `start` und `requires` fehlen, steht die Quest sofort im Journal zur Annahme bereit.
- Die Kategorie `FARMING` leitet Adventara aus dem Ziel ab.

## 3. Quest testen

Starte den Server neu, öffne `/quests` und suche die Quest. Aktiviere sie und
ernte vollständig ausgewachsenen Weizen. Nach acht passenden Ereignissen ist
die Quest bereit für den Abschluss. Öffne `/quests` und interagiere erneut mit
der Quest, um sie abzuschließen und die Belohnung zu erhalten.

Wenn sie nicht erscheint, prüfe zuerst die Serverkonsole und anschließend die
[Fehlerbehebung](../troubleshooting/index.md).

## Nächste Schritte

- weitere [Objectives](../quests/objectives.md) hinzufügen
- eine [Teilabgabe an einen NPC](./delivery-quest.md) erstellen
- eine [Voraussetzung](../quests/requirements.md) definieren
- die Quest in eine [Kampagne](./first-campaign.md) aufnehmen
