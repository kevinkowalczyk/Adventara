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

`MONEY` benötigt eine über Vault angebundene Economy. Bei Skill-XP bezeichnet
`amount` die Erfahrung, die dem jeweiligen Skill gutgeschrieben wird.

Mehrere Belohnungen können kombiniert werden. Verwende ausschließlich Werte aus
dieser Liste; Minecraft-Materialnamen sind nicht automatisch gültige Reward-Typen.
