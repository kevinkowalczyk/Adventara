# Quests

Eine Quest beschreibt eine Aufgabe für einen Spieler. Sie besteht aus
sichtbaren Texten, einem Typ, mindestens einem Ziel sowie optionalen
Voraussetzungen und Belohnungen.

Ein Objective hat einen der folgenden Typen:

- `BLOCK_BREAK`: zählt einen konkreten Blocktyp oder die Mitglieder eines Block-Tags.
- `ENTITY_KILL`: zählt einen konkreten Minecraft-Gegnertyp.
- `DISCOVER_STRUCTURE`: zählt neue Entdeckungen eines unterstützten Strukturtyps.
- `DELIVERY`: wird erhöht, wenn der Spieler passende Gegenstände bei einem
  festgelegten NPC abgibt. Auch Teilabgaben zählen.

Beispiele und die Felder der vier Typen stehen unter
[Objectives und Ziele](./objectives.md).

## Standalone oder Kampagnenquest

Eine Quest ist **Standalone**, wenn ihre ID in keiner Kampagne aufgeführt ist.
Sie kann unabhängig von der Kampagnenauswahl angezeigt und gespielt werden.

Eine **Kampagnenquest** wird unter `quests` in einer Kampagnendatei eingetragen.
Ihre Questdatei bleibt ansonsten unverändert. Dadurch muss die Questdefinition
die Kampagnenstruktur nicht kennen.

## Lebenszyklus

Eine Quest durchläuft diese Zustände:

1. `LOCKED` – Voraussetzungen sind noch nicht erfüllt.
2. `UNLOCKED` – die Quest ist verfügbar.
3. `ACTIVE` – der Spieler hat sie aktiviert; Fortschritt wird verarbeitet.
4. `READY` – alle Objectives sind erfüllt.
5. `COMPLETED` – die Quest wurde abgeschlossen und Belohnungen wurden vergeben.

Diese Statuswerte werden nicht direkt in der Konfiguration verwendet. Adventara
verwaltet sie pro Spieler und speichert sie in der Datenbank.

## Orientierung im Quest-Journal

Im Journal unter `/quests` findest du in den kampagnenbezogenen Ansichten auch
**Next steps** für die verfolgte Kampagne. Ein Gesprächsangebot kann dort bereits
als Hinweis erscheinen, obwohl seine vollständige Questkarte erst nach der
Annahme im Dialog sichtbar wird. So weißt du, wen du ansprechen solltest, ohne
zukünftige Aufgaben vorwegzunehmen. In der Ansicht **Standalone** werden keine
Kampagnenhinweise angezeigt.

Die Questkarten erklären die nächste Aktion: Eine verfügbare Aufgabe nimmst du
mit einem Linksklick an. Während sie aktiv ist, erfüllst du ihre Ziele. Sobald
alle Ziele erfüllt sind, schließt du sie mit einem Linksklick im Journal ab und
holst damit ihre Belohnung ab. Du musst dafür nicht zu einem NPC zurückkehren.

Wird eine Aufgabe zuerst bei einem NPC freigeschaltet, ist die Annahme noch ein
eigener Schritt. Der Hinweis erklärt, ob du dafür das Journal, das NPC-Menü oder
eine ausdrückliche Dialogauswahl verwenden sollst. Filter und Questseiten ändern
nur die angezeigten Karten; sie nehmen keine Aufgaben an.

## Mitgelieferte Beispiele

Die Standardinhalte enthalten neun Standalone-Quests und zwei kleine Kampagnen
mit jeweils zwei Quests. Die zweite Kampagne setzt den Abschluss der ersten
voraus. Drei Aufgaben werden zuerst bei Farmer Elin oder Miner Bram freigeschaltet;
die Annahme bleibt danach ein eigener Schritt. Nur zwei Standalone-Kampfquests
verwenden feste Gebiete, die Kampagnenquests zählen Gegner überall. Die Abgaben bei Miner Bram und der
optionale Angriff bei Farmer Elin sind in der
[Testanleitung für die mitgelieferten Quests](../guides/bundled-quests.md) beschrieben.

## Weiterführende Seiten

- [Aufbau einer Questdatei](./definition.md)
- [Objectives und Target-Typen](./objectives.md)
- [Voraussetzungen](./requirements.md)
- [Belohnungen](./rewards.md)
