# Belohnungen

Eine Quest benötigt mindestens eine Belohnung. Belohnungen werden vergeben,
sobald der Spieler eine `READY`-Quest abschließt.

```yaml
rewards:
  - name: EMERALD
    amount: 2
  - name: MONEY
    amount: 25
```

| Feld     | Bedeutung                                                                     |
|----------|-------------------------------------------------------------------------------|
| `name`   | unterstützter Reward-Typ                                                      |
| `amount` | Anzahl, Geldmenge oder Skill-XP – abhängig vom Typ; muss größer als null sein |

## Unterstützte Rewards

| Kategorie       | Werte                                                                            |
|-----------------|----------------------------------------------------------------------------------|
| Gegenstände     | `BREAD`, `FISH`, `STEAK`, `IRON_INGOT`, `EMERALD`, `DIAMOND`, `EXCALIBUR`        |
| Wirtschaft      | `MONEY`                                                                          |
| Skill-Erfahrung | `SKILL_XP_MINING`, `SKILL_XP_WOODCUTTING`, `SKILL_XP_COMBAT`, `SKILL_XP_FARMING` |

Mit einer über Vault angebundenen Economy wird `MONEY` auf das Konto des Spielers
gebucht. Ist keine Economy verfügbar, erhält er stattdessen dieselbe Anzahl
Goldnuggets. Lehnt eine vorhandene Economy die Buchung ab, werden keine Goldnuggets
als Ersatz vergeben. Bei Skill-XP bezeichnet `amount` die Grundmenge an Erfahrung;
der bisherige Skill-Multiplikator wird weiterhin angewendet.

Mehrere Belohnungen können kombiniert werden. Verwende ausschließlich Werte aus
dieser Liste; Minecraft-Materialnamen sind nicht automatisch gültige Reward-Typen.

## Volles Inventar und fehlgeschlagene Vergabe

Die Belohnungen werden in der Reihenfolge deiner YAML-Liste vergeben. Gegenstände,
die nicht mehr ins Inventar passen, werden an der Position des Spielers abgelegt.
Die Anzahl und die Eigenschaften besonderer Gegenstände bleiben dabei erhalten.

Kann eine Belohnung nicht vergeben werden, versucht das Plugin die übrigen
Belohnungen der Liste trotzdem. Die Konsole zeigt, welche Vergabe fehlgeschlagen
ist oder ob Goldnuggets anstelle einer Geldbuchung verwendet wurden. Die Quest
bleibt abgeschlossen. Es gibt keine automatische Wiederholung und keine
Offline-Warteschlange; bereits erhaltene Belohnungen werden nicht erneut vergeben.
