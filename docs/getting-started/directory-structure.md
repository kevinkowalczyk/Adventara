# Dateien und Ordner

Die folgenden Dateien und Ordner liegen im Adventara-Datenordner des Servers:

```text
plugins/Adventara/
├── config.yml
├── messages.yml
├── abilities.yml
├── achievements.yml
├── npcs.yml
├── rewards.yml
├── areas.yml
├── xpcurve.yml
├── dialogues/
│   └── eigenes_gespraech.yml
├── encounters/
│   └── eigener_angriff.yml
├── quests/
│   └── eigene_quest.yml
└── campaigns/
    └── eigene_kampagne.yml
```

Der Ordnername folgt derzeit dem technischen Plugin-Namen `Adventara` aus
`plugin.yml`; die sichtbare Produktbezeichnung ist Adventara.

| Pfad               | Aufgabe                                                   |
|--------------------|-----------------------------------------------------------|
| `config.yml`       | allgemeine Einstellungen und Umgang mit Questdefinitionen |
| `messages.yml`     | Titel, Untertitel und Sounds für Benachrichtigungen       |
| `abilities.yml`    | Stärke von Fähigkeiten auf bestimmten Skill-Leveln        |
| `achievements.yml` | Definition der Achievements                               |
| `npcs.yml`         | IDs, Namen und Positionen der NPCs                        |
| `rewards.yml`      | Gegenstände, die Quests als Belohnung vergeben            |
| `areas.yml`        | Gebiete, auf die Quests und Encounter verweisen           |
| `encounters/`      | Gebiete, Gegner und Wellen für NPC-Begegnungen             |
| `dialogues/`       | Gespräche und Antworten für NPCs                          |
| `xpcurve.yml`      | benötigte Erfahrung pro Skill-Level                       |
| `quests/`          | eine YAML-Datei pro Quest                                 |
| `campaigns/`       | eine YAML-Datei pro Kampagne                              |

`achievements.yml`, `npcs.yml`, `rewards.yml`, `areas.yml`, `campaigns/`, `dialogues/`
und `encounters/` sind [optional](../configuration/general.md#optionale-dateien-und-ordner).

Dateinamen erleichtern die Orientierung. Intern referenziert Adventara Quests,
Kampagnen, Encounters und NPCs jedoch über ihre jeweilige `id`.

::: warning IDs nach Veröffentlichung nicht leichtfertig ändern
Eine neue ID wird als neuer Inhalt behandelt. Bereits gespeicherter
Spielerfortschritt kann dann nicht mehr der ursprünglichen Definition
zugeordnet werden.
:::
