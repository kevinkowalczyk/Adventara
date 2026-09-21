# Quests

Eine Quest beschreibt eine Aufgabe für einen Spieler. Sie besteht aus sichtbaren
Texten, einem Typ, mindestens einem Ziel und optionalen Voraussetzungen und
Belohnungen.

## Standalone oder Kampagnenquest

Eine Quest ist **Standalone**, wenn ihre ID in keiner Kampagne aufgeführt ist.
Sie kann unabhängig von der Kampagnenauswahl angezeigt und gespielt werden.

Eine **Kampagnenquest** wird unter `quests` einer Kampagnendatei eingetragen.
Ihre Questdatei bleibt ansonsten unverändert. Diese Richtung der Zuordnung
verhindert, dass die Questdefinition die Kampagnenstruktur kennen muss.

## Lebenszyklus

Eine Quest durchläuft diese Zustände:

1. `LOCKED` – Voraussetzungen sind noch nicht erfüllt.
2. `UNLOCKED` – die Quest ist verfügbar.
3. `ACTIVE` – der Spieler hat sie aktiviert; Fortschritt wird verarbeitet.
4. `READY` – alle Objectives sind erfüllt.
5. `COMPLETED` – die Quest wurde abgeschlossen und Belohnungen wurden vergeben.

Die Konfiguration verwendet diese Statuswerte nicht direkt. Adventara verwaltet
sie pro Spieler und speichert sie in der Datenbank.

## Weiterführende Seiten

- [Aufbau einer Questdatei](./definition.md)
- [Objectives und Target-Typen](./objectives.md)
- [Voraussetzungen](./requirements.md)
- [Belohnungen](./rewards.md)
