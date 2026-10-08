# Encounter-Cache beim Spielerbeitritt und Verlassen laden und speichern

### Beschreibung

Als Serverbetreiber möchte ich Encounter-Statuswerte beim Beitritt eines Spielers asynchron aus der Datenbank in den Cache laden und beim Verlassen zuverlässig speichern, damit der Fortschritt erhalten bleibt und Datenbankzugriffe den Spielbetrieb nicht blockieren.

### Fachliche Anforderungen

- [ ] Ein `EncounterPersistenceService` mit passender Implementierung verbindet den `EncounterDao` mit dem `EncounterCache` und orientiert sich an den bestehenden Persistence-Services.
- [ ] Der Service wird in die vorhandene `PlayerDataPersistenceService`-Koordination für Laden, Speichern und Entfernen eingebunden. Es entstehen keine parallelen Join-/Leave-Listener mit eigener Ablaufsteuerung.
- [ ] Datenbankabfragen erfolgen über einen passenden, qualifizierten Datenbank-Executor. Folia-Regionen und Entity-Scheduler werden nicht durch Datenbankzugriffe oder das Warten auf Futures blockiert.
- [ ] Das Laden verwendet `prepareLoad` und `PreparedPlayerDataLoad`: Die Daten werden zunächst asynchron gelesen und erst nach erfolgreicher Prüfung der aktiven Login-Generation durch den vorhandenen Coordinator in den Cache übernommen.
- [ ] Geladene Statuswerte einschließlich der vom DAO gelieferten `INCOMPLETE`-Standardwerte markieren den Spieler nicht als geändert und überschreiben keine aktuelleren Cache-Werte.
- [ ] Beim Verlassen über `PlayerLeftEvent` werden ausstehende Änderungen über die bestehende Koordination gespeichert. Cache-Daten werden erst nach erfolgreichem Speichern entfernt; unveränderte Daten können ohne zusätzlichen Speichervorgang entfernt werden.
- [ ] Speichervorgänge verwenden unveränderliche Snapshots. Änderungen während eines Speichervorgangs dürfen weder verloren gehen noch durch eine veraltete Clean-Markierung übersehen werden.
- [ ] Schnelle Reconnects sind abgesichert: Ein verspätetes Ladeergebnis einer alten Sitzung darf nicht übernommen werden, und deren Leave-Abschluss darf den Cache einer neuen Sitzung nicht entfernen. Die vorhandene Reihenfolge von Speicher- und Ladevorgängen pro Spieler wird eingehalten.
- [ ] Lade- und Speicherfehler werden mit Spieler-UUID und Ursache protokolliert und an die vorhandene Fehlerbehandlung weitergegeben. Ein Ladefehler darf nicht als erfolgreich geladener, leerer oder unvollständiger Statusbestand behandelt werden. Nach einem Speicherfehler bleiben die Daten für einen erneuten Versuch erhalten und als geändert markiert.
- [ ] Encounter-Daten werden in vorhandene Dirty-Saves und den Shutdown-Speicherpfad aufgenommen; ausstehende Speicheroperationen werden über die bestehende Infrastruktur berücksichtigt.
- [ ] Öffentliche Service-Methoden erhalten aussagekräftige Javadocs mit Parametern, Rückgabewerten und Fehlerverhalten.

### Akzeptanzkriterien

- [ ] Nach erfolgreichem Beitritt enthält der Cache die gespeicherten Encounter-Statuswerte und die Standardwerte bekannter Definitionen ohne gespeicherten Status.
- [ ] Ein geänderter Status wird beim Verlassen gespeichert und nach erneutem Beitritt korrekt geladen.
- [ ] Nach erfolgreichem Verlassen sind die Cache-Daten dieser Sitzung entfernt; andere Spieler bleiben unverändert.
- [ ] Verlässt ein Spieler den Server vor Abschluss des Ladens, erzeugt das verspätete Ergebnis keinen neuen Cache-Eintrag.
- [ ] Ein Reconnect während laufender Lade- oder Speicheroperationen führt weder zu veralteten Statuswerten noch zum Entfernen der neuen Sitzung.
- [ ] Bei einem Speicherfehler gehen keine Cache-Daten verloren; ein späterer erfolgreicher Versuch kann sie speichern und anschließend entfernen.
- [ ] Änderungen während eines Speichervorgangs bleiben für einen weiteren Save vorgemerkt.
- [ ] Fehler beim Laden werden durch die bestehende PlayerData-Fehlerbehandlung erkennbar; aus unvollständig geladenen Daten werden keine Standardwerte zurückgespeichert.
- [ ] Dirty-Saves und Plugin-Shutdown berücksichtigen auch Encounter-Statuswerte.
- [ ] Tests im vorhandenen Arrange-/Act-/Assert-Stil prüfen Join, Leave, Reconnect, verspätete Futures, parallele Änderungen und Fehlerfälle mit kontrollierbaren Executoren und ohne Bukkit-Mocks. Ein Integrationstest prüft den Status-Roundtrip über die tatsächliche Datenbank.

### Voraussetzungen und Abgrenzung

Vorausgesetzt werden der Encounter-Status-DAO, registrierte Encounter-Definitionen und der `EncounterCache`. Die Registrierung der YAML-Definitionen in der Datenbank ist ein separater Schritt. Dieses Issue verwaltet ausschließlich persistente Spielerstatuswerte; aktive Encounter-Sessions werden nicht wiederhergestellt. Automatische Statuswechsel beim Abschluss oder Abbruch eines Encounters sowie statusabhängige Dialogbedingungen folgen separat. Das Entfernen laufender Encounter-Gegner beim Verlassen bleibt Aufgabe des vorhandenen Session-Cleanups.
