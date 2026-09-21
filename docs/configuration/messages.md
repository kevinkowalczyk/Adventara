# Benachrichtigungen

`messages.yml` konfiguriert Titel und Sounds für wichtige Zustandsänderungen:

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

Texte verwenden MiniMessage-Tags wie `<gold>`. Platzhalter wie `<quest>` oder
`<campaign>` werden von Adventara durch den sichtbaren Namen ersetzt.

Ein Sound besteht aus:

- `type`: Paper-Soundschlüssel in der vom Plugin erwarteten Schreibweise
- `volume`: Lautstärke
- `pitch`: Tonhöhe

Wenn eine Benachrichtigung keinen Sound abspielen soll, verwende:

```yaml
sound: null
```

Die vorhandenen Abschnitte `campaign-available`, `campaign-activated`,
`campaign-completed`, `quest-unlocked`, `quest-activate`, `quest-ready` und
`quest-completed` sollten nicht umbenannt werden.
