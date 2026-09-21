# Erste Kampagne

Eine Kampagne gruppiert vorhandene Quests. Die Questdateien selbst enthalten
keine Kampagnen-ID; die Zuordnung erfolgt ausschließlich in der Kampagnendatei.

## Kampagne definieren

Erstelle `campaigns/village_supplies.yml`:

```yaml
id: village_supplies
name: Village Supplies
description: Help the village prepare its food reserves.

requirements: []

quests:
  - harvest_for_bakery

completion:
  final-quest: harvest_for_bakery

next-campaigns: []
```

Jeder Eintrag unter `quests` muss der `id` einer geladenen Quest entsprechen.
`final-quest` legt fest, welche Quest die Kampagne abschließt. Dadurch muss
nicht zwangsläufig jede enthaltene Quest abgeschlossen sein.

Nach einem Neustart erscheint die Kampagne im Kampagnenmenü. Eine verfügbare
Kampagne kann gestartet und anschließend verfolgt werden. Welche Kampagne
verfolgt wird, beeinflusst die Anzeige, nicht die Fortschrittsberechnung einer
laufenden Kampagne.

Weitere Felder und Folgekampagnen stehen in der
[Kampagnen-Referenz](../campaigns/definition.md).
