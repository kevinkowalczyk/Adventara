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

## Mitgelieferte Beispiele

Die Standardinhalte enthalten neun Standalone-Quests und zwei kleine Kampagnen
mit jeweils zwei Quests. Alle Aufgaben werden im Quest-Journal angenommen;
NPC-Gespräche sind keine Voraussetzung. Die Abgaben bei Miner Bram und der
optionale Angriff bei Farmer Elin sind in der
[Testanleitung für die mitgelieferten Quests](../guides/bundled-quests.md) beschrieben.

## Weiterführende Seiten

- [Aufbau einer Questdatei](./definition.md)
- [Objectives und Target-Typen](./objectives.md)
- [Voraussetzungen](./requirements.md)
- [Belohnungen](./rewards.md)
