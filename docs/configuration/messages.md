# Benachrichtigungen

In `messages.yml` legst du Titel und Sounds für wichtige Zustandsänderungen fest:

```yaml
notifications:
  quest-completed:
    title: "<gold>✓ Quest completed"
    subtitle: "<yellow><quest>"
    sound:
      type: "ENTITY.PLAYER.LEVELUP"
      volume: 0.5
      pitch: 1.0
```

Texte verwenden MiniMessage-Tags wie `<gold>`. Platzhalter wie `<quest>` und
`<campaign>` ersetzt Adventara durch den jeweils sichtbaren Namen.

Ein Sound besteht aus:

- `type`: Paper-Soundschlüssel in der vom Plugin erwarteten Schreibweise
- `volume`: Lautstärke
- `pitch`: Tonhöhe

Wenn eine Benachrichtigung keinen Sound abspielen soll, verwende:

```yaml
sound: null
```

Benenne die vorhandenen Abschnitte `campaign-available`, `campaign-activated`,
`campaign-completed`, `quest-unlocked`, `quest-activate`, `quest-ready` und
`quest-completed` nicht um. Adventara erkennt diese Schlüssel anhand ihres
festgelegten Namens.

## Encounters

Die Abschnitte `encounter-completed` und `encounter-failed` bestimmen Titel,
Untertitel und Sound nach einem erfolgreichen beziehungsweise fehlgeschlagenen
Angriff. Du kannst dieselben Farbeinstellungen wie in den übrigen Meldungen
verwenden. Der optionale Platzhalter `<encounter>` enthält die Encounter-ID,
beispielsweise `oakwood_defense`.

Ein vollständiges Beispiel mit deutschen Abschlussmeldungen findest du unter
[„Einen Hof verteidigen“](../guides/first-encounter.md#die-abschlussmeldungen-auf-deutsch-anzeigen).
