# Belohnungen

Eine Quest benötigt mindestens eine Belohnung. Belohnungen werden vergeben,
sobald der Spieler eine `READY`-Quest abschließt.

```yaml
rewards:
  - name: emerald
    amount: 2
  - name: excalibur
    amount: 1
  - name: MONEY
    amount: 25
```

| Feld     | Bedeutung                                                                          |
|----------|------------------------------------------------------------------------------------|
| `name`   | eingebaute Belohnung oder ID eines Gegenstands aus `rewards.yml`, Groß-/Kleinschreibung egal |
| `amount` | Anzahl, Geldmenge oder Skill-XP – abhängig von der Belohnung; muss größer als null sein |

## Eingebaute Belohnungen

| Kategorie       | Werte                                                                            |
|-----------------|----------------------------------------------------------------------------------|
| Wirtschaft      | `MONEY`                                                                          |
| Skill-Erfahrung | `SKILL_XP_MINING`, `SKILL_XP_WOODCUTTING`, `SKILL_XP_COMBAT`, `SKILL_XP_FARMING` |

Mit einer über Vault angebundenen Economy wird `MONEY` auf das Konto des Spielers
gebucht. Ist keine Economy verfügbar, erhält er stattdessen dieselbe Anzahl
Goldnuggets. Lehnt eine vorhandene Economy die Buchung ab, werden keine Goldnuggets
als Ersatz vergeben. Bei Skill-XP bezeichnet `amount` die Grundmenge an Erfahrung;
der bisherige Skill-Multiplikator wird weiterhin angewendet.

## Gegenstände in `rewards.yml`

Alle Gegenstände, die Quests vergeben, stehen in `plugins/Adventara/rewards.yml`.
Die Datei wird beim ersten Start angelegt und danach nicht mehr überschrieben.
Jeder Eintrag beschreibt einen Gegenstand; wie viele davon vergeben werden, legt
die Quest mit `amount` fest.

```yaml
rewards:
  bread:
    item: minecraft:bread
  excalibur:
    item: minecraft:netherite_sword
    name: "Excalibur"
    enchantments:
      - name: minecraft:sharpness
        level: 5
      - name: minecraft:unbreaking
        level: 5
```

| Feld           | Pflicht | Bedeutung                                                                 |
|----------------|---------|---------------------------------------------------------------------------|
| Schlüssel      | ja      | ID, mit der Quests den Gegenstand nennen; Groß-/Kleinschreibung egal      |
| `item`         | ja      | Vanilla-Gegenstand, z. B. `minecraft:bread` oder kurz `bread`             |
| `name`         | nein    | eigener Anzeigename im Inventar und im Quest-Journal                      |
| `enchantments` | nein    | Liste aus `name` (z. B. `minecraft:sharpness`) und `level` (1–255)        |

Mitgeliefert werden `bread`, `fish`, `steak`, `iron_ingot`, `emerald`, `diamond`
und `excalibur`. Ältere Quest-Dateien mit `BREAD` oder `EXCALIBUR` funktionieren
weiter, weil IDs ohne Rücksicht auf Groß-/Kleinschreibung verglichen werden.

Beim Start prüft das Plugin die Datei und meldet **alle** Fehler mit Pfad, z. B.
`rewards.excalibur.enchantments[2].name: unknown enchantment minecraft:durability`.
Geprüft wird:

- Der Gegenstand und jede Verzauberung existieren auf dem Server.
- Jede Verzauberung passt zum Gegenstand und kommt nur einmal vor.
- IDs sind eindeutig und heißen nicht wie eine eingebaute Belohnung (`money`, `skill_xp_…`).

Stufen über dem Vanilla-Maximum sind erlaubt. Gegenstände werden in volle Stapel
aufgeteilt; ein `amount: 3` bei Schwertern ergibt also drei Schwerter.

Eine Quest, deren Belohnung weder eingebaut noch in `rewards.yml` definiert ist,
besteht die Quest-Validierung nicht. Mit fehlerhafter `rewards.yml` startet das
Plugin nicht.

## Volles Inventar und fehlgeschlagene Vergabe

Die Belohnungen werden in der Reihenfolge deiner YAML-Liste vergeben. Gegenstände,
die nicht mehr ins Inventar passen, werden an der Position des Spielers abgelegt.
Die Anzahl und die Eigenschaften besonderer Gegenstände bleiben dabei erhalten.

Kann eine Belohnung nicht vergeben werden, versucht das Plugin die übrigen
Belohnungen der Liste trotzdem. Die Konsole zeigt, welche Vergabe fehlgeschlagen
ist oder ob Goldnuggets anstelle einer Geldbuchung verwendet wurden. Die Quest
bleibt abgeschlossen. Es gibt keine automatische Wiederholung und keine
Offline-Warteschlange; bereits erhaltene Belohnungen werden nicht erneut vergeben.
