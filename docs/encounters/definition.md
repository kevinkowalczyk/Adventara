# Encounter-Datei

Lege deine Encounter-Dateien direkt im Ordner `plugins/Adventara/encounters/` ab.
Jede Datei beschreibt eine Begegnung. Für einen Angriff auf einen Bauernhof kannst
du beispielsweise `oakwood_defense.yml` anlegen.

## Ein Angriff mit zwei Wellen

In diesem Beispiel kommen zuerst sechs Goblins. Sobald sie besiegt sind, hat der
Spieler acht Sekunden zum Durchatmen. Danach erscheinen vier weitere Goblins und
zwei Bogenschützen gemeinsam.

```yaml
id: oakwood_defense

spawn:
  world: world
  center:
    x: 122
    z: -340
  radius: 20

waves:
  - enemies:
      - target: GOBLIN
        amount: 6

  - delay-seconds: 8
    enemies:
      - target: GOBLIN
        amount: 4
      - target: ARCHER
        amount: 2

timeout-seconds: 180
```

Der Angriff besteht damit aus insgesamt zwölf Gegnern. Der Spieler hat drei Minuten
für den gesamten Kampf, einschließlich der Pause zwischen den Wellen. Die Zeit
beginnt, sobald die erste Welle vollständig erschienen ist.

## Die ID verbindet deine Dateien

`id` ist der Name, mit dem ein Dialog diesen Encounter auswählt. Verwende eine
kurze, eindeutige Bezeichnung wie `oakwood_defense`. Der Dateiname darf anders
lauten; mit demselben Namen findest du die zusammengehörigen Dateien aber leichter.

Ändere eine bereits verwendete ID nicht ohne Grund. Für Adventara ist eine neue ID
ein anderer Encounter, dem der bisherige Erfolg eines Spielers nicht zugeordnet ist.

## Das Gebiet auswählen

Unter `world` steht der genaue Name deiner Minecraft-Welt. `center.x` und
`center.z` sind der Mittelpunkt, `radius` ist die Entfernung vom Mittelpunkt bis
zum Rand in Blöcken. Ein Radius von `20` ergibt ein Gebiet mit einem Durchmesser
von ungefähr 40 Blöcken.

Im Beispiel liegt der Mittelpunkt bei X = 122 und Z = −340. Ein Punkt 15 Blöcke
östlich davon liegt noch im Gebiet, ein Punkt 25 Blöcke östlich liegt außerhalb.
Da das Gebiet rund ist, liegen nicht automatisch alle Ecken eines 40 × 40 großen
Quadrats darin.

Du gibst keine Y-Koordinate an. Adventara sucht im Gebiet geeignete Stellen an der
Oberfläche und berücksichtigt dort die Höhe des Geländes. Das ist praktisch bei
Hügeln und unebenen Wiesen. Eine überdachte oder mehrstöckige Arena lässt sich damit
jedoch nicht gezielt auf ein bestimmtes Stockwerk festlegen. Teste den Platz daher
im Spiel, besonders bei Dächern, Bäumen, Wasser und engen Höfen.

Die Welt muss auf dem Server vorhanden und geladen sein. Die Position des NPCs
ändert das Spawngebiet nicht. Stelle ihn für dein erstes Beispiel am besten direkt
neben die Fläche, die verteidigt werden soll.

## Gegner und Anzahl

Jeder Eintrag unter `enemies` beschreibt eine Gegnerart und ihre Anzahl. Die Namen
werden genau so in Großbuchstaben geschrieben:

| `target` | Gegner im Spiel |
| --- | --- |
| `GOBLIN` | Zombie |
| `DESERT_GOBLIN` | Wüstenzombie |
| `ARCHER` | Skelett |
| `FROST_ARCHER` | Eiswanderer |
| `SPIDER` | Spinne |
| `BANDIT` | Plünderer |

`GOBLIN` ist Adventaras Bezeichnung für einen Zombie. Der Name erzeugt nicht
zusätzlich ein eigenes Goblin-Modell oder eine besondere Ausrüstung. Weitere
Kreaturen findest du in der [Liste der Ziele](../reference/quest-targets.md#gegner).
Verwende für Encounters Kreaturen, keine Block-, Pflanzen- oder Erkundungsziele.
Für einen übersichtlichen ersten Kampf reichen Goblins und Bogenschützen.

`amount` muss eine positive ganze Zahl sein. Für eine Welle aus drei Goblins genügt:

```yaml
waves:
  - enemies:
      - target: GOBLIN
        amount: 3
```

Du kannst mehrere Gegnerarten in derselben Welle kombinieren, wie im vollständigen
Beispiel oben. Diese gehören dann gemeinsam zur Welle. Erst wenn alle besiegt sind,
geht es weiter.

## Wellen und Pausen

Die Reihenfolge der Einträge unter `waves` ist die Reihenfolge des Angriffs.
`delay-seconds` legt die Wartezeit **vor dieser Welle** fest. Ohne Angabe erscheint
die Welle ohne zusätzliche Pause.

Eine Pause von acht Sekunden bei der zweiten Welle beginnt also erst, nachdem die
erste vollständig besiegt wurde. Die zweite Welle erscheint nicht automatisch acht
Sekunden nach dem Start des gesamten Encounters.

Du kannst auch die erste Welle verzögern, damit der Spieler nach dem Gespräch seine
Waffe ziehen oder ein paar Schritte gehen kann:

```yaml
waves:
  - delay-seconds: 5
    enemies:
      - target: GOBLIN
        amount: 3
```

Diese anfänglichen fünf Sekunden liegen vor dem Beginn des Kampfzeitlimits.
Verzögerungen dürfen `0` sein, aber keine negativen Werte haben.

## Das Zeitlimit festlegen

`timeout-seconds` ist die Zeit in Sekunden für den gesamten begonnenen Angriff.
Der Wert ist erforderlich und muss eine positive ganze Zahl sein. `180` bedeutet
drei Minuten; `300` bedeutet fünf Minuten.

Wähle für deinen ersten Test lieber etwas mehr Zeit. Prüfe anschließend, wie lange
Spieler tatsächlich brauchen, um Gegner zu finden, zu besiegen und sich auf weitere
Wellen vorzubereiten. Läuft die Zeit ab, endet der Versuch als fehlgeschlagen und
die übrigen Angreifer werden entfernt.

## Änderungen übernehmen

Speichere die Datei und starte den Server neu, damit Adventara deine Änderungen
übernimmt. Lege die Datei direkt unter `encounters/` ab, nicht in einem Unterordner.
Achte bei YAML auf die Einrückung mit Leerzeichen und behalte die Feldnamen bei.

Wenn kein Gegner erscheint, kontrolliere zuerst Welt und Mittelpunkt: Ein gültiger
Encounter kann auch weit entfernt vom NPC starten, wenn dort seine Koordinaten
liegen. Prüfe außerdem, ob am gewählten Ort ausreichend freie Bodenflächen
vorhanden sind und die Welt das Spawnen der gewünschten Gegner erlaubt.
