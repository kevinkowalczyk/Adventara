# Erste Kampagne

Eine Kampagne fasst vorhandene Quests zu einer Reihe zusammen. Die Questdateien
selbst enthalten keine Kampagnen-ID; die Zuordnung erfolgt ausschließlich in der
Kampagnendatei.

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

Die Reihenfolge unter `quests` ist zugleich die Reihenfolge im Story-Pfad.
Lege für verpflichtende Folgequests zusätzlich passende Quest-Voraussetzungen
fest; die Reihenfolge allein sperrt ihre Annahme nicht. **The Ember Banner**
verwendet fünf Kampagnen mit einer geschlossenen Pflichtkette, beschrieben unter
[Story einrichten](../guide/story-setup.md).

Jeder Eintrag unter `quests` muss der `id` einer geladenen Quest entsprechen.
`final-quest` legt fest, welche Quest die Kampagne abschließt. Deshalb müssen
nicht zwangsläufig alle enthaltenen Quests abgeschlossen sein.

Nach einem Neustart erscheint die Kampagne im Kampagnenmenü. Eine verfügbare
Kampagne kann gestartet und anschließend verfolgt werden. Die Auswahl
beeinflusst die Anzeige, nicht die Fortschrittsberechnung laufender Kampagnen.

Weitere Felder und Folgekampagnen stehen in der
[Kampagnen-Referenz](../campaigns/definition.md).
