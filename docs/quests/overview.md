# Quests

Eine Quest beschreibt eine Aufgabe für einen Spieler. Sie besteht aus
sichtbaren Texten, einem Typ, mindestens einem Ziel sowie optionalen
Voraussetzungen und Belohnungen.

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

## Weiterführende Seiten

- [Aufbau einer Questdatei](./definition.md)
- [Objectives und Target-Typen](./objectives.md)
- [Voraussetzungen](./requirements.md)
- [Belohnungen](./rewards.md)
