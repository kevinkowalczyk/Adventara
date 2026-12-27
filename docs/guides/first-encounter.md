# Einen Hof verteidigen

Bauer Oskar hat Goblins nahe seinem Hof gesehen. Er bittet vorbeikommende Spieler,
ihm zu helfen. Wer zustimmt, kämpft gegen zwei Wellen; wer später wiederkommt,
kann je nach Ausgang einen anderen Dialog lesen.

Diese Anleitung verbindet einen Encounter mit einem NPC. Alle Koordinaten sind
Beispiele. Wähle in deiner Welt einen offenen Platz und passe sie vor dem ersten
Test an.

## 1. Den Angriff vorbereiten

Trage zuerst den Ort in `plugins/Adventara/areas.yml` ein. Stehen dort schon Gebiete,
füge ihn unter `areas` hinzu:

```yaml
areas:
  oakwood_farm:
    name: Oakwood Farm
    world: world
    center:
      x: 122
      z: -340
    radius: 20
```

Lege dann `plugins/Adventara/encounters/oakwood_defense.yml` an:

```yaml
id: oakwood_defense
spawn:
  area: oakwood_farm
waves:
- enemies:
  - target: minecraft:zombie
    amount: 6
- delay-seconds: 8
  enemies:
  - target: minecraft:zombie
    amount: 4
  - target: minecraft:skeleton
    amount: 2
timeout-seconds: 180
```

Die erste Welle besteht aus sechs Zombies. Nach deren Niederlage folgen acht
Sekunden Pause und dann vier Zombies sowie zwei Skelette. Der Mittelpunkt des Gebiets
liegt auf dem Hof, der Radius umfasst seine Umgebung. Wie du die Werte anpassen kannst,
beschreibt die [Encounter-Datei](../encounters/definition.md).

## 2. Oskars Bitte schreiben

Lege `plugins/Adventara/dialogues/oskar_help.yml` an:

```yaml
id: oskar_help
start: greeting

nodes:
  greeting:
    text: "Goblins sammeln sich hinter meinem Hof. Hilfst du mir, sie zu vertreiben?"
    choices:
      - text: "Wie viele sind es?"
        next: danger
      - text: "Ich helfe dir."
        action: START_ENCOUNTER
        encounter: oakwood_defense
      - text: "Vielleicht später."
        action: CLOSE

  danger:
    text: "Zuerst kommen die Goblins, danach ihre Bogenschützen. Bleib auf der Wiese hinter mir!"
    choices:
      - text: "Gut, ich bin bereit."
        action: START_ENCOUNTER
        encounter: oakwood_defense
      - text: "Ich muss mich erst vorbereiten."
        action: CLOSE
```

`START_ENCOUNTER` beginnt den Angriff. Der Wert bei `encounter` ist die `id` aus
der Encounter-Datei. Eine Quest wird dabei nicht angenommen und ist auch nicht
nötig. Die Nachfragen und ablehnenden Antworten starten keine Gegner.

## 3. Den Bauern aufstellen

Ergänze in `plugins/Adventara/npcs.yml` einen Eintrag für Oskar. Falls dort bereits
NPCs stehen, füge ihn zur vorhandenen Liste unter `npcs` hinzu:

```yaml
npcs:
  - id: farmer_oskar
    displayName: "Bauer Oskar"
    world: world
    x: 122.5
    y: 64.0
    z: -350.5
    yaw: 180.0
    dialogues:
      - oskar_help
```

Anders als beim Spawngebiet braucht der NPC eine genaue Höhe unter `y`. Stelle
Oskar auf festen Boden und passe seine Blickrichtung mit `yaw` an. Er bleibt an
diesem Ort; das Beispiel lässt ihn nicht vor den Angreifern fliehen.

## 4. Den Kampf ausprobieren

Starte den Server neu und sprich Oskar per Rechtsklick an. Die Antworten stehen im
Chat. Mit W und S wechselst du die Auswahl, mit der Sprungtaste bestätigst du sie.
Die Schleichtaste beendet das Gespräch.

Wähle beim ersten Gespräch „Vielleicht später“. Es sollte kein Angriff beginnen.
Sprich Oskar erneut an und sage diesmal zu. Jetzt erscheinen die sechs Goblins im
konfigurierten Gebiet. Beobachte den Balken: Nach dem letzten Gegner der ersten
Welle sollte er die Pause anzeigen und anschließend auf die zweite Welle wechseln.

Teste danach die vollständige Verteidigung und einen abgebrochenen Versuch. Nimm
bei einem Test mit einem zweiten Spieler auch die gleiche Hilfeanfrage an, während
der erste Kampf läuft. Der zweite Spieler bekommt eine Rückmeldung, dass dieser
Encounter bereits läuft; es entsteht kein zweiter Angriff.

