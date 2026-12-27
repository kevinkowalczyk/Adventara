# Allgemeine Einstellungen

## Mitgelieferte Inhalte

```yaml
default-content:
  enabled: true
```

Bei `true` kopiert Adventara fehlende mitgelieferte Dateien beim Start in den
Plugin-Datenordner und lädt sie: Quests, Kampagnen, Dialoge, Encounter,
`npcs.yml`, `rewards.yml`, `areas.yml` und `achievements.yml`. Vorhandene Dateien werden nicht
überschrieben. Einzige Ausnahme: Eine `npcs.yml`, `rewards.yml` oder
`areas.yml` ohne jeden Text gilt als fehlend, weil die mitgelieferten Quests sie brauchen.

Bei `false` kopiert Adventara nichts davon und ignoriert mitgelieferte Dateien in
`quests/`, `campaigns/`, `dialogues/` und `encounters/`; eigene Definitionen im
Plugin-Datenordner werden weiterhin geladen.

Du kannst auch nachträglich auf `false` umstellen. Eine bereits kopierte `npcs.yml` oder
`achievements.yml` ignoriert Adventara dann, solange du sie nicht geändert hast; das Log
nennt die Datei. `rewards.yml` und `areas.yml`
bleiben nutzbar, weil sie auf keine anderen Inhalte verweisen.

::: warning Geänderte Dateien
Eine geänderte `npcs.yml` oder `achievements.yml` gehört dir und wird immer geladen. Das
gilt auch für die unveränderte Kopie aus einer älteren Plugin-Version, wenn sich die
mitgelieferte Datei seitdem geändert hat. Verweist sie noch auf mitgelieferte Dialoge,
Quests oder Kampagnen, startet das Plugin nicht. Entferne diese Einträge oder lösche die
Datei.
:::

## Optionale Dateien und Ordner

Nur was du nutzt, muss vorhanden sein. Fehlt eine dieser Quellen oder ist sie leer,
gibt es keine Definitionen dieser Art. Adventara startet normal und schreibt eine
Zeile ins Log, zum Beispiel `No NPC definitions found (npcs.yml missing or empty)`.

| Quelle             | Wenn sie fehlt oder leer ist                                                  |
|--------------------|-------------------------------------------------------------------------------|
| `npcs.yml`         | Es erscheinen keine NPCs.                                                     |
| `rewards.yml`      | Quests können nur Geld und Skill-Erfahrung vergeben.                          |
| `areas.yml`        | Es gibt keine [Gebiete](../quests/areas.md); weder Quests noch Encounter können auf eines verweisen. |
| `achievements.yml` | Das Menü zeigt einen Hinweis. Blockabbau und Kills werden nicht mitgezählt; später ergänzte Achievements beginnen dort bei null. |
| `campaigns/`       | Das Menü zeigt einen Hinweis; alle Quests sind eigenständig.                  |
| `dialogues/`       | Ein Rechtsklick auf einen NPC öffnet direkt sein Questmenü.                   |
| `encounters/`      | Es gibt keine Wellenkämpfe.                                                   |

Mit `default-content.enabled: true` werden fehlende Dateien stattdessen wieder
kopiert. Als leer gilt auch eine Datei, die nur Kommentare oder einen Schlüssel ohne
Einträge enthält, etwa `npcs:`. Leere Dateien innerhalb eines Ordners überspringt
Adventara.

Verweise prüft Adventara weiterhin streng. Nennt eine Quest einen NPC, ein Gebiet oder
eine Belohnung, die es nicht gibt, startet das Plugin nicht. Die Meldung nennt Datei,
ID und Feld, egal ob die Zieldatei fehlt oder nur der Eintrag:

```text
quests/stones.yml (stones_for_the_wall): 'start.npc' does not exist: captain
```

Dasselbe gilt für Kampagnen mit unbekannten Quests, für Dialoge mit unbekannten Quests
oder Encountern, für NPCs mit unbekannten Dialogen und für Achievements mit
unbekannten Quests oder Kampagnen. Auch fehlerhaftes YAML ist nicht dasselbe wie eine
leere Datei; siehe [Fehlerbehebung](../troubleshooting/index.md).

## Verwaiste Questdaten

```yaml
orphaned-quest-data:
  mode: KEEP
```

| Modus               | Verhalten                                                          |
|---------------------|--------------------------------------------------------------------|
| `KEEP`              | Daten werden nicht automatisch entfernt. Sicherster Standard.      |
| `DELETE_DEPRECATED` | Daten ausdrücklich als veraltet markierter Quests werden entfernt. |
| `DELETE_MISSING`    | Daten von Quest-IDs ohne geladene Definition werden entfernt.      |

::: danger Löschmodi bewusst einsetzen
Automatisches Löschen kann gespeicherten Spielerfortschritt dauerhaft entfernen.
Erstelle vorher ein Datenbank-Backup und prüfe, ob alle erwarteten Questdateien
beim Start tatsächlich geladen werden.
:::

Für eine geplante Ablösung ist `deprecated: true` meist besser, als die Datei
sofort zu entfernen. So bleibt die Absicht explizit und kontrollierbar.
