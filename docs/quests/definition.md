# Aufbau einer Questdatei

Jede YAML-Datei im Ordner `quests/` definiert genau eine Quest. Die technischen
Schlüssel sollten nach der Veröffentlichung stabil bleiben.

```yaml
id: supplies_for_the_watch
name: Supplies for the Watch
description: Harvest enough food to supply the night watch.
questType: FARMING
deprecated: false

objectives:
  - key: harvest-wheat
    title: Harvest Wheat
    target: WHEAT
    amount: 16

rewards:
  - name: STEAK
    amount: 4
  - name: SKILL_XP_FARMING
    amount: 45

requirements:
  - type: QUEST
    quest: timber_for_the_barricades
```

## Felder

| Feld | Pflicht | Bedeutung |
| --- | --- | --- |
| `id` | ja | eindeutiger, stabiler technischer Schlüssel |
| `name` | ja | sichtbarer Name der Quest |
| `description` | ja | sichtbare Beschreibung |
| `questType` | ja | `FARMING`, `FIGHTING` oder `EXPLORATION` |
| `deprecated` | ja | deaktiviert eine alte Definition kontrolliert |
| `objectives` | ja | Liste der messbaren Ziele |
| `rewards` | ja | Liste der Belohnungen; darf je nach Inhalt leer sein |
| `requirements` | ja | Liste der Voraussetzungen; `[]` bedeutet keine |

## Regeln für IDs und Keys

Verwende für IDs am besten kleingeschriebene ASCII-Zeichen, Ziffern und
Unterstriche, zum Beispiel `supplies_for_the_watch`. Objective-Keys sollten
innerhalb einer Quest eindeutig und dauerhaft stabil sein.

Ändere veröffentlichte IDs oder Objective-Keys nicht nur aus optischen Gründen:
Gespeicherter Status und Fortschritt referenzieren diese technischen Schlüssel.
Den sichtbaren `name` oder `title` kannst du dagegen anpassen.

## Veraltete Quests

Mit `deprecated: true` bleibt die Questdefinition für Historie und Datenabgleich
bekannt, wird aber nicht mehr wie eine aktive Quest behandelt. Das ist sicherer,
als eine Definition kommentarlos zu entfernen. Wie Daten veralteter oder
fehlender Definitionen behandelt werden, steuerst du über
`orphaned-quest-data.mode` in `config.yml`.
