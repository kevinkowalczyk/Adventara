# Fehlerbehebung

## Eine Definition wird nicht geladen

1. Prüfe die Serverkonsole direkt nach dem Start auf Fehlermeldungen.
2. Prüfe YAML-Einrückungen und verwende keine Tabulatoren.
3. Vergleiche Enum-Werte mit der jeweiligen Referenz.
4. Prüfe, ob referenzierte Quest-, Kampagnen- und NPC-IDs existieren.
5. Stelle sicher, dass die Datei auf `.yml` endet und im richtigen Ordner liegt.
6. Schreibe ganze Zahlen ohne Anführungszeichen (`amount: 5`, nicht `amount: "5"`) und
   verwende jeden Schlüssel pro Ebene nur einmal.

Eine Datei mit solchen Fehlern wird übersprungen. Verweist eine Kampagne auf eine
übersprungene Quest, startet das Plugin nicht; behebe zuerst den früheren Fehler im Log.
In `npcs.yml`, `rewards.yml` und `achievements.yml` verhindert ein solcher Fehler den Start.

## Das Log meldet „No … definitions found“

Das ist kein Fehler: Die genannte Datei oder der Ordner fehlt oder ist leer, und du
nutzt diese Inhalte nicht. Hast du dort Definitionen erwartet, prüfe Name und Ort der
Datei. Bei `default-content.enabled: false` zählen mitgelieferte Dateien nicht mit.

## Eine Quest erscheint nicht

- Ist `deprecated` auf `false` gesetzt?
- Ist sie einer noch gesperrten Kampagne zugeordnet?
- Sind ihre Requirements erfüllt?
- Zeigt der Menüfilter Standalone-Quests oder die richtige Kampagne?
- Wurde der Spielerzustand nach dem Erstellen der Definition neu geladen?

## Ein Objective erhält keinen Fortschritt

- Die Quest muss `ACTIVE` sein.
- Der `target` muss zum tatsächlichen Block, Entity- oder Strukturereignis passen.
- Bei Feldfrüchten zählt nur ein vollständig ausgewachsenes Exemplar.
- Vom Spieler platzierte Ressourcenblöcke zählen nicht als natürliche Blöcke.
- Eine Exploration-Struktur zählt pro Spieler nur bei der ersten Entdeckung.

## Kampagne bleibt gesperrt

Prüfe `requirements` und die ID der vorausgesetzten Kampagne. Eine Kampagne mit
`CAMPAIGN_COMPLETED` wird erst verfügbar, nachdem die referenzierte Kampagne
tatsächlich den Status `COMPLETED` erreicht hat.

## Änderungen scheinen ignoriert zu werden

Stoppe den Server vollständig, bearbeite die Datei und starte ihn neu. Vermeide
es, technische IDs zu ändern. Prüfe bei Standarddateien außerdem
`default-content.enabled` und kontrolliere, ob du die Datei im tatsächlichen
Plugin-Datenordner bearbeitet hast.

## Datenbereinigung

Nutze `DELETE_DEPRECATED` oder `DELETE_MISSING` erst nach einem Backup. Eine
vorübergehend fehlerhaft geladene oder umbenannte Definition könnte sonst wie
absichtlich entfernter Inhalt behandelt werden.
