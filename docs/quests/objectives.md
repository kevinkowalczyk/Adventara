# Objectives und Ziele

Objectives legen fest, was ein Spieler tun muss. Eine Quest kann mehrere
Objectives enthalten, die jeweils unabhängig gespeichert werden.

```yaml
objectives:
  - key: harvest-wheat
    title: Harvest Wheat
    target: WHEAT
    amount: 16
```

| Feld | Bedeutung |
| --- | --- |
| `key` | stabiler technischer Schlüssel innerhalb der Quest |
| `title` | sichtbare Bezeichnung des Ziels |
| `target` | Ereignis oder Spielinhalt, der Fortschritt auslöst |
| `amount` | benötigte Anzahl; Standardwert im Modell ist `1` |

## Mehrere Objectives

```yaml
objectives:
  - key: harvest-wheat
    title: Harvest Wheat
    target: WHEAT
    amount: 16
  - key: harvest-carrots
    title: Harvest Carrots
    target: CARROT
    amount: 10
```

Die Quest wechselt erst zu `READY`, wenn alle Objectives erfüllt sind.

## Kategorien

- **Gegner und Tiere:** Fortschritt durch passende Entity-Ereignisse
- **Blöcke und Ressourcen:** Fortschritt durch abgebaute natürliche Blöcke
- **Pflanzen:** nur vollständig ausgewachsene Pflanzen zählen
- **Exploration:** Eine konkrete Struktur wird pro Spieler nur einmal entdeckt.

Die vollständige Liste findest du unter
[Quest-Typen und Ziele](../reference/quest-targets.md).

::: tip Technische Keys und sichtbare Titel trennen
Nutze `key` für Stabilität und `title` für lesbare Texte. So kannst du die
Anzeige übersetzen oder umformulieren, ohne gespeicherten Fortschritt zu
verlieren.
:::
