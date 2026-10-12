# Encounters

Ein Bauer bittet um Hilfe, weil sich Goblins vor seinem Hof sammeln. Ein Spieler
sagt zu, die Gegner erscheinen und der Kampf beginnt. Genau solche Begegnungen
kannst du mit Encounters gestalten: kleine, vorbereitete Kämpfe, die Spieler über
ein Gespräch mit einem NPC selbst auslösen.

Du legst fest, wo die Gegner erscheinen, wie viele es sind und ob Verstärkung in
weiteren Wellen kommt. Dafür brauchst du keine Quest. Der NPC kann einfach um Hilfe
bitten und später auf den Ausgang des Kampfes reagieren.

## So erleben Spieler einen Encounter

Der Spieler spricht einen NPC an und liest dessen Bitte. Erst wenn er die passende
Antwort bestätigt, beginnt der Angriff. Das Öffnen des Gesprächs allein löst noch
nichts aus. Auch eine Antwort wie „Vielleicht später“ lässt die Gegner ausbleiben.

Während des Kampfes zeigt ein Balken am oberen Bildschirmrand die aktuelle Welle
und die verbleibenden Gegner an. Sind alle Gegner dieser Welle besiegt, beginnt die
Wartezeit bis zur nächsten Welle. Der Balken zeigt dann einen Countdown. So weiß der
Spieler, ob er noch einen Gegner suchen muss oder sich kurz auf die Verstärkung
vorbereiten kann.

Sind alle Wellen besiegt, erscheint ein Erfolgstitel mit Sound. Bei einem
fehlgeschlagenen Versuch erscheint stattdessen eine Meldung über den Misserfolg,
sofern der Spieler noch auf dem Server ist. Diese Texte kannst du in
[`messages.yml`](../configuration/messages.md) anpassen.

::: info Ein Kampf für einen Spieler
Die Gegner eines Encounters sind nur für den Spieler sichtbar, der ihn gestartet
hat, und wählen ihn als Angriffsziel. Pro Encounter kann gleichzeitig nur ein
Versuch laufen. Möchte währenddessen jemand anderes denselben Encounter starten,
erhält er eine Meldung, dass das Gebiet bereits verteidigt wird.
:::

## Erfolg, Abbruch und ein neuer Versuch

Ein Versuch ist erfolgreich, sobald alle Gegner aller Wellen besiegt sind. Läuft
die festgelegte Zeit ab, stirbt der Spieler oder verlässt er den Server, endet der
begonnene Kampf als fehlgeschlagen. Auch ein unerwartet verschwundener Gegner kann
den Versuch abbrechen, damit der Spieler nicht endlos auf den Abschluss wartet.
Ein Serverneustart beendet einen laufenden Kampf; er wird danach nicht fortgesetzt.

Beim Beenden werden die verbliebenen Encounter-Gegner entfernt und die
Fortschrittsanzeige geschlossen. Sobald das Aufräumen abgeschlossen ist, ist der
Encounter wieder frei. Andere, gewöhnliche Gegner gehören nicht zu diesem Versuch.

Adventara merkt sich das Ergebnis für jeden Spieler. Du kannst den NPC deshalb nach
einem Sieg danken oder nach einem Misserfolg einen neuen Versuch anbieten lassen.
Ein früherer Sieg bleibt gespeichert, auch wenn ein späterer Versuch scheitert.
Das gespeicherte Ergebnis zeigt also nicht an, ob gerade ein Kampf läuft.

Für die Bedingungen deiner Dialoge stehen diese Werte zur Verfügung:

| Status | Wann er zutrifft |
| --- | --- |
| `INCOMPLETE` | Für diesen Spieler ist noch kein Ergebnis gespeichert. |
| `FAILED` | Sein begonnener Versuch ist fehlgeschlagen. |
| `COMPLETED` | Er hat den Encounter mindestens einmal geschafft. |

Eine abgelehnte Hilfeanfrage verändert das Ergebnis nicht. Auch ein Angriff, dessen
erste Welle gar nicht vollständig starten konnte, gilt nicht als gespielter Versuch.

## Einen passenden Ort gestalten

Das Spawngebiet ist ein Kreis um einen festen Punkt in deiner Welt. Es wandert
weder mit dem NPC noch mit dem Spieler mit. Ein Hof, ein Dorfplatz oder eine offene
Lichtung eignet sich gut, weil Spieler dort erkennen können, wo die Gefahr lauert.

Gib dem Ort auch im Dialog einen Namen: „Verteidige den Hof hinter mir“ ist für
Spieler hilfreicher als ein bloßer Hinweis auf einen Angriff. Wege, Schilder oder
eine Karte helfen bei einem weiter entfernten Ziel. Das Annehmen des Encounters
teleportiert den Spieler nicht dorthin.

Der Radius legt fest, wo Gegner erscheinen dürfen. Er ist keine unsichtbare Mauer:
Gegner können sich nach dem Spawnen bewegen. Wähle deshalb einen übersichtlichen
Platz, an dem sich Angreifer nicht hinter vielen Gebäuden verlieren.

## Deinen ersten Encounter erstellen

Für einen vollständigen Ablauf brauchst du eine Encounter-Datei, einen Dialog mit
einer zustimmenden Antwort und einen NPC, der diesen Dialog anbietet.

- Die [Encounter-Datei](./definition.md) erklärt Gebiet, Gegner, Wellen und Zeitlimit.
- Die [Anleitung „Einen Hof verteidigen“](../guides/first-encounter.md) führt dich durch ein vollständiges Beispiel.
- Unter [Dialoge für NPCs](../dialogues/overview.md) findest du weitere Möglichkeiten für Gespräche und Bedingungen.

Ein Encounter vergibt von sich aus keine konfigurierbaren Questbelohnungen. Für den
Anfang kannst du den Erfolg durch ein verändertes Gespräch sichtbar machen. Eine
Questannahme und ein Encounter-Start sind zwei getrennte Aktionen.

## Wellenkämpfe in The Ember Banner

Die Vorlage enthält vier verpflichtende Storykämpfe. Ihre Dialogantworten
verlangen eine aktive Quest; die zugehörigen Killziele zählen nur innerhalb ihres
benannten Gebiets. Nach einem Fehlschlag oder einem Encounter-Sieg mit noch
offenen Questzielen bleibt ein neuer Versuch möglich. Bei abholbereiten oder
abgeschlossenen Quests ist der Start ausgeblendet.

Spawns liegen auf der Oberfläche. Vor allem Verwüster und Magierinnen benötigen
freie Flächen; Spawnkreis und Questgebiet müssen zusammenpassen. Alle Orte,
Wellen und Update-Hinweise stehen in der [Story-Einrichtung](../guide/story-setup.md).
