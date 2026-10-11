# Mitgelieferte Quests testen

Die Beispiele enthalten neun Standalone-Quests, zwei aufeinander aufbauende
Kampagnen und die beiden NPCs **Farmer Elin** und **Miner Bram**. Drei Aufgaben
werden erst bei einem NPC freigeschaltet. Damit kannst du die Hinweise der
Kampagnenführung, die Questannahme beim NPC und Gebietsziele ausprobieren.

Öffne `/adventara` für das Hauptmenü, `/campaigns` für Kampagnen und `/quests`
für das Quest-Journal. Nimm eine Aufgabe **vor** dem Sammeln oder Kämpfen an
(Shift-Klick auf die Karte). Nach erfüllten Zielen holst du die Belohnung mit
einem Shift-Klick im Journal ab.

## Bei der Rückkehr

Nach dem vollständigen Laden der Spielerdaten meldet Adventara im Chat, wie viele
Quests zur Abholung bereitstehen. Klicke auf den Journal-Link, um ihre Belohnungen
abzuholen. Wenn keine Quest bereit ist, erscheint keine zusätzliche Begrüßungsmeldung.

## Zwei Kampagnen mit klarer Reihenfolge

| Kampagne | Reihenfolge | Abschlussquest |
| --- | --- | --- |
| `ashwood_alarm` – The Ashwood Alarm | `timber_for_the_barricades` → `defend_ashwood` | `defend_ashwood` |
| `broken_banner` – The Broken Banner | `rebuild_the_arsenal` → `last_stand_at_dawn` | `last_stand_at_dawn` |

**The Ashwood Alarm** ist zuerst verfügbar. Starte sie und lies **Next steps**:
Der Hinweis führt zu Farmer Elin. Öffne ihr Questmenü und klicke auf
„Timber for the Barricades“, um die Aufgabe freizuschalten. Dieser erste Klick
nimmt die Quest noch nicht an. Nimm sie anschließend im Journal oder durch
einen weiteren Klick im NPC-Menü ausdrücklich an. Baue frische Stämme ab und
hole die Belohnung im Journal ab.

Erst der Status `COMPLETED` der Holzquest schaltet „Defend Ashwood“ frei.
`READY` allein reicht noch nicht. Nimm die Verteidigungsquest im Journal an,
besiege acht Zombies und vier Skelette und schließe sie im Journal ab.

Dadurch wird **The Broken Banner** verfügbar. Starte diese Kampagne und verfolge
sie, um ihre eigenen Hinweise zu sehen. Bei Miner Bram schaltest du zunächst
„Rebuild the Arsenal“ frei und nimmst sie anschließend ausdrücklich an. Baue
Kohle- und Eisenerz ab und schließe die Aufgabe im Journal ab. Danach kannst du
„Last Stand at Dawn“ im Journal annehmen. Der Abschluss dieser Kampfquest
beendet die zweite Kampagne.

Keine Kampagnenquest hat eine feste Welt, einen Mittelpunkt oder einen Radius.
Ihre Kampfziele zählen an jedem Ort. Du brauchst dafür keine vorbereitete Karte;
für passende Gegner und abbaubare Ressourcen musst du natürlich sorgen.

## Neun Standalone-Aufgaben

Die Nebenquests sind unabhängig von den Kampagnen, bauen aber teilweise aufeinander auf.
Drei Einstiege sind sofort verfügbar: die Holzarbeit, die Ernte und die Straßenpatrouille.
Eine Folgequest wird erst nach dem Abschluss der vorherigen Aufgabe angeboten;
alle Ziele zu erfüllen (`READY`) genügt noch nicht.

| Quest-ID                    | Voraussetzung                             | Aufgabe / Zugang                                                        |
|-----------------------------|-------------------------------------------|-------------------------------------------------------------------------|
| `a_lumberjacks_day`         | Keine                                     | Im Journal annehmen; frische Stämme abbauen und Laub entfernen.         |
| `the_old_farmers_request`   | Keine                                     | Im Journal annehmen; reifen Weizen und reife Kartoffeln ernten.         |
| `scouts_on_the_road`        | Keine                                     | Im Journal annehmen; Zombies und Skelette an beliebigen Orten besiegen. |
| `miners_materials`          | `a_lumberjacks_day` abgeschlossen         | Zwölf Eichenstämme und sechzehn Stein bei Bram abgeben.                 |
| `supplies_for_the_watch`    | `a_lumberjacks_day` abgeschlossen         | Acht Eichenstämme bei Bram abgeben.                                     |
| `the_miners_spare_tools`    | `miners_materials` abgeschlossen          | Bei Bram mit einem Klick annehmen; Kohle- und Eisenerz abbauen.         |
| `routes_for_the_watch`      | `scouts_on_the_road` abgeschlossen        | Zwei Dörfer entdecken.                                                  |
| `creatures_at_the_treeline` | `routes_for_the_watch` abgeschlossen      | Zombies und Spinnen im **North Treeline** besiegen.                     |
| `storm_the_raider_camp`     | `creatures_at_the_treeline` abgeschlossen | Plünderer und Diener im **Old Quarry Camp** besiegen.                   |

