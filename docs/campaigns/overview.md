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
