# Achievements

Achievements zeichnen einmalige Erfolge eines Spielers aus. Du definierst sie
in `plugins/Adventara/achievements.yml`. Jede Definition hat eine stabile ID,
sichtbare Texte, einen Rang und eine messbare Bedingung. Optional kannst du
andere Achievements als Voraussetzungen festlegen.

Adventara prüft die Bedingungen nach dem vollständigen Laden der Spielerdaten
und bei passenden Spielereignissen. Die erste Freischaltung speichert ihren
Zeitpunkt und löst eine Benachrichtigung aus. Wiederholte Prüfungen erzeugen
keine weitere Freischaltung. Achievements vergeben keine impliziten Belohnungen.

## Fortschritt und gespeicherte Erfolge

Questabschlüsse, Kampagnenabschlüsse, Skill-Level und Strukturentdeckungen werden
aus den jeweiligen Spielerdaten gelesen. Zulässige Blockabbauaktionen und
zugeordnete Kills erhalten eigene dauerhafte Zähler. Mehrere Achievements können
dieselbe Quelle mit unterschiedlichen Schwellen verwenden.

Ein freigeschaltetes Achievement bleibt freigeschaltet, wenn später sein
Schwellenwert steigt oder ein Quellwert sinkt. Entfernte Definitionen löschen
keine historischen Freischaltungen. Eine Änderung von Titel, Beschreibung oder
Kategorie verändert die Spielerzuordnung nicht. Veröffentliche IDs deshalb
mit Bedacht: Eine Umbenennung benötigt eine ausdrückliche Datenmigration.

Die bisherigen IDs `WOODCUTTING_MASTER`, `MONSTER_HUNTER` und `QUEST_HUNTER`
bleiben bestehen. `MONSTER_HUNTER` zählt weiterhin abgeschlossene Kampfquests.

## Weiterführende Seiten

- [Aufbau der Achievement-Datei](./definition.md)
- [Bedingungstypen und Beispiele](./requirements.md)
- [Zulässige Targets](./targets.md)

Bestehende Dateien im Plugin-Datenverzeichnis werden nicht überschrieben.
Ergänze neue Definitionen bei Bedarf anhand der gebündelten `achievements.yml`.