Nach der Holzarbeit kannst du zwischen zwei Lieferaufgaben wählen oder beide angehen.
Die Minenreparatur führt anschließend zu Brams Werkzeugauftrag. Der zweite Strang
führt von einer Straßenpatrouille über die Suche nach Nachbardörfern zu den beiden
Gebietskämpfen. Die Erntequest bleibt eine eigenständige Aufgabe.

Nur **Creatures at the Treeline** und **Storm the Raider Camp** demonstrieren
feste Gebiete. Ihre Karten zeigen den Gebietsnamen. Passe Welt, Mittelpunkt und
Radius in ihren Dateien an deine Karte an. Gegner außerhalb zählen bei diesen
beiden Aufgaben nicht. Die anderen Standalone-Aufgaben benötigen kein festes
Questgebiet. Die Erkundungsquest benötigt zwei entdeckbare Dörfer.

## Die beiden NPCs

**Miner Bram** hat weiterhin keinen Dialog, der sein Questmenü verdeckt. Dort
kannst du „The Miner's Spare Tools“ nach Abschluss von „Materials for the Old Mine“
freischalten. Dafür ist keine Kampagne erforderlich.
Nach dem Start der zweiten Kampagne bietet er auch „Rebuild the Arsenal“ an.
Für beide gilt das Requirement `TALK_TO_NPC`. Bram nimmt außerdem die
Gegenstände der beiden Abgabequests an; auch Teilabgaben zählen.

**Farmer Elin** bietet zunächst das normale Questmenü an. „Timber for the
Barricades“ gehört zur ersten Kampagne und hat ebenfalls `TALK_TO_NPC`.
Nach dem Abschluss dieser Holzquest erscheint ihr Hilfe-Dialog für den optionalen
Encounter `farmer_rescue`. So verdeckt das Gespräch nicht die erste Freischaltung.

Nimm „Defend Ashwood“ an, bevor du Elins Angriff ausdrücklich startest. Zuerst
erscheinen acht Zombies, danach vier Skelette; die Pause beträgt fünf Sekunden.
Der Encounter hat weiterhin sein eigenes Spawngebiet. Die Quest zählt diese
Gegner aber unabhängig von ihrem Todesort. Du kannst sie auch mit gewöhnlichen
Gegnern erfüllen, ohne den Encounter zu starten.

Eine Ablehnung startet keinen Angriff. Nach einem Fehlschlag bietet Elin einen
neuen Versuch an. Nach einem erfolgreichen Encounter bedankt sie sich und bietet
keinen weiteren Start an. Ein Encounter-Erfolg ersetzt nicht den ausdrücklichen
Questabschluss im Journal.

## Orte vorbereiten

Die NPCs und ihre bisherigen Koordinaten bleiben erhalten. Passe sie bei Bedarf an:

- Elin braucht für den optionalen Encounter ein geeignetes Spawngebiet in
  `encounters/farmer_rescue.yml`. Keine Kampagnenquest muss dort liegen.
- Bram sollte für Freischaltungen und Abgaben gut erreichbar sein.
- Nur North Treeline und Old Quarry Camp benötigen markierte Questgebiete.
  Wege oder Schilder helfen Spielern, diese beiden Beispiele zu finden.
- Stelle Bäume, reife Felder und Erzvorkommen sowie passende Gegner bereit.

## Vorhandenen Testserver aktualisieren

Adventara überschreibt vorhandene Inhaltsdateien nicht. Ein neues Plugin-JAR
allein ersetzt daher deine bisherigen Beispiele nicht.

