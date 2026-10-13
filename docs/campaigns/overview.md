# Kampagnen

Kampagnen verbinden Quests zu einer zusammenhängenden Geschichte. Sie verwalten
keine Kopien der Quests, sondern referenzieren deren IDs.

## Status einer Kampagne

- `LOCKED` – Voraussetzungen fehlen.
- `AVAILABLE` – die Kampagne kann gestartet werden.
- `IN_PROGRESS` – die Kampagne läuft.
- `COMPLETED` – die Abschlussbedingung wurde erfüllt.

Der Status wird pro Spieler gespeichert. Mehrere Kampagnen können gleichzeitig
laufen, aber ein Spieler verfolgt höchstens eine davon. Die verfolgte Kampagne
bestimmt vor allem, welche Questreihe in der Oberfläche hervorgehoben wird;
andere laufende Kampagnen verlieren dadurch weder Status noch Fortschritt.

## Orientierung im Spiel

Öffne `/campaigns` für die Reiter **In progress**, **Available**, **Completed** und
**Locked**. Linksklick auf eine Kapitelkarte öffnet die Geschichte. Rechtsklick
startet eine verfügbare Kampagne oder verfolgt eine laufende. Die Karte zeigt
Story-Teaser, Questfortschritt und bei gesperrten Kampagnen die Voraussetzungen.

In der Detailansicht steht oben der Story-Pfad in der Reihenfolge der Quests.
Erledigte Aufgaben erscheinen als Smaragd, der aktuelle Schritt als hervorgehobener
Kompass. Gesperrte Knoten heißen **???**, damit spätere Kapitel verborgen bleiben.
Sichtbare Knoten öffnen die Quest-Details; lange Pfade haben eigene Seitenknöpfe.

Darunter stehen klickbare nächste Schritte: Belohnungen abholen, eine Journalquest
annehmen, Ziele verfolgen oder den Weg zum Ansprechpartner anzeigen. Die
Klickhinweise stehen im Tooltip. NPC- und Dialogangebote nimmst du weiterhin am
NPC bzw. durch dessen ausdrückliche Dialogauswahl an. Ein Wegweiser nimmt keine
Quest an. Hinweise betreffen die verfolgte Kampagne; andere Geschichten lassen
sich unabhängig davon ansehen und zur Verfolgung auswählen.

Ein Ansprechpartner erscheint auch dann, wenn sein Dialog über eine sichtbare
`OPEN_QUESTS`-Antwort zum NPC-Questmenü führt. Die Voraussetzungen der Quest
müssen dabei weiterhin erfüllt sein.

Das Story-Banner im Hauptmenü und **Next steps** im Journal öffnen dieselbe
Detailansicht. Ladezustände und fehlende Schritte erscheinen als eigene Karten.
Öffne das Menü nach Ende des Ladevorgangs erneut.

## Sidebar und Wegweiser

Standardmäßig zeigt die Sidebar die verfolgte Kampagne, ihren nächsten Schritt
und ihre aktiven Quests automatisch. Dafür werden keine manuellen Pins angelegt.
Der Schalter im Hauptmenü oder in der Story-Ansicht und
`/adventara sidebar on|off|toggle` ändern diese Einstellung; sie bleibt nach einem Relog
erhalten. Ausgeschaltet bleiben nur manuell verfolgte Quests sichtbar.

Die Sidebar hat höchstens 15 Zeilen. Story-Hinweise haben Vorrang; lange Ziellisten
werden zusammengefasst. Manuelle Pins, die vorübergehend nicht passen, bleiben
gespeichert und erscheinen wieder, sobald Platz vorhanden ist.

Ein Klick auf einen Ansprechpartner bzw. Shift-Linksklick auf eine Zielkarte
mit Gebiet startet den Wegweiser. Über der Hotbar stehen Zielname, Richtung
relativ zur Blickrichtung und Entfernung. Derselbe Klick beendet ihn wieder.
Schließe das Menü nach dem Klick, um die Anzeige über der Hotbar zu sehen.
Er endet bei Ankunft (höchstens vier Blöcke horizontal), nach 120 Sekunden,
bei Weltwechsel oder Logout. Für Ziele in einer anderen Welt zeigt er deren Namen.
Dialoge und aktive Fähigkeiten haben bei der Actionbar Vorrang.

## Questzuordnung

Quests kennen ihre Kampagne nicht. Stattdessen enthält die Kampagnendatei die
Quest-IDs. Das hat zwei Vorteile:

- Eine Questdefinition bleibt unabhängig von ihrer Präsentation in einer Story.
- Standalone-Quests sind automatisch jene Quests, die keine Kampagne referenziert.

Dadurch muss die Kampagnenvalidierung allerdings unbekannte oder doppelt
zugeordnete Quest-IDs zuverlässig erkennen.

## Abschluss

Eine Kampagne wird über ihre definierte `final-quest` abgeschlossen. Andere
Quests der Kampagne müssen dann nicht zwingend abgeschlossen sein. Dadurch sind
optionale Nebenquests innerhalb einer Kampagne möglich.

## Die mitgelieferte Geschichte

**The Ember Banner** führt durch Arrival in Ashwood → The Ashwood Alarm → The
Broken Banner → Roads Beyond Ashwood → The Hollow Below. Jede Folgekampagne
verlangt den Abschluss der vorigen; ihre Pflichtquests bilden eine vollständige
Kette. Vier zusätzliche Dorfaufgaben bleiben außerhalb der Kampagnen.

Vor dem ersten Start steht der Prolog unter **Available**. Die
[Spielanleitung](../guides/bundled-quests.md) erklärt den Ablauf; Betreiber müssen
[Orte und Strukturen vorbereiten](../guide/story-setup.md).
