# The Ember Banner spielen und testen

Die Standardinhalte erzählen **The Ember Banner**: Du kommst als Fremder nach
Ashwood, hilfst im Dorf und stellst dich schließlich Morwen. Fünf Kampagnen
verbinden 18 Hauptquests; vier Nebenquests bleiben unabhängig davon. Elin,
Bram, Rowan, Mira und Odo begleiten dich mit wechselnden Gesprächen.

Die Richtwerte ergeben 127 Minuten Hauptstory und 25 Minuten Nebenquests.
Das ist eine Schätzung für eine vorbereitete Welt. Reale Reisezeiten, Ausrüstung
und die Lage der Dörfer und Ancient City müssen im Spiel geprüft werden.

## Vor dem ersten Durchlauf

Die YAML-Dateien bauen keine Welt. Der Betreiber muss Dorf, Felder, Bäume,
Erzvorkommen, Kampfgebiete und echte Erkundungsstrukturen vorbereiten und die
Platzhalterkoordinaten anpassen. Die vollständige Ortsliste und Hinweise für
bestehende Server stehen unter [Story einrichten](../guide/story-setup.md).

**Ein neues JAR ersetzt vorhandene Inhaltsdateien nicht.** Aktualisiere NPCs,
Quests, Kampagnen, Dialoge, Encounter und Achievements gemeinsam. Teste den
vollständigen Ablauf mit einem frischen Spieler; gespeicherte Abschlüsse bleiben
nach einem Update erhalten.

## Einstieg und Bedienung

Öffne `/adventara` für den Hub und `/campaigns` für die Geschichte. Vor dem Start
findest du **Arrival in Ashwood** unter **Available**, nicht unter **In progress**.
Rechtsklick auf die Karte startet die Kampagne und verfolgt sie. Linksklick öffnet
den Pfad und die nächsten Schritte.

Im Journal (`/quests`) nimmt ein **Shift-Linksklick** verfügbare Journalquests an
und holt bei abholbereiten Quests die Belohnung ab. Bei einem NPC schaltet derselbe
Klick eine angebotene Quest mit `start.type: NPC` frei und nimmt sie sofort an. Hat der
NPC einen Dialog, führt **Show me what needs doing.** in sein Questmenü.
Dialogquests nimmst du mit der ausdrücklich angebotenen Antwort an.

Nimm jede Quest vor ihrem Sammeln, Kämpfen oder Erkunden an. Bereits entdeckte
Strukturen zählen beim Wiederbesuch nicht erneut; suche die beiden Nachbardörfer
und die Ancient City deshalb erst mit ihrer aktiven Quest auf. `READY` heißt, dass
noch die Belohnungsabholung fehlt; erst `COMPLETED` öffnet die Folgeaufgabe.
Nach dem Laden meldet Adventara abholbereite Quests mit einem Journal-Link im Chat.

## Vom Prolog bis zum Finale

| Kampagne | Ablauf |
| --- | --- |
| Arrival in Ashwood | Elins Erntehilfe im Dialog annehmen → 10 Weizen und 6 Kartoffeln ernten → 12 Eichenstämme an Elin liefern → 6 Zombies im Southfield besiegen |
| The Ashwood Alarm | Holzauftrag bei Elin annehmen, 20 Stämme schlagen → 32 Bruchstein an Rowan liefern → Verteidigungsquest annehmen und Elins Wellenkampf starten: 8 Zombies, 4 Skelette |
| The Broken Banner | Brams Arsenalauftrag: 12 Kohle- und 8 Eisenerz → 16 Kohle an Bram liefern → Rowans Banner Scouts im Dialog annehmen und ihren Kampf starten: 4 Plünderer auf der North Road → Last Stand at Dawn annehmen und Rowans Encounter mit 10 Plünderern, 3 Dienern und einem Verwüster starten |
| Roads Beyond Ashwood | Rowans Straßenpatrouille: 6 Zombies und 4 Skelette → 2 verschiedene Dörfer entdecken → 6 Zombies und 4 Spinnen im North Treeline → Storm the Raider Camp im Dialog annehmen und 8 Plünderer sowie 3 Diener im Old Quarry Camp besiegen |
| The Hollow Below | Odos Archivauftrag im Dialog annehmen und 3 Bücher liefern → bei Mining 3 Brams Deep Ore annehmen: 24 Tiefenschiefer und 6 Tiefenschiefer-Eisenerz → eine Ancient City entdecken → Morwen's End bei Rowan annehmen und den Ruined Courtyard gegen 8 Zombies, 6 Skelette, 2 Diener und Morwen als Magierin verteidigen |

