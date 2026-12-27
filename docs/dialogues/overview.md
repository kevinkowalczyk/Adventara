# Dialoge für NPCs

Mit Dialogen kannst du festlegen, was ein NPC sagt und welche Antworten Spieler auswählen können. Du kannst Dialoge auch mit Quests verbinden und Texte oder Antworten abhängig vom Fortschritt anzeigen lassen.

## Dialogdatei anlegen

Lege für jeden Dialog eine YAML-Datei im Ordner `plugins/Adventara/dialogues/` an. Verwende die Dialog-ID auch als Dateinamen. Für `miner_intro` heißt die Datei zum Beispiel `miner_intro.yml`.

Ein Dialog braucht eine eindeutige `id`, einen Startpunkt unter `start` und mindestens einen Gesprächspunkt unter `nodes`:

```yaml
id: baker_greeting
start: greeting

nodes:
  greeting:
    text: "Willkommen in der Bäckerei. Was kann ich für dich tun?"
    choices:
      - text: "Ich möchte meine Quests ansehen."
        action: OPEN_QUESTS
      - text: "Auf Wiedersehen."
        action: CLOSE
```

`text` ist die Nachricht des NPCs. Unter `choices` stehen die auswählbaren Antworten. Eine Antwort führt entweder mit `next` zu einem anderen Gesprächspunkt oder führt eine `action` aus.

## Dialog einem NPC zuordnen

Trage die Dialog-ID in `npcs.yml` beim NPC ein. Die ID muss zur `id` im Dialog passen; die Dateiendung gehört nicht in die Liste.

```yaml
npcs:
  - id: baker
    displayName: "Bäcker"
    world: world
    x: 120.5
    y: 64.0
    z: -340.5
    yaw: 90.0
    dialogues:
      - baker_greeting
```

Ein NPC kann mehrere Dialoge haben. Die Reihenfolge in der Liste bestimmt nicht, welcher Dialog angezeigt wird. Dafür dienen die Bedingungen und die Priorität im jeweiligen Dialog.

## Quest über einen Dialog anbieten

Die Aktion `ACCEPT_QUEST` nimmt eine Quest an und aktiviert sie. Gib dafür die Quest-ID im Feld `quest` an:

```yaml
id: baker_delivery
start: greeting

nodes:
  greeting:
    text: "Kannst du Mehl zur Mühle bringen?"
    choices:
      - text: "Ja, ich übernehme den Auftrag."
        action: ACCEPT_QUEST
        quest: flour_for_the_mill
      - text: "Vielleicht später."
        action: CLOSE
```

Der Wert bei `quest` muss einer vorhandenen Quest-ID entsprechen. Verwende die ID aus der Questdatei, nicht den angezeigten Namen.

Hat die Quest [Voraussetzungen](../quests/requirements.md), erscheint die Antwort erst, wenn der Spieler sie erfüllt. Du musst sie im Dialog nicht wiederholen. Gib dem Gesprächspunkt eine weitere Antwort, etwa mit `CLOSE`, damit auch andere Spieler antworten können.

### Quest über Dialog oder regulär anbieten {#quest-method}

In der Questdatei legst du mit `start` fest, wie Spieler die Quest erhalten:

```yaml
start:
  type: DIALOGUE
```

`DIALOGUE` ist sinnvoll, wenn ein NPC den Auftrag persönlich im Gespräch anbieten soll. Solche Quests erscheinen nicht als offene Aufträge im Quest-Menü und werden nicht automatisch freigeschaltet. Biete sie in einem Dialog mit `ACCEPT_QUEST` an. Nach der Annahme ist die Quest im Quest-Menü sichtbar, damit Spieler ihren Fortschritt ansehen und Ziele wie Gegenstandsabgaben erledigen können.

Ohne `start` bleibt der reguläre Weg über Quest-Menüs und Voraussetzungen aktiv.

