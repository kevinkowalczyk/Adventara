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

Das Journal (`/quests`, auch über `/adventara`) zeigt oben die Reiter
**Ready & Active**, **Available**, **Locked** und **Completed**. Der Knopf unten
links wechselt den Bereich (**Everything**, **Story**, **All campaigns**,
**Side quests**). Abholbereite Quests stehen vorn, danach die Quests der
verfolgten Kampagne in Story-Reihenfolge. Der Knopf **Next steps** zeigt die
klickbare Story-Detailansicht der verfolgten Kampagne. Ein Gesprächsangebot kann dort bereits als
Hinweis erscheinen, obwohl seine vollständige Questkarte erst nach der Annahme
im Dialog sichtbar wird.

Jede Questkarte nennt ihre Klicks am Ende des Tooltips: **Linksklick** öffnet
die Detailansicht mit Zielen, Belohnungen als Items und Voraussetzungen,
**Rechtsklick** verfolgt eine aktive Quest in der Sidebar (oder beendet das
Verfolgen), **Shift-Klick** nimmt eine verfügbare Quest an bzw. holt die
Belohnung einer abgeschlossenen Quest ab. Du musst dafür nicht zu einem NPC
zurückkehren. Jede Aktion antwortet mit einer kurzen Meldung über der Hotbar.

Eine Quest, die ein NPC freischaltet, nimmst du in dessen Menü mit einem
Shift-Klick direkt an; Freischalten und Annehmen sind ein Schritt. Der Hinweis
erklärt, ob du dafür das Journal, das NPC-Menü oder eine ausdrückliche
Dialogauswahl verwenden sollst. Filter und Questseiten ändern
nur die angezeigten Karten; sie nehmen keine Aufgaben an.

## Mitgelieferte Beispiele

Die Standardinhalte enthalten neun Standalone-Quests und zwei kleine Kampagnen
mit jeweils zwei Quests. Die zweite Kampagne setzt den Abschluss der ersten
voraus. Drei Aufgaben werden zuerst bei Farmer Elin oder Miner Bram freigeschaltet;
Freischalten und Annehmen erfolgen im NPC-Menü mit einem Klick. Nur zwei Standalone-Kampfquests
verwenden feste Gebiete, die Kampagnenquests zählen Gegner überall. Die Abgaben bei Miner Bram und der
optionale Angriff bei Farmer Elin sind in der
[Testanleitung für die mitgelieferten Quests](../guides/bundled-quests.md) beschrieben.

## Weiterführende Seiten

- [Aufbau einer Questdatei](./definition.md)
- [Objectives und Target-Typen](./objectives.md)
- [Voraussetzungen](./requirements.md)
- [Belohnungen](./rewards.md)
