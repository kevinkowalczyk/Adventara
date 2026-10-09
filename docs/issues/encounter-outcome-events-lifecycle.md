### Beschreibung

Als Serverbetreiber möchte ich erfolgreiche und fehlgeschlagene Encounter-Versuche über ein Ergebnisereignis im Spieler-Lifecycle speichern lassen, damit Dialogbedingungen anschließend den tatsächlichen Ausgang berücksichtigen können.

### Fachliche Anforderungen

- [x] Eine gestartete Encounter-Session veröffentlicht genau ein Domain-Ergebnisereignis mit Session-ID, Spieler-ID, Encounter-ID und dem Ergebnis `FAILED` oder `COMPLETED`.
- [x] Das erfolgreiche Besiegen aller Wellen erzeugt `COMPLETED`. Timeout, Spielertod, Verlassen des Servers, expliziter Abbruch oder unerwartetes Verschwinden eines Angreifers erzeugen `FAILED` für einen gestarteten Versuch.
- [x] Abgelehnte Startanforderungen und vollständig zurückgerollte Starts ohne erfolgreich gestarteten Versuch verändern keinen gespeicherten Ergebnisstatus.
- [x] Ein Listener übergibt das Ergebnis an `EncounterLifecycleService.completeEncounter` beziehungsweise `failEncounter`; die bestehenden Übergangsregeln und atomaren Aktualisierungen bleiben maßgeblich.
- [x] Ergebnisfeststellung und Entity-Aufräumen bleiben getrennt. Wiederholtes Aufräumen, Removal-Retries und konkurrierende Abschlussursachen veröffentlichen kein zweites Ergebnis.
- [x] Ein Ergebnis kann keinen bereits gespeicherten Abschluss zurücksetzen. Erfolgreiche Änderungen veröffentlichen weiterhin `EncounterStatusUpdatedEvent` und markieren die Spielerdaten als geändert.
- [x] Die Verarbeitung berücksichtigt Spieler-Scheduler, Login-Generation und die Reihenfolge von Ergebnisänderung, Leave-Speicherung und Cache-Entfernung. Ergebnisse alter Sessions verändern keine neu geladene Spieler-Session.
- [x] Beim Plugin-Shutdown werden Ergebnisse gestarteter Versuche vor dem finalen Persistenz-Snapshot verarbeitet; fehlende Cache-Einträge werden nicht nachträglich erzeugt.
- [x] Gültige Encounter-Definitionen werden vor dem Laden von Spielerstatus in der Datenbank registriert, damit der Cache auf einem frischen Server `INCOMPLETE` bereitstellen und spätere Ergebnisse speichern kann.

### Akzeptanzkriterien

- [x] Ein erfolgreicher Versuch aktualisiert seinen Spielerstatus auf `COMPLETED`; ein fehlgeschlagener gestarteter Versuch auf `FAILED`.
- [x] Eine bereits abgeschlossene Definition bleibt bei einem späteren Fehlschlag `COMPLETED`.
- [x] Wiederholte Ergebnis- und Cleanup-Aufrufe erzeugen keine doppelten Ereignisse oder Dirty-Markierungen für denselben Übergang.
- [x] Konkurrierendes Wellenende und Abbrechen legen genau einen Ausgang fest.
- [x] Ergebnisse bleiben nach Speichern und erneutem Login erhalten und steuern die neuen Dialogbedingungen.
- [x] Player-Leave, Rejoin und Plugin-Shutdown verlieren kein bereits festgestelltes Ergebnis und überschreiben keine Daten einer anderen Login-Generation.
- [x] Ein neuer Server ohne bestehende Encounter-Datenbankeinträge kann nach Registrierung der YAML-Definitionen Status laden, einen Versuch abschließen und den passenden Dialog anzeigen.
- [x] Tests prüfen Ergebnisursachen, Idempotenz, Konkurrenzfälle und Persistenz ohne Bukkit-Mocks für die Domain- und Service-Logik.

### Umsetzung

Ein neues `EncounterFinishedEvent` beschreibt den endgültigen Ausgang einer Session. Sein Ergebnis-Typ lässt ausschließlich `FAILED` und `COMPLETED` zu; `INCOMPLETE` ist kein Session-Ergebnis. Der Session-Koordinator legt den Ausgang einmalig fest und veröffentlicht ihn, bevor das Ergebnis durch Leave-Speicherung oder Shutdown verloren gehen kann. Die Veröffentlichung darf nicht an erfolgreiche Entity-Entfernung gekoppelt sein, da deren Wiederholung sonst die Speicherung verzögern oder doppelte Ergebnisse erzeugen würde.

Ein schlanker Event-Listener ruft die expliziten Lifecycle-Aktionen auf. Dadurch bleiben Session-Steuerung, Spieler-Lifecycle und Persistenz getrennt; der bestehende Status-Service veröffentlicht erst nach einer tatsächlichen Änderung `EncounterStatusUpdatedEvent`. Dieses Statusereignis ist eine Änderungsnachricht und darf nicht wieder als Session-Ergebnis verarbeitet werden.

`EncounterSessionLifecycleEvent.Type.RELEASED` bleibt ein Signal für freigegebene Ressourcen. Es unterscheidet weder Erfolg von Abbruch noch einen vollständig zurückgerollten Start und eignet sich deshalb nicht als Ergebnisereignis.

Die Reihenfolge beim Logout und Shutdown muss explizit koordiniert werden. Nur einen Async-Handler oder einen Spieler-Scheduler aufzurufen reicht nicht, wenn der Cache vorher entfernt oder der Persistenz-Snapshot bereits erstellt wird. Die Ergebnisbestätigung koordiniert die Speicherung ohne auf Entity-Aufräumen zu warten. Die Definition-Registrierung erfolgt nach der Datenbankmigration und vor dem Laden von Spielerstatus.

### Abgrenzung

Dieses Issue ist umgesetzt. Die bereits vorhandenen Dialog-Statusbedingungen lesen den aktualisierten Status. Belohnungen, Gruppen-Encounters und zusätzliche Dialogaktionen sind nicht Bestandteil dieses Issues.


### Verifikation

- Vollständiger Maven-Testlauf erfolgreich: 1328 Tests, keine Fehler oder übersprungenen Tests.
- Neue Service- und SQLite-Integrationstests prüfen Ergebnisursachen, konkurrierende Abschlüsse, Cleanup-Retries, Login-Generationen, Logout/Rejoin und Shutdown.
- Subagent-Review abgeschlossen; gefundene Architektur- und Nebenläufigkeitsprobleme behoben.
- Technische Dokumentation unter `docs/architecture/encounters/` aktualisiert.
