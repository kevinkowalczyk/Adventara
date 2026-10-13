# Skills und Fähigkeiten

Adventara unterstützt die Skills `MINING`, `WOODCUTTING`, `COMBAT` und
`FARMING`. Die benötigte Erfahrung legst du in `xpcurve.yml` fest, die Wirkung
der Fähigkeiten in `abilities.yml`.

## Skills-Menü im Spiel

`/skills` oder die Skills-Kachel im Hub öffnet Combat, Mining, Woodcutting und
Farming in dieser Reihenfolge. Jede Karte zeigt Level, XP-Balken, nächste
Fähigkeitsänderung und die drei besten Vanilla-XP-Quellen. Angezeigte XP sind
unskalierte Basiswerte; **Any log** und **Any wool** bezeichnen die vorhandenen
Tag-Fallbacks. Die Übersicht ändert keine XP-Vergabe.

Ein Linksklick öffnet aktuelle Fähigkeitswerte und eine gemeinsame Level-Straße
des Skills. Die Straße startet auf der Seite deines aktuellen Levels und hat
15 Knoten pro Seite: gewöhnliche vergangene Level sind lime-grün, künftige grau
(beide ohne Tooltip). Dein Level ist ein glänzender Nether-Stern mit XP-Balken;
Meilensteine sind Erfahrungsfläschchen mit allen Änderungen dieses Levels.
Die angezeigten Seiten begrenzen den Skill-Level nicht. Farming hat in der
Standarddatei keine Fähigkeiten und zeigt trotzdem seine Straße.

Bei Tree Feller und Super Breaker zeigt der Tooltip den Cooldown. Sobald die
Fähigkeit freigeschaltet ist, aktiviert **Shift + Linksklick** sie über dieselben
Regeln wie `/ability activate tree_feller` bzw. `super_breaker`. Ergebnis und
Fehler erscheinen über der Hotbar mit Sound. Die offene Detailansicht aktualisiert
XP und Cooldowns jede Sekunde; aktive Effekte und Cooldowns werden dabei getrennt
angezeigt. Nach der letzten konfigurierten Schwelle bedeutet **Max level reached**,
dass diese Fähigkeit kein weiteres Upgrade hat, nicht dass der Skill gedeckelt ist.

Die Skill-Reiter wechseln direkt zwischen Details. **All skills** unten links
führt zur Übersicht; Zurück (Slot 45) öffnet den Hub. Sind mehr als sieben
Fähigkeiten konfiguriert, erreicht der zusätzliche Pfeil unten rechts die übrigen
Karten unabhängig von den Seiten der Level-Straße.

## Erfahrungskurve

Linear:

```yaml
experienceCurve:
  type: LINEAR
  base: 100
  increment: 50
```

Benötigte XP pro Level: `base + increment × (Level - 1)`.

Exponentiell:

```yaml
experienceCurve:
  type: EXPONENTIAL
  base: 100
  increment: 1.05
```

Benötigte XP pro Level: `base × increment^(Level - 1)`.

## Fähigkeitswerte

```yaml
skills:
  MINING:
    DOUBLE_DROP_CHANCE:
      1: 0.0
      5: 0.05
      10: 0.15
```

Die Zahl links bezeichnet das Level, ab dem der Wert rechts gilt. Jede
konfigurierte Ability benötigt einen Ausgangswert für Level 1.

Unterstützte Ability-Typen sind `DOUBLE_DROP_CHANCE`, `XP_MULTIPLIER`,
`MAX_HEALTH`, `ATTACK_DAMAGE`, `TREE_FELLER`, `AUTO_PLANT_SAPLING`,
`SUPER_BREAKER`, `CRITICAL_DAMAGE`, `LIFE_STEAL` und `CRITICAL_CHANCE`.

Bei Wahrscheinlichkeiten werden Werte zwischen `0.0` und `1.0` als Anteil
interpretiert: `0.05` entspricht fünf Prozent. Ein Multiplikator wie `1.2`
entspricht 120 % des Basiswerts.

## Dauerhafte Effekte für Gesundheit und Angriff

Für `MAX_HEALTH` und `ATTACK_DAMAGE` kannst du mehrere Levelschwellen hinterlegen:

```yaml
skills:
  COMBAT:
    MAX_HEALTH:
      1: 1.0
      5: 1.2
      10: 1.5
    ATTACK_DAMAGE:
      1: 1.0
      8: 1.25
```

Bei einem Levelaufstieg gilt für jede Fähigkeit der Wert der höchsten erreichten
Schwelle. Auf Level 7 ist der Gesundheitsfaktor in diesem Beispiel also weiterhin
`1.2`; erst auf Level 10 wird daraus `1.5`. Entscheidend ist die Levelschwelle,
nicht der größte Zahlenwert in der Datei.

Der Gesundheitsfaktor bezieht sich auf den bisherigen Grundwert von 20
Gesundheitspunkten: `1.2` ergibt 24 Punkte, also zwölf Herzen. Der Angriffsfaktor
verändert den bisherigen grundlegenden Angriffswert. Andere Fähigkeitsarten,
beispielsweise kritische Treffer oder zusätzliche Drops, behalten ihre jeweiligen
Spielregeln.

Die Werte werden ersetzt, nicht bei jeder Verarbeitung hinzuaddiert. Wird derselbe
Stand erneut angewendet, entstehen dadurch keine zusätzlichen Gesundheits- oder
Schadensboni. Ein Spieler, der zwischenzeitlich offline geht, erhält keine
nachträglich vorgemerkte Effektanwendung. Fehler bei der Anwendung werden in der
Konsole gemeldet.

Der vorhandene Auslöser ist ein Levelaufstieg. Eine gezielte erneute Anwendung
nach dem Laden von Spielerdaten, Wiederbeitritt oder Respawn ist bisher nicht
vorhanden und wird als separates Folgefeature behandelt. Dieser Umbau ergänzt
weder neue Fähigkeiten noch eine neue Balance.
