# Allgemeine Einstellungen

## Mitgelieferte Inhalte

```yaml
default-content:
  enabled: true
```

Bei `true` stellt Adventara die mitgelieferten Quests und Kampagnen bereit. Bei
`false` werden diese Standardinhalte ignoriert; eigene Definitionen im
Plugin-Datenordner werden weiterhin geladen.

## Verwaiste Questdaten

```yaml
orphaned-quest-data:
  mode: KEEP
```

| Modus | Verhalten |
| --- | --- |
| `KEEP` | Daten werden nicht automatisch entfernt. Sicherster Standard. |
| `DELETE_DEPRECATED` | Daten ausdrücklich als veraltet markierter Quests werden entfernt. |
| `DELETE_MISSING` | Daten von Quest-IDs ohne geladene Definition werden entfernt. |

::: danger Löschmodi bewusst einsetzen
Automatisches Löschen kann gespeicherten Spielerfortschritt dauerhaft entfernen.
Erstelle vorher ein Datenbank-Backup und prüfe, ob alle erwarteten Questdateien
beim Start tatsächlich geladen werden.
:::

Für eine geplante Ablösung ist `deprecated: true` meist besser als das sofortige
Entfernen der Datei. So bleibt die Absicht explizit und kontrollierbar.