Nach dem Abschluss einer Kampagne wird die nächste verfügbar. Starte sie, damit
Guidance und Sidebar ihrem Pfad folgen. Brams Pflichtbelohnungen und der nötige
Erzabbau reichen mit der Standard-XP-Kurve für Mining 3; Nebenquests sind dafür
nicht erforderlich.

## Abgaben und Nebenquests

Aktive Lieferquests zeigen im passenden NPC-Menü, wie viele Gegenstände du
trägst. **Shift-Linksklick** liefert verfügbare Mengen ab; Teilabgaben zählen.
Bei Elin, Bram, Rowan und Odo bleibt das Menü auch über ihre wechselnden Gespräche
erreichbar. Eine fertige Abgabe ersetzt die Belohnungsabholung nicht.

- Mira: **A Lumberjack's Day**, 16 Stämme und 10 Laubblöcke. Danach **Supplies for the Watch**, 8 Eichenstämme an Rowan.
- Bram: **Materials for the Old Mine**, 12 Eichenstämme und 16 Stein. Danach **The Miner's Spare Tools**, 10 Kohle- und 6 Eisenerz.

Diese vier Aufgaben gehören keiner Kampagne an. Du kannst sie unabhängig vom
Hauptpfad verfolgen; sie sind für dessen Abschluss nicht nötig.

## Kämpfe und Gebiete

Die fünf Wellenkämpfe heißen `farmer_rescue`, `banner_scouts`, `last_stand`, `raider_camp` und
`morwens_end`. Eine bestätigte Dialogantwort startet den Kampf erst bei aktiver
zugehöriger Quest. Das Gespräch allein oder eine Ablehnung spawnt keine Gegner.

Fehlschläge lassen sich wiederholen. Ein gespeicherter Encounter-Sieg erlaubt
ebenfalls einen neuen Versuch, solange der Quest noch Kills fehlen. Bei `READY`
oder `COMPLETED` gibt es keinen Startknopf. Ein zweiter gleichzeitiger Versuch
desselben Encounters wird abgewiesen. Logout, Tod oder Timeout beenden den Versuch;
ein erfolgreicher Encounter schließt die Quest nicht automatisch ab.

Alle Story-Killziele haben benannte Gebiete. Passende Gegner zählen nur, wenn
sie beim Tod in der richtigen Welt und im horizontalen Kreis liegen; die Höhe
ist unerheblich. Auch gewöhnliche passende Gegner im Gebiet können zählen.
Spawngebiet und Zählgebiet sind eigene Definitionen. Kämpfe in der Arena,
statt die Gegner zum NPC zurückzuführen.

## Orientierung und Erfolge

Der verfolgte Pfad zeigt erledigte Knoten und den nächsten Schritt. Im Hub führt
das Story-Banner dorthin, im Journal **Next steps**. Ansprechpartner starten einen
Wegweiser; bei aktiven Gebietszielen geht das mit Shift-Linksklick auf die Zielkarte.
Schließe das Menü, um Zielname, relative Richtung und Entfernung über der Hotbar
zu sehen. Sammel- und Erkundungsziele besitzen keinen festen Wegweiserpunkt.

Die Sidebar zeigt aktive Storyquests automatisch. `/adventara sidebar on|off|toggle`
ändert diesen Block; manuelle Pins bleiben erhalten. Fehlt ein nächster Schritt,
prüfe die verfolgte Kampagne, die Abholung der vorherigen Quest und den gemeinsam
aktualisierten Katalog im Plugin-Datenordner.

Die Kapitel zeichnen **Ashwood Defender**, **Banner Breaker**, **Pathfinder** und
**Light in the Hollow** aus. Der Prolog vergibt **A Place at the Table**.
**Saga of Ashwood** verlangt alle fünf Storykampagnen, **Helping Hands** alle vier
Nebenquests. Die bestehenden Achievements bleiben zusätzlich verfügbar.
