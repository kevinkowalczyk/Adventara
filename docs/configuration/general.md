# Allgemeine Einstellungen

## Mitgelieferte Inhalte

```yaml
default-content:
  enabled: true
```

Bei `true` kopiert Adventara fehlende mitgelieferte Quest- und Kampagnendateien
beim Start in den Plugin-Datenordner und lädt sie. Vorhandene Dateien werden
nicht überschrieben. Bei `false` werden die Standarddateien ignoriert; eigene
Definitionen im Plugin-Datenordner werden weiterhin geladen.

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
