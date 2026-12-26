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

Ohne `achievements.yml` oder mit leerer Datei zeigt das Menü einen Hinweis und
Adventara führt diese Zähler nicht.

Ein freigeschaltetes Achievement bleibt freigeschaltet, wenn später sein
Schwellenwert steigt oder ein Quellwert sinkt. Entfernte Definitionen löschen
keine historischen Freischaltungen. Eine Änderung von Titel, Beschreibung oder
Kategorie verändert die Spielerzuordnung nicht. Veröffentliche IDs deshalb
mit Bedacht: Eine Umbenennung benötigt eine ausdrückliche Datenmigration.

Die bisherigen IDs `WOODCUTTING_MASTER`, `MONSTER_HUNTER` und `QUEST_HUNTER`
bleiben bestehen. `MONSTER_HUNTER` zählt weiterhin abgeschlossene Kampfquests.

## Menü im Spiel

`/achievements` oder die Hub-Kachel öffnet die Übersicht. Oben stehen bis zu vier
Kategorie-Reiter einschließlich **All**. Bei mehr Kategorien blätterst du mit
**Previous categories** / **Next categories** in der Werkzeugleiste; diese
Knöpfe ändern die Kartenseite nicht. Die Reiter zu den anderen Menüs bleiben sichtbar.

Der Statusknopf links unten wechselt per Linksklick vorwärts und per Rechtsklick
rückwärts zwischen **All**, **In progress**, **Blocked** und **Unlocked**.
**In progress** enthält nur Achievements mit erfüllten Voraussetzungen und zeigt
den höchsten relativen Fortschritt zuerst. **Blocked** zeigt die noch durch
Voraussetzungen gesperrten Einträge. Filterwechsel beginnen auf Kartenseite 1.

Die Zählung **Unlocked N / M** und die Rangzahlen beziehen sich immer auf alle
Achievements. Darunter stehen bis zu 21 Karten pro Seite. Icons unterscheiden
Kategorien; Einträge mit fehlenden Voraussetzungen zeigen stattdessen grauen
Farbstoff. Noch nicht freigeschaltete Titel sind grau, freigeschaltete Titel haben
Rangfarbe und Glanz. Tooltips nennen Voraussetzungen mit ihren Titeln, erfüllte
mit grünem ✔, fehlende mit rotem ✖. Das Freischaltdatum,
z. B. **12 Oct 2026**, folgt der lokalen Zeitzone des Servers.

Das Menü aktualisiert Fortschritt und neue Freischaltungen automatisch. Öffnen,
Filtern und Blättern schalten selbst kein Achievement frei. Zurück unten links
führt zum Hub; der Schließen-Knopf beendet die Ansicht.

## Erfolge in The Ember Banner

**A Place at the Table** folgt dem Prolog; **Ashwood Defender**, **Banner Breaker**,
**Pathfinder** und **Light in the Hollow** zeichnen die vier Kapitel aus.
**Saga of Ashwood** verlangt alle fünf spezifischen Kampagnen-Erfolge.

Die vier Nebenquest-Erfolge heißen **Friend of the Sawmill**, **Shelter for the
Watch**, **Sound Beams** und **Bram's Apprentice**. Zusammen öffnen sie
**Helping Hands**. Die Sammelerfolge kombinieren eine Anzahlbedingung mit diesen
Voraussetzungen, weil `target` derzeit einen einzelnen Wert statt einer Liste
annimmt. Andere Quests oder Kampagnen ersetzen keinen fehlenden eigenen Abschluss.

Alle bisherigen IDs und Bedingungen bleiben erhalten. `GOBLIN_HUNTER` heißt
jetzt **Hollowed Hunter** und zählt weiterhin Zombies. Aktualisiere bestehende
Dateien ausdrücklich; Hinweise stehen in der [Story-Einrichtung](../guide/story-setup.md).

## Weiterführende Seiten

- [Aufbau der Achievement-Datei](./definition.md)
- [Bedingungstypen und Beispiele](./requirements.md)
- [Zulässige Targets](./targets.md)

Bestehende Dateien im Plugin-Datenverzeichnis werden nicht überschrieben.
Ergänze neue Definitionen bei Bedarf anhand der gebündelten `achievements.yml`.