## 5. Oskar nach einem Sieg danken lassen

Lege zusätzlich `plugins/Adventara/dialogues/oskar_thanks.yml` an:

```yaml
id: oskar_thanks
priority: 10
start: greeting
condition:
  encounters:
    - id: oakwood_defense
      status: COMPLETED

nodes:
  greeting:
    text: "Du hast meinen Hof gerettet. Heute können wir endlich wieder ruhig schlafen. Danke!"
    choices:
      - text: "Pass gut auf dich auf, Oskar."
        action: CLOSE
```

Dieser Dialog ist nur für Spieler verfügbar, die den Encounter bereits geschafft
haben. Seine höhere `priority` sorgt dafür, dass Oskar ihn anstelle der gewöhnlichen
Bitte auswählt. Es geht um den Erfolg des jeweiligen Spielers: Ein anderer Spieler
kann weiterhin Oskars ursprünglichen Hilferuf sehen.

## 6. Nach einem Misserfolg einen neuen Versuch anbieten

Lege `plugins/Adventara/dialogues/oskar_retry.yml` an:

```yaml
id: oskar_retry
priority: 5
start: greeting
condition:
  encounters:
    - id: oakwood_defense
      status: FAILED

nodes:
  greeting:
    text: "Die Goblins sind noch da. Ruh dich aus. Wenn du bereit bist, versuchen wir es noch einmal."
    choices:
      - text: "Diesmal schaffen wir es."
        action: START_ENCOUNTER
        encounter: oakwood_defense
      - text: "Ich komme später zurück."
        action: CLOSE
```

Ersetze anschließend Oskars Liste `dialogues` in `npcs.yml` durch diese drei
Einträge. Alle übrigen Angaben des NPCs bleiben wie oben:

```yaml
dialogues:
  - oskar_help
  - oskar_retry
  - oskar_thanks
```

Nach einem weiteren Neustart hat Oskar nun für jede Situation ein Gespräch: Er
bittet neue Spieler um Hilfe, ermutigt sie nach einem Fehlschlag und bedankt sich
nach einem Sieg. Die Bedingungen prüfen das gespeicherte Ergebnis. Sie zeigen nicht
an, ob der Encounter gerade belegt ist; bei einer erneuten Zustimmung während eines
laufenden Angriffs erscheint die entsprechende Rückmeldung.

Ein Spieler mit gespeichertem Erfolg sieht in diesem Beispiel keine erneute
Hilfeanfrage. Das entsteht durch den Dankesdialog, nicht durch ein allgemeines
Wiederholungsverbot. Falls du Wiederholungen möchtest, kannst du auch dort eine
Antwort mit `START_ENCOUNTER` anbieten.

## Die Abschlussmeldungen auf Deutsch anzeigen

Ergänze diese beiden Abschnitte unter dem bereits vorhandenen `notifications` in
`plugins/Adventara/messages.yml`. Lege keinen zweiten `notifications`-Block an:

```yaml
notifications:
  encounter-completed:
    title: "<green>✓ Hof verteidigt"
    subtitle: "<white>Alle Angreifer sind besiegt. Oskar ist erleichtert!"
    sound:
      type: "ui.toast.challenge_complete"
      volume: 0.5
      pitch: 1.1

  encounter-failed:
    title: "<red>✕ Verteidigung gescheitert"
    subtitle: "<gray>Bereite dich vor und versuche es erneut."
    sound:
      type: "block.note_block.bass"
      volume: 0.4
      pitch: 0.8
```

Diese Meldungen gelten für alle Encounters, nicht nur für Oskars Hof. Auf einem
Server mit mehreren Begegnungen passt deshalb ein allgemeiner Titel wie
„Angriff abgewehrt“ besser. Mit `<encounter>` kannst du die Encounter-ID in den Text
einfügen. Sie ist jedoch ein Dateiverweis wie `oakwood_defense` und kein eigener
Anzeigename. Für weitere Text- und Soundeinstellungen siehe
[Benachrichtigungen](../configuration/messages.md).

## Wellenkämpfe in The Ember Banner

Die Vorlage enthält vier verpflichtende Storykämpfe. Ihre Dialogantworten
verlangen eine aktive Quest; die zugehörigen Killziele zählen nur innerhalb ihres
benannten Gebiets. Nach einem Fehlschlag oder einem Encounter-Sieg mit noch
offenen Questzielen bleibt ein neuer Versuch möglich. Bei abholbereiten oder
abgeschlossenen Quests ist der Start ausgeblendet.

Spawns liegen auf der Oberfläche. Vor allem Verwüster und Magierinnen benötigen
freie Flächen; Spawnkreis und Questgebiet müssen zusammenpassen. Alle Orte,
Wellen und Update-Hinweise stehen in der [Story-Einrichtung](../guide/story-setup.md).
