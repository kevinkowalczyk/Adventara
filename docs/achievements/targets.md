# Zulässige Targets

`requirement.target` muss zum Bedingungstyp passen. Die folgenden Listen sind
vollständig für die aktuell unterstützten Typen. Schreibe Enum-Werte exakt in
Großbuchstaben; IDs müssen exakt ihren Definitionen entsprechen.

## Gesamtziel und konkrete IDs

`target: "*"` misst den Gesamtfortschritt einer Quelle. Die Anführungszeichen sind
notwendig, weil ein unquotiertes Sternchen in YAML einen Alias bezeichnet.
Bei fehlendem `target` gilt ebenfalls `*`.

Das Gesamtziel ist für `QUEST_COMPLETED`, `FIGHTING_QUEST_COMPLETED`,
`WOOD_QUEST_COMPLETED`, `CAMPAIGN_COMPLETED`, `STRUCTURE_DISCOVERED`,
`BLOCK_BROKEN` und `ENTITY_KILLED` erlaubt. Für `SKILL_LEVEL` und
`QUEST_CATEGORY_COMPLETED` musst du ein konkretes Enum-Target angeben.

Bei `QUEST_COMPLETED` darfst du alternativ eine vorhandene Quest-ID angeben,
bei `CAMPAIGN_COMPLETED` eine vorhandene Kampagnen-ID. Dann muss `amount` genau
`1` sein. Diese IDs dürfen ASCII-Buchstaben, Ziffern, Unterstriche, Punkte,
Doppelpunkte und Bindestriche enthalten. Der Validator prüft beim Start, ob die
referenzierte Definition existiert.

`FIGHTING_QUEST_COMPLETED` und `WOOD_QUEST_COMPLETED` akzeptieren ausschließlich
`*`. Für eine bestimmte Quest verwende `QUEST_COMPLETED` mit ihrer ID.

## Quest-Kategorien

Für `QUEST_CATEGORY_COMPLETED`:

- `FARMING`
- `FIGHTING`
- `EXPLORATION`

Diese Werte sind die Kategorien der Quests (`category` oder aus den Zielen abgeleitet). Sie haben keinen
Bezug zur frei wählbaren Achievement-Anzeigekategorie `category`.

## Skills

Für `SKILL_LEVEL`:

- `MINING`
- `WOODCUTTING`
- `COMBAT`
- `FARMING`

## Strukturen

Für `STRUCTURE_DISCOVERED`:

- `VILLAGE`
- `ANCIENT_CITY`
- `*` für beide unterstützten Strukturtypen zusammen

## Blöcke, Pflanzen und Block-Tags

`BLOCK_BROKEN` akzeptiert einen konkreten Blockschlüssel, einen vorhandenen
Block-Tag mit `#`-Präfix oder `*` für alle zulässigen Blockaktionen:

```yaml
requirement:
  type: BLOCK_BROKEN
  target: minecraft:stone
  amount: 100
```

```yaml
requirement:
  type: BLOCK_BROKEN
  target: "#minecraft:logs"
  amount: 100
```

Ein Tag zählt seine Mitglieder, ein konkreter Schlüssel ausschließlich den
angegebenen Block. Das `#` muss in YAML in Anführungszeichen stehen, weil es
sonst einen Kommentar einleitet. Dies unterscheidet die Achievement-Schreibweise
von Questzielen mit einem eigenen `tag`-Feld.

Eine zulässige Blockaktion erhöht den Gesamtzähler nur einmal, auch wenn der
Block mehrere Tags erfüllt. Verschiedene passende Achievements können dadurch
jeweils Fortschritt erhalten. Die bisherigen Reife- und Placement-Regeln gelten
weiterhin. `/adventara admin targets block` zeigt vorhandene Schlüssel und Block-Tags.

`WOOD_QUEST_COMPLETED` zählt abgeschlossene Quests mit einem Ziel
`type: BLOCK_BREAK` und `tag: minecraft:logs`. Ein ausschließlich auf
`minecraft:oak_log` gerichtetes Einzelziel wird dadurch nicht automatisch zu
einer Holzgruppenquest.

## Kreaturen

`ENTITY_KILLED` akzeptiert einen konkreten Schlüssel wie `minecraft:zombie`
oder `minecraft:skeleton`, alternativ `*` für alle zugeordneten Tötungen.
Spieler und nicht lebende Entities sind keine gültigen Kreaturenziele.

```yaml
requirement:
  type: ENTITY_KILLED
  target: minecraft:zombie
  amount: 20
```

Die Namen `GOBLIN`, `ARCHER` und andere frühere Aliase sind keine gültigen
Targets mehr. Du kannst sie weiterhin in sichtbaren Titeln und Beschreibungen
verwenden. `/adventara admin targets entity` zeigt die verfügbaren Gegnerschlüssel.
