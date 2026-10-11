# Mitgelieferte Quests testen

Die Beispielinhalte lassen sich ohne eine lange Kette von NPC-Gesprächen spielen.
Neun Quests sind unabhängig von Kampagnen verfügbar. Zwei kleine Kampagnen
bieten jeweils zwei weitere Aufgaben. Alle Quests werden im Quest-Journal
angenommen. Es gibt keine Voraussetzungen durch andere Quests oder NPC-Gespräche.

Öffne `/quests` und nimm die gewünschte Aufgabe **vor** dem Sammeln, Erkunden
oder Kämpfen an. Wenn alle Ziele erfüllt sind, schließe die Quest im Journal ab,
um die Belohnung zu erhalten.

## Neun unabhängige Aufgaben

| Quest-ID                    | Aufgabe                                                       |
|-----------------------------|---------------------------------------------------------------|
| `a_lumberjacks_day`         | Frische Stämme abbauen und Laub entfernen.                    |
| `the_old_farmers_request`   | Reifen Weizen und reife Kartoffeln ernten.                    |
| `the_miners_spare_tools`    | Kohle- und Eisenerz abbauen.                                  |
| `miners_materials`          | Zwölf Eichenstämme und sechzehn Stein bei Miner Bram abgeben. |
| `supplies_for_the_watch`    | Acht Eichenstämme bei Miner Bram abgeben.                     |
| `routes_for_the_watch`      | Zwei Dörfer entdecken.                                        |
| `creatures_at_the_treeline` | Zombies und Spinnen im North Treeline besiegen.               |
| `scouts_on_the_road`        | Zombies und Skelette auf der North Road besiegen.             |
| `storm_the_raider_camp`     | Plünderer und Diener im Old Quarry Camp besiegen.             |

Du kannst die Reihenfolge frei wählen. Die Kampfquests prüfen das jeweilige
Gebiet; außerhalb getötete Gegner zählen nicht. Die übrigen Kampfaufgaben starten
keinen Angriff automatisch. Sorge dort selbst für passende Gegner, beispielsweise
durch geeignete Spawnmöglichkeiten auf deiner Testkarte.

## Zwei kleine Kampagnen

Starte zunächst die gewünschte Kampagne im Kampagnenmenü. Ihre beiden Aufgaben
sind anschließend im Journal verfügbar und werden dort einzeln angenommen.
Auch die zweite Kampagne benötigt keinen Abschluss der ersten.

| Kampagne | Quest-IDs | Abschlussquest |
| --- | --- | --- |
| `ashwood_alarm` – The Ashwood Alarm | `timber_for_the_barricades`, `defend_ashwood` | `defend_ashwood` |
| `broken_banner` – The Broken Banner | `rebuild_the_arsenal`, `last_stand_at_dawn` | `last_stand_at_dawn` |

Die Holz- beziehungsweise Erzaufgabe ist jeweils eine freiwillige Vorbereitung.
Der Abschluss der angegebenen Abschlussquest beendet die Kampagne. Spiele die
Vorbereitung zuerst, wenn du beide Aufgaben testen möchtest.

## Zwei NPCs mit klaren Aufgaben

**Miner Bram** nimmt Gegenstände für die beiden Standalone-Abgabequests an.
Nimm die Quest im Journal an und öffne anschließend sein NPC-Menü. Du kannst
Gegenstände in mehreren Teilabgaben übergeben. Bram hat bewusst keinen Dialog,
der dieses Menü verdeckt. Nach der vollständigen Abgabe holst du die Belohnung
im Journal ab.

**Farmer Elin** bietet einen optionalen Angriff am Southfield an. Für den
Questtest starte `ashwood_alarm` und nimm `defend_ashwood` an, bevor du zustimmst.
Der Dialog selbst benötigt keine Quest und startet erst nach deiner ausdrücklichen
Zustimmung den Encounter `farmer_rescue`.

Zuerst erscheinen acht Zombies, danach vier Skelette. Zwischen dem Ende der
ersten und dem Beginn der zweiten Welle liegen fünf Sekunden. Die Gegner passen
zu den beiden Zielen von „Defend Ashwood“. Die Quest prüft die Todesposition:
Halte die Gegner innerhalb des Southfield, damit alle Tötungen zählen.

Eine Ablehnung startet nichts. Nach einem fehlgeschlagenen Encounter bietet Elin
einen erneuten Versuch an. Nach einem erfolgreichen Encounter bedankt sie sich;
der Dialog bietet dann keinen weiteren Start an. Falls du die Quest erst danach
annimmst, musst du ihre Ziele mit anderen passenden Gegnern im Southfield erfüllen.

## Orte für deine Testkarte

Die vorhandenen Koordinaten sind Beispiele. Passe sie vor dem Test an deine
Karte an und behalte die Ortsnamen in den Spielertexten bei.

- Platziere Farmer Elin neben dem Southfield. Das Spawnzentrum in
  `encounters/farmer_rescue.yml` muss im Gebiet von `Defend_Ashwood.yml` liegen.
  Das Beispiel verwendet denselben Mittelpunkt und einen kleineren Spawnradius.
- Platziere Miner Bram an einer gut erreichbaren Mine. Sein NPC-Menü wird für
  beide Abgabequests benötigt.
- Richte North Treeline, North Road, Old Quarry Camp und Old Watchtower anhand
  der jeweiligen Questgebiete ein. Spieler brauchen erkennbare Wege oder
  Beschilderung zu diesen Orten.
- Stelle Bäume, reife Felder und Erzvorkommen bereit. Für die Erkundungsquest
  werden zwei entdeckbare Dörfer benötigt.

## Vorhandenen Testserver aktualisieren

Adventara überschreibt vorhandene Inhaltsdateien nicht. Ein neues Plugin-JAR
allein ersetzt deshalb deine bisherigen Beispielquests nicht.

Stoppe den Server und sichere deine Dateien. Übernimm anschließend die gewünschten
Beispiele aus `src/main/resources/quests/`, `campaigns/`, `dialogues/`, `encounters/`
und `npcs.yml` in den Plugin-Datenordner. Bewahre deine angepassten Koordinaten
auf und trage sie wieder ein. Entferne alte eigene Definitionen nur, wenn du sie
nicht mehr verwenden möchtest, und starte den Server anschließend neu.

Bereits gespeicherte Spielerfortschritte bleiben bestehen. Für einen vollständigen
Durchlauf ab der Questannahme bietet sich ein frischer Testspieler an.

## Kurzer Testdurchlauf

1. Prüfe, dass Standalone-Quests ohne Gespräch im Journal angenommen werden können.
2. Starte jede Kampagne und prüfe, dass beide Aufgaben angeboten werden.
3. Gib bei Bram zunächst nur einen Teil der benötigten Gegenstände ab. Prüfe den
   Fortschritt und gib den Rest später ab.
4. Nimm „Defend Ashwood“ an, lehne Elins Hilfeangebot zunächst ab und stimme
   anschließend zu. Prüfe Gegnerzahlen, Wellenwechsel und Questfortschritt.
5. Teste mit einem weiteren Durchlauf einen Encounter-Fehlschlag und den erneuten
   Versuch. Prüfe außerdem Logout und Rejoin während einer aktiven Aufgabe.
6. Prüfe Gebietsgrenzen und Belohnungsabholung im Journal.