Weitere Angaben findest du unter [Wie der Spieler die Quest erhält](../quests/definition.md#wie-der-spieler-die-quest-erhalt).

## Antworten vom Queststatus abhängig machen

Mit `condition` kannst du eine Antwort nur dann anzeigen lassen, wenn bestimmte Voraussetzungen erfüllt sind. Quest-, Skill- und Encounter-Bedingungen innerhalb einer Bedingung müssen alle zutreffen.

```yaml
id: baker_delivery
start: greeting

nodes:
  greeting:
    text: "Wie läuft es mit der Lieferung?"
    choices:
      - text: "Ich nehme den Auftrag an."
        action: ACCEPT_QUEST
        quest: flour_for_the_mill
        condition:
          quests:
            - id: flour_for_the_mill
              status: LOCKED

      - text: "Ich bin noch unterwegs."
        next: progress
        condition:
          quests:
            - id: flour_for_the_mill
              status: ACTIVE

      - text: "Die Lieferung ist abgeschlossen."
        next: completed
        condition:
          quests:
            - id: flour_for_the_mill
              status: COMPLETED

      - text: "Meine Quests ansehen."
        action: OPEN_QUESTS
      - text: "Auf Wiedersehen."
        action: CLOSE

  progress:
    text: "Danke, bring die übrigen Säcke, wenn du sie gefunden hast."
    choices:
      - text: "Ich prüfe meinen Fortschritt."
        action: OPEN_QUESTS
      - text: "Bis später."
        action: CLOSE

  completed:
    text: "Danke für deine Hilfe!"
    choices:
      - text: "Gern geschehen."
        action: CLOSE
```

Unter `quests` kannst du mehrere Questbedingungen auflisten. Ergänze unter `skills` Skillbedingungen mit Skilltyp und Mindestlevel:

```yaml
condition:
  quests:
    - id: flour_for_the_mill
      status: ACTIVE
  skills:
    - type: FARMING
      level: 3
```

Alle aufgeführten Bedingungen gelten gleichzeitig. Unterstützte Queststatus sind `LOCKED`, `UNLOCKED`, `ACTIVE`, `READY` und `COMPLETED`.

Soll eine Questbedingung mehrere Status erlauben, schreibe statt `status` eine Liste `statuses`. Die Bedingung gilt dann, wenn die Quest einen davon hat – typisch für eine Annahme, die vor und nach der Freischaltung möglich ist:

```yaml
condition:
  quests:
    - id: flour_for_the_mill
      statuses: [LOCKED, UNLOCKED]
```

Pro Eintrag ist genau eines der beiden Felder erlaubt. Unterstützte Skills sind `MINING`, `WOODCUTTING`, `COMBAT` und `FARMING`.

## Zwischen mehreren Dialogen wechseln

Eine Bedingung auf oberster Ebene entscheidet, ob ein ganzer Dialog für einen Spieler infrage kommt. So kannst du zum Beispiel nach Abschluss einer Quest einen Folge-Dialog anzeigen lassen. Wenn mehrere passende Dialoge existieren, wird der Dialog mit der höchsten `priority` gewählt. Ohne Angabe gilt die Priorität `0`.

```yaml
id: baker_after_delivery
priority: 10
condition:
  quests:
    - id: flour_for_the_mill
      status: COMPLETED
start: greeting

nodes:
  greeting:
    text: "Die Mühle hat genug Mehl. Danke für deine Hilfe!"
    choices:
      - text: "Gern geschehen."
        action: CLOSE
```

Verknüpfe beide Dialoge beim NPC:

```yaml
dialogues:
  - baker_delivery
  - baker_after_delivery
```

Der Folge-Dialog wird erst ausgewählt, wenn seine Bedingung erfüllt ist. Lass einen Dialog ohne oberste Bedingung als Standardgespräch bestehen, damit der NPC auch davor etwas zu sagen hat. Wenn kein Dialog passt, öffnet sich das normale Quest-Menü des NPCs.

## Dialoge und Antworten vom Encounter-Status abhängig machen

Mit `condition.encounters` kannst du den gespeicherten Encounter-Status eines
Spielers prüfen. Als `id` verwendest du die ID aus einer Encounter-Datei in
`encounters/`.

| Status | Bedeutung |
|--------|-----------|
| `INCOMPLETE` | Für diesen Spieler ist noch kein Ergebnis gespeichert. |
| `FAILED` | Ein fehlgeschlagener Versuch wurde gespeichert. |
| `COMPLETED` | Ein erfolgreicher Abschluss wurde gespeichert. |

Ein höher priorisierter Dialog kann nach einem erfolgreichen Abschluss erscheinen:

```yaml
id: farmer_thanks
priority: 10
start: greeting
condition:
  encounters:
    - id: farmer_rescue
      status: COMPLETED

nodes:
  greeting:
    text: Danke, dass du den Hof verteidigt hast!
    choices:
      - text: Gern geschehen.
        action: CLOSE
```

Verknüpfe ihn zusätzlich zum Standarddialog beim NPC unter `dialogues`. Für eine
Antwort setzt du denselben Block direkt unter deren `condition`:

```yaml
choices:
  - text: Ich versuche es noch einmal.
    action: START_ENCOUNTER
    encounter: farmer_rescue
    condition:
      encounters:
        - id: farmer_rescue
          status: FAILED
  - text: Auf Wiedersehen.
    action: CLOSE
```

Die Bedingungen prüfen den Status des jeweiligen Spielers. Mehrere Encounter-Einträge
und zusätzliche Quest- oder Skillbedingungen müssen alle zutreffen. Der Status sagt
nicht aus, ob gerade ein Angriff läuft. Fehlen geladene Statusdaten, wird die bedingte
Antwort beziehungsweise der bedingte Dialog nicht angezeigt. Ein Standarddialog ohne
Bedingung bleibt deshalb sinnvoll.

Nach dem erfolgreichen Besiegen aller Wellen erhält der Spieler für diesen Encounter
`COMPLETED`. Ein gestarteter Versuch, der abgebrochen wird oder dessen Timeout
abläuft, erhält `FAILED`. Ein späterer Fehlschlag setzt einen bereits gespeicherten
Abschluss nicht zurück. Abgelehnte Anfragen und fehlgeschlagene Starts vor dem
vollständigen Spawnen der ersten Welle verändern den Status nicht.

## Antworten und Aktionen

| YAML-Feld                                    | Wirkung                                                                   |
|----------------------------------------------|---------------------------------------------------------------------------|
| `next: node_id`                              | Zeigt den angegebenen Gesprächspunkt.                                     |
| `action: ACCEPT_QUEST` mit `quest: quest_id` | Nimmt die Quest an und aktiviert sie; sichtbar, sobald ihre Voraussetzungen erfüllt sind. |
| `action: START_ENCOUNTER` mit `encounter: encounter_id` | Fordert nach Zustimmung den Start des Encounters an. |
| `action: OPEN_QUESTS`                        | Öffnet das Quest-Menü des NPCs.                                           |
| `action: CLOSE`                              | Beendet das Gespräch.                                                     |
| `condition`                                  | Zeigt den Dialog oder die Antwort nur an, wenn die Bedingungen zutreffen. |

Eine Antwort benötigt genau ein Ziel: entweder `next` oder `action`.
`ACCEPT_QUEST` benötigt zusätzlich eine Quest-ID im Feld `quest`.
`START_ENCOUNTER` benötigt eine Encounter-ID im Feld `encounter`; eine Quest
ist dafür nicht erforderlich. `quest` und `encounter` sind nur bei ihrer
jeweiligen Aktion erlaubt.

### Hilfe anbieten und einen Encounter referenzieren

Einen vollständigen Ablauf mit Gegnerwellen, NPC und Folgegesprächen findest du in
der [Anleitung „Einen Hof verteidigen“](../guides/first-encounter.md). Die
[Encounter-Datei](../encounters/definition.md) erklärt Spawngebiet und Zeitlimit.

```yaml
id: farmer_help
start: greeting
nodes:
  greeting:
    text: Goblins are coming. Will you help me?
    choices:
      - text: I'll help you.
        action: START_ENCOUNTER
        encounter: farmer_rescue
      - text: Not now.
        action: CLOSE
```

Die ID `farmer_rescue` muss als `id` einer gültigen Definition im Ordner
`encounters/` existieren. Der Dateiname darf von der ID abweichen. Trage
`farmer_help` beim gewünschten NPC unter `dialogues` in `npcs.yml` ein.

Erst die bestätigte Auswahl von „I'll help you.“ fordert den Start an.
Das Öffnen des Gesprächs oder „Not now.“ löst keine Startanforderung aus.
Fehlende, leere oder unbekannte Encounter-IDs werden beim Laden gemeldet.

Nach der Zustimmung startet die Encounter-Laufzeitlogik den Angriff. Ist bereits
eine Session aktiv oder schlägt der Start fehl, erhält der Spieler eine Rückmeldung.

## Dialog testen

1. Lege die Dialogdatei direkt im Ordner `plugins/Adventara/dialogues/` ab.
2. Trage ihre ID unter `dialogues` beim NPC in `npcs.yml` ein.
3. Starte den Server neu.
4. Sprich den NPC im Spiel an und prüfe die Antworten für verschiedene Queststatus.

Bei Fehlern nennt die Serverkonsole den Dialog und das fehlerhafte Feld. Prüfe besonders, dass IDs existieren, Einrückungen aus Leerzeichen bestehen und Status, Skilltypen sowie Aktionen exakt wie oben geschrieben sind.
