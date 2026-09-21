# Skills und Fähigkeiten

Adventara unterstützt die Skills `MINING`, `WOODCUTTING`, `COMBAT` und
`FARMING`. Die benötigte Erfahrung wird in `xpcurve.yml` definiert, die Wirkung
von Fähigkeiten in `abilities.yml`.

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

Die Zahl links ist das Level, ab dem der Wert rechts gilt. Jede konfigurierte
Ability benötigt einen Ausgangswert für Level 1.

Unterstützte Ability-Typen sind `DOUBLE_DROP_CHANCE`, `XP_MULTIPLIER`,
`MAX_HEALTH`, `ATTACK_DAMAGE`, `TREE_FELLER`, `AUTO_PLANT_SAPLING`,
`SUPER_BREAKER`, `CRITICAL_DAMAGE`, `LIFE_STEAL` und `CRITICAL_CHANCE`.

Werte zwischen `0.0` und `1.0` werden bei Chancen als Anteil interpretiert:
`0.05` entspricht fünf Prozent. Multiplikatoren wie `1.2` entsprechen 120 %
des Basiswerts.
