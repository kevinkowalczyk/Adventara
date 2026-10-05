# Aufbau der Achievement-Datei

Alle Achievements stehen in einer gemeinsamen `achievements.yml` unter
`achievements`. Der Schlüssel jedes Eintrags ist seine eindeutige, stabile ID.
Er ist unabhängig von Bedingungstyp, Rang und sichtbarem Titel.

```yaml
achievements:
  QUEST_HUNTER:
    title: Quest Hunter
    description: Complete five quests
    category: Quests
    rank: GOLD
    sort-order: 10
    requirement:
      type: QUEST_COMPLETED
      target: "*"
      amount: 5

  QUEST_EXPERT:
    title: Quest Expert
    description: Complete twenty five quests
    category: Quests
    rank: DIAMOND
    sort-order: 20
    prerequisites:
      - QUEST_HUNTER
    requirement:
      type: QUEST_COMPLETED
      target: "*"
      amount: 25
```

## Felder

| Feld                 | Pflicht          | Bedeutung                                                            |
|----------------------|------------------|----------------------------------------------------------------------|
| Achievement-ID       | ja               | Eindeutiger, nicht leerer Schlüssel unter `achievements`             |
| `title`              | ja               | Nicht leerer sichtbarer Name                                         |
| `description`        | ja               | Nicht leere sichtbare Beschreibung                                   |
| `category`           | nein             | Frei wählbare, nicht leere Anzeigekategorie; Standard `Quests`       |
| `rank`               | ja               | `BEGINNER`, `BRONZE`, `SILVER`, `GOLD` oder `DIAMOND`                |
| `sort-order`         | nein             | Ganzzahl für die Reihenfolge innerhalb der Kategorie; Standard `0`   |
| `requirement`        | ja               | Eine Bedingung mit Typ, Ziel und Schwelle                            |
| `requirement.type`   | ja               | Einer der [Bedingungstypen](./requirements.md)                       |
| `requirement.target` | abhängig vom Typ | Ein [zulässiges Target](./targets.md); bei fehlender Angabe gilt `*` |
| `requirement.amount` | ja               | Positive Ganzzahl; bei konkreter Quest- oder Kampagnen-ID genau `1`  |
| `prerequisites`      | nein             | Liste von Achievement-IDs, die bereits freigeschaltet sein müssen    |

Die Darstellung sortiert nach Kategorie, `sort-order`, Rang, Titel und ID.
`category` ist ein frei wählbarer Anzeigetext. Das Target von
`QUEST_CATEGORY_COMPLETED` verwendet dagegen einen festen Quest-Typ.

## Voraussetzungen

Alle Einträge unter `prerequisites` gelten gemeinsam. Die IDs müssen in derselben
Achievement-Datei existieren. Selbstreferenzen und Zyklen sind ungültig:
Ein Achievement darf sich nicht direkt oder über andere Einträge voraussetzen.
Lässt du `prerequisites` weg, gibt es keine Voraussetzungen.

## Änderungen übernehmen

Speichere die `achievements.yml` und starte den Server neu, damit deine Änderungen
übernommen werden. Prüfe danach die Konsole auf Fehlermeldungen.

Enthält die Datei einen Fehler, wird Adventara beim Start deaktiviert. Die Meldung
nennt den betroffenen Eintrag und das Feld, das du korrigieren musst. Zum Beispiel:

```text
achievements.QUEST_HUNTER.requirement.target: unknown quest ID missing_quest
```

Hier verweist `QUEST_HUNTER` auf eine Quest mit der ID `missing_quest`, die nicht
existiert. Trage unter `requirement.target` die ID einer vorhandenen Quest ein.
Wenn alle abgeschlossenen Quests zählen sollen, verwende stattdessen `"*"`.

Achte beim Bearbeiten besonders auf:

- Eindeutige Achievement-IDs und eine gleichmäßige Einrückung mit Leerzeichen.
- Die Schreibweise der [Bedingungstypen](./requirements.md) und
  [Targets](./targets.md).
- Ganze, positive Zahlen für `amount`; bei einer bestimmten Quest oder Kampagne
  muss der Wert `1` sein.
- Vorhandene Achievement-IDs unter `prerequisites`, die sich nicht gegenseitig
  voraussetzen.

Korrigiere die gemeldeten Fehler und starte den Server anschließend erneut.
