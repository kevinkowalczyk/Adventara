# Gebiete in `areas.yml`

Orte für Kämpfe, Besuchsziele und Encounter stehen einmal in `plugins/Adventara/areas.yml`. Quests und
Encounter verweisen nur auf ihre ID. Verschiebst du ein Gebiet, änderst du es dort an
einer Stelle.

```yaml
areas:
  north_road:
    name: North Road
    world: world
    center:
      x: 145
      z: -405
    radius: 48
```

| Feld                   | Pflicht | Bedeutung                                        |
|------------------------|---------|--------------------------------------------------|
| Schlüssel              | ja      | ID, mit der Quests und Encounter das Gebiet nennen |
| `name`                 | nein    | sichtbarer Ortsname im Journal                   |
| `world`                | ja      | exakter Name der Minecraft-Welt                  |
| `center.x`, `center.z` | ja      | Mittelpunkt des Kreises                          |
| `radius`               | ja      | positiver Radius in Blöcken                      |

Ein Gebiet ist ein horizontaler Kreis; eine Höhe wird nicht angegeben. Mittelpunkt und
Radius müssen endliche Zahlen sein, Nachkommastellen sind erlaubt.

So verwendest du es:

- in einem Kill-Ziel: [`area: north_road`](./objectives.md#den-kampf-auf-ein-gebiet-begrenzen)
- in einem Besuchsziel: [`area: old_watchtower`](./objectives.md#einen-bestimmten-ort-erreichen)
- in einem Encounter: [`spawn: { area: north_road }`](../encounters/definition.md#das-gebiet-auswahlen)

Die Datei ist optional. Die mitgelieferte Fassung wird angelegt, wenn die Datei fehlt
oder keinen Text enthält und `default-content.enabled` aktiv ist. Beim Start meldet
Adventara alle Fehler auf einmal, etwa `areas.north_road.radius`. Verweist eine Quest
oder ein Encounter auf eine unbekannte ID, startet das Plugin nicht. Ist eine
konfigurierte Welt nach dem Serverstart nicht geladen, gibt Adventara eine Warnung in
der Konsole aus und startet trotzdem.
