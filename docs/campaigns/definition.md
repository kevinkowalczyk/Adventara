# Aufbau einer Kampagnendatei

Jede YAML-Datei im Ordner `campaigns/` definiert eine Kampagne:

```yaml
id: broken_banner
name: "The Broken Banner"
description: "Pursue the retreating raiders and end the threat."

requirements:
  - type: CAMPAIGN_COMPLETED
    campaign: ashwood_alarm

quests:
  - rebuild_the_arsenal
  - scouts_on_the_road
  - storm_the_raider_camp
  - last_stand_at_dawn

completion:
  final-quest: last_stand_at_dawn

next-campaigns: []
```

## Felder

| Feld | Bedeutung |
| --- | --- |
| `id` | eindeutige und stabile Kampagnen-ID |
| `name` | sichtbarer Name |
| `description` | sichtbare Beschreibung |
| `requirements` | Voraussetzungen zur Freischaltung |
| `quests` | geordnete Liste der enthaltenen Quest-IDs |
| `completion.final-quest` | Quest, deren Abschluss die Kampagne beendet |
| `next-campaigns` | IDs möglicher Folgekampagnen |

## Voraussetzungen und Folgekampagnen

Aktuell unterstützt eine Kampagne das Requirement `CAMPAIGN_COMPLETED`:

```yaml
requirements:
  - type: CAMPAIGN_COMPLETED
    campaign: ashwood_alarm
```

Nach dem Abschluss können die Definitionen aus `next-campaigns` geprüft und
verfügbar werden. Die Gegenreferenz als Requirement macht ausdrücklich sichtbar,
warum eine Kampagne gesperrt ist.

## Wichtige Konsistenzregeln

Adventara prüft beim Start alle Kampagnen gemeinsam. Bei einem Verstoß startet das
Plugin nicht, und die Konsole nennt alle Fehler mit Kampagne und Feld:

- Jede `id` ist vorhanden und kommt nur einmal vor.
- Jede Quest-ID muss existieren und darf nur in einer Kampagne stehen.
- `final-quest` muss eine Quest derselben Kampagne sein.
- Jede ID unter `requirements` und `next-campaigns` muss eine bekannte Kampagne bezeichnen.
- Kampagnen dürfen sich über `requirements` nicht gegenseitig voraussetzen, sonst
  ließe sich keine davon freischalten.

Technische IDs sollten nach Veröffentlichung stabil bleiben.