Stoppe den Server und sichere deine Definitionen. Übernimm die angepassten
Dateien aus `src/main/resources/quests/`, `campaigns/` und `dialogues/` in den
Plugin-Datenordner. Behalte deine NPC- und Encounter-Koordinaten bei. Die zweite
Kampagne benötigt jetzt den Abschluss der ersten; bereits gespeicherte Zustände
werden durch geänderte YAML-Dateien nicht zurückgesetzt. Verwende für den
vollständigen Freischaltungstest am besten einen frischen Testspieler.

## Kampagnenführung gezielt testen

1. Vor dem Start ist `broken_banner` gesperrt und nennt die erste Kampagne als Voraussetzung.
2. Starte Ashwood. Beide Menüs führen zu **Farmer Elin**, ohne ihren Namen umzuschreiben.
3. Nimm die Holzquest bei Elin mit einem Shift-Linksklick an; Freischalten und Annehmen erfolgen zusammen.
4. Die Hinweise wechseln zu ihren Zielen; die Quest erscheint automatisch im Story-Block der Sidebar. Bringe sie auf `READY` und prüfe den Hinweis zur Belohnungsabholung.
5. Schließe sie ab. Erst jetzt wird „Defend Ashwood“ angeboten; Elins Encounter-Dialog ist erreichbar.
6. Lehne den Encounter ab, starte ihn später und teste Fehlschlag, Wiederholung sowie Logout/Rejoin.
7. Schließe die Verteidigungsquest ab. Prüfe die Freischaltung von Broken Banner und deren Hinweis auf **Miner Bram** nach dem Start.
8. Nimm Brams Arsenalquest mit einem Klick an und schließe sie ab. Prüfe anschließend die letzte Kampfquest.
9. Schließe „A Lumberjack's Day“ ab: Beide Lieferquests werden verfügbar. Teste Teilabgaben, schließe „Materials for the Old Mine“ ab und schalte danach Brams Werkzeugauftrag bei ihm frei.
10. Schließe „Scouts on the Road“ und anschließend „Routes for the Watch“ ab. Prüfe bei den danach freigeschalteten Gebietsquests Gegner innerhalb, außerhalb und auf der Grenze. Erst der Abschluss der Waldrandquest öffnet das Raider-Lager. Bei Kampagnen-Kampfquests darf der Ort keine Rolle spielen.

Das sind vorgesehene Serverprüfungen. Die YAML- und Referenzprüfung ersetzt
keinen tatsächlichen Durchlauf im Spiel.

## Wenn die nächsten Schritte fehlen

Öffne die verfolgte Geschichte im Kampagnenmenü mit Linksklick auf ihre Karte.
Die Detailansicht zeigt oben den Story-Pfad und darunter die klickbaren nächsten
Schritte. Starte eine verfügbare Kampagne oder verfolge eine laufende Kampagne
per Rechtsklick bzw. mit dem Knopf in der Detailansicht. Im Quest-Journal öffnet
**Next steps** dieselbe Ansicht; auch das Story-Banner in `/adventara` führt dorthin.
NPC-Schritte starten einen Wegweiser, während Annahme und Abholung bei
Journalangeboten direkt möglich sind. Die Story-Sidebar lässt sich mit
`/adventara sidebar on|off` umschalten; manuelle Pins bleiben unabhängig davon.

Mit den aktuellen Beispielen sollte nach dem Start von `ashwood_alarm` ein
Hinweis auf Farmer Elin erscheinen. In ihrem Menü nimmst du
`timber_for_the_barricades` mit einem Klick an. Nach dem
Start von `broken_banner` führt es zu Miner Bram und `rebuild_the_arsenal`.

Falls Elin stattdessen sofort ihren Encounter-Dialog öffnet, vergleiche deine
Datei `dialogues/farmer_help.yml` mit dem aktuellen Beispiel: Ihr Hilfe-Dialog
wird erst nach Abschluss der Holzquest verfügbar. Ein früher erreichbarer
Dialog kann das normale Questmenü verdecken. Prüfe auch die Kampagnen- und
Questdateien im Plugin-Datenordner; ein neues JAR ersetzt diese Dateien nicht.

Ein abgeschlossener Spielstand wird durch das Austauschen der Beispiele nicht
zurückgesetzt. Für den ganzen Ablauf eignet sich ein frischer Testspieler.
Die Anleitung beschreibt erwartetes Verhalten; einen tatsächlichen Durchlauf
auf deinem Server musst du weiterhin selbst prüfen.
