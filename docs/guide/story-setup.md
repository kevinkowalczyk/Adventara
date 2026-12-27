# The Ember Banner auf deiner Welt einrichten

Die mitgelieferte Geschichte führt einen frischen Spieler vom Neuankömmling zum
Verteidiger Ashwoods. Sie enthält fünf Kampagnen, 18 Hauptquests, vier optionale
Nebenquests, fünf NPCs und fünf Wellenkämpfe. Die Texte erzählen die Geschichte;
Journal, Guidance und Sidebar erklären die Bedienung.

Das Testmodell veranschlagt etwa **127 Minuten Hauptstory** und **25 Minuten
Nebenquests**. Es verwendet vier Minuten je Sammelziel, sechs je gewöhnlichem
Kampfziel, drei je Lieferziel und 15 je Erkundungsziel. Wellenkämpfe werden einmal
mit fünf bis sechs Minuten angesetzt. Das ist eine Planung, keine gemessene
Durchlaufzeit: Wege, Ausrüstung, Schwierigkeit und die Verfügbarkeit echter
Strukturen entscheiden über die tatsächlichen zwei bis drei Stunden.

## Bestehenden Server sicher aktualisieren

**Ein neues JAR allein aktualisiert vorhandene Inhaltsdateien nicht.** Adventara
kopiert nur fehlende Dateien. Neue Quests können bereits neue NPC-IDs verlangen,
während eine alte `npcs.yml` diese Figuren noch nicht enthält. Ein gemischter
Katalog kann deshalb beim Start an der Referenzvalidierung scheitern.

1. Stoppe den Server und sichere den vollständigen Ordner `plugins/Adventara/`
   einschließlich Datenbank und eigener Inhalte.
2. Vergleiche die neuen Vorgaben aus `src/main/resources/` mit deinen Dateien.
   Übernimm **gemeinsam** `npcs.yml`, alle gebündelten Dateien unter `quests/`,
   `campaigns/`, `dialogues/`, `encounters/` und die ergänzte `achievements.yml`.
   Eigene Definitionen außerhalb dieser Dateien behalten und auf Namens-/ID-Konflikte prüfen.
3. Übertrage deine Welt und Orte in alle unten genannten Kopien. Bei einer eigenen
   NPC-Datei die fünf IDs und ihre Dialogzuordnungen zusammenführen; vorhandene
   eigene Figuren behalten.
4. Setze das neue JAR ein, starte den Server und prüfe die Konsole auf Validierungs-
   und Spawnfehler. Führe den vollständigen Ablauf mit einem frischen Testspieler durch.

Alle 13 bisherigen Quest-IDs bleiben erhalten. `the_old_farmers_request` heißt
jetzt **Hands for the Harvest** und gehört zum Prolog; `last_stand_at_dawn` bleibt
die Abschlussquest von Kapitel 2. Auch bestehende Zielschlüssel und
Achievement-IDs bleiben erhalten. Mengen, Orte, Annahmewege und einige Belohnungen
ändern sich jedoch. Bereits abgeschlossene Quests/Kampagnen und alte Freischaltungen
werden nicht zurückgesetzt oder erneut belohnt. Neue Teilquests einer historisch
abgeschlossenen Kampagne werden dadurch nicht automatisch nachgespielt.

`orphaned-quest-data.mode: KEEP` bewahrt auch Daten eigener entfernter Definitionen.
Lösche für einen Testdurchlauf nicht pauschal produktive Spielerdaten. Ein frischer
Testspieler zeigt den vorgesehenen gesamten Ablauf; alte Profile brauchen ggf.
eigenständiges Training für neue Skill-Voraussetzungen.

`default-content.enabled: false` schaltet gebündelte Quests, Kampagnen, Dialoge
und Encounter aus. Fehlende Dateien werden nicht mehr angelegt, eine unveränderte
`npcs.yml` oder `achievements.yml` wird ignoriert. Hast du sie geändert, wird sie
weiterhin geladen: Passe dann ihre Verweise an deine eigenen Inhalte an; siehe
[Mitgelieferte Inhalte](../configuration/general.md#mitgelieferte-inhalte).

## Dorfplatz und NPCs

Alle Koordinaten sind **Platzhalter** in der Welt `world`. Lege einen gut
begehbaren Dorfplatz an. Elin steht bei Feld und Ofen, Bram bei Mine und Schmiede,
Rowan am Tor, Mira bei Sägewerk/Waldweg und Odo beim Archiv.

| ID | Figur | x | y | z | Datei |
| --- | --- | ---: | ---: | ---: | --- |
| `farmer` | Farmer Elin | 95 | 64 | -340.5 | `npcs.yml` |
| `miner` | Miner Bram | 120.5 | 64 | -350.5 | `npcs.yml` |
| `captain` | Captain Rowan | 105.5 | 64 | -345.5 | `npcs.yml` |
| `sawmill` | Mira of the Sawmill | 88.5 | 64 | -335.5 | `npcs.yml` |
| `scholar` | Archivist Odo | 112.5 | 64 | -332.5 | `npcs.yml` |

Passe `world`, `x`, `y`, `z` und `yaw` an. Anders als Quest-Gebiete haben NPCs
auch eine echte Höhe: `y: 64` muss zur begehbaren Oberfläche deiner Welt passen.
Die Guidance liest diese NPC-Koordinaten direkt für ihre Wegweiser.

Die Dialoglisten gehören zur Story und sollten beim Verschieben erhalten
bleiben. `miner_intro.yml` enthält trotz seines Dateinamens Rowans Dialog
`watch_scout_briefing`; er gehört zu `captain`. Bram hat eigene Begrüßungs-,
Schmiede-, Tiefen- und Nebenquestgespräche. Alle Gespräche bieten einen Weg zu
seinem bzw. ihrem NPC-Questmenü, damit Abgaben erreichbar bleiben.

## Alle Quest-Gebiete anpassen

Alle Orte stehen in `plugins/Adventara/areas.yml`. Die Kill-Ziele und die Encounter
nennen nur die ID, also änderst du `world`, `center.x`, `center.z`, `radius` oder `name`
dort einmal.

| Gebiet | Mittelpunkt x/z | Radius | Quest-Dateien und Zielschlüssel |
| --- | --- | ---: | --- |
| Southfield Barricades (`southfield_barricades`) | 120 / -310 | 60 | `p3_shapes_beyond_the_fields.yml`: `field_hollowed`; `Defend_Ashwood.yml`: `goblin_horde`, `archer_kills` |
| Dawn Gate (`dawn_gate`) | 150 / -355 | 60 | `Last_Stand_at_Dawn.yml`: `war_chief`, `dawn_enforcers`, `war_beast` |
| North Road (`north_road`) | 145 / -405 | 48 | `c2_banner_scouts.yml`: `banner_scouts`; `Scouts_on_the_Road.yml`: `goblin_kills`, `archer_kills` |
| North Treeline (`north_treeline`) | 110 / -430 | 40 | `Creatures_at_the_Treeline.yml`: `goblin_kills`, `spider_kills` |
| Old Quarry Camp (`old_quarry_camp`) | 235 / -450 | 48 | `Storm_the_Raider_Camp.yml`: `pillager_kills`, `enforcer_kills` |
| Ruined Courtyard (`ruined_courtyard`) | 180 / -510 | 64 | `c4_morwens_end.yml`: `morwen_hollowed`, `morwen_archers`, `morwen`, `morwen_enforcers` |

Die alten Schlüssel mit `goblin`/`archer` bleiben ausschließlich zur Zuordnung
vorhandenen Fortschritts bestehen. Spieler sehen korrekte Zombie-/Skeleton-Ziele
und neue Story-Titel. Es wurden keine neuen Mob-Arten erfunden.

Ein Gebiet ist ein horizontaler Kreis; die Höhe spielt beim Zählen und beim
Wegweiser keine Rolle. Der angegebene Name erscheint im GUI. Gegner zählen nur,
wenn sie beim Tod innerhalb des passenden Gebiets und in der richtigen Welt
sind. Sammelziele haben kein solches Gebiet und keinen automatischen Zielpunkt.

Ein einfaches Layout führt vom Dorf nach Norden zum Wald und zur Straße, nach
Nordosten zum Steinbruch und weiter zum Berg/Ruinenhof. Die Southfield liegt
südöstlich beim Dorf. Nutze sichtbare Wege und Ortsschilder; stelle ausreichend
natürliche Bäume, reife Felder, Kohle-/Eisenerz und später Deepslate bereit.

## Wellenkämpfe und freie Flächen

| Datei / ID | Mittelpunkt x/z | Spawnradius | Wellen | Timeout |
| --- | --- | ---: | --- | ---: |
| `farmer_rescue.yml` / `farmer_rescue` | 120 / -310 | 18 | 8 Zombies → 4 Skeletons | 300 s |
| `banner_scouts.yml` / `banner_scouts` | 145 / -405 | 18 | 4 Pillagers | 240 s |
| `last_stand.yml` / `last_stand` | 150 / -355 | 22 | 6 Pillagers → 3 Vindicators + 4 Pillagers → 1 Ravager | 360 s |
| `raider_camp.yml` / `raider_camp` | 235 / -450 | 20 | 5 Pillagers → 3 Vindicators + 3 Pillagers | 360 s |
| `morwens_end.yml` / `morwens_end` | 180 / -510 | 22 | 8 Zombies → 6 Skeletons → 1 Evoker + 2 Vindicators | 420 s |

Die Pausen zwischen Wellen betragen fünf Sekunden. Das NPC-Gespräch startet
jeweils erst, wenn die zugehörige Quest aktiv ist. Nach einem Fehlschlag ist ein
neuer Versuch möglich. Auch nach Encounter-Erfolg gibt es eine Wiederholung,
solange die Quest noch aktiv ist, etwa wenn Gegner außerhalb ihres Gebiets
starben oder ein älterer Spielstand noch Ziele offen hat. Bei `READY`/`COMPLETED`
ist der Start ausgeblendet. Ein gleichzeitiger zweiter Versuch wird vom
Encounter-System abgewiesen.

Spawnwelt und Mittelpunkt kommen aus demselben Eintrag wie das Quest-Gebiet; nur der
Spawnradius steht in der Encounter-Datei. Er sollte nicht größer als der Radius des
Gebiets sein. Lasse genug Reserve,
damit Gegner beim Kampf nicht sofort aus dem Zählgebiet laufen. Kämpfe dort und
nicht auf dem Weg zurück zum NPC.

**Ravager und Evoker brauchen Platz.** Für Dawn Gate und Ruined Courtyard empfiehlt
sich zum Testen eine flache, freie Fläche von mindestens 70 × 70 Blöcken mit vier
Blöcken freier Höhe. Vermeide enge Türen, tiefe Gruben, Lava und Wasser. Evoker
können zusätzlich Vex beschwören; die Vorlage zählt Morwen und ihre beiden
konfigurierten Vindicator-Begleiter als Questziele. Sorge für angemessene
Ausrüstung, Nahrung und eine sichere Anreise vor Beginn des Timers.

Encounter-Spawns verwenden die **Oberfläche** des zufällig gewählten x/z-Punkts;
`spawn` unterstützt keinen Y-Wert oder unterirdischen Spawnmodus. Setze Morwens
Arena deshalb in einen offenen Ruinenhof. Die Ancient City wird separat unter
dem Berg erkundet. Die Texte verbinden beide Orte erzählerisch.

## Echte Erkundungsziele bereitstellen

`routes_for_the_watch` verlangt zwei verschiedene **VILLAGE**-Strukturen;
`c4_the_ancient_city` verlangt eine **ANCIENT_CITY**. Es zählen tatsächliche,
vom Worldgen erfasste Strukturen. Die Entdeckung muss erfolgen, während die
Quest aktiv ist. Bereits gespeicherte Entdeckungen erzeugen beim Wiederbesuch
kein neues Ereignis und füllen nachträglich angenommene Quests nicht auf. Plane
deshalb zwei noch unentdeckte Nachbardörfer und eine noch unentdeckte Ancient
City; bestehende Spieler benötigen ggf. andere Strukturen. Nachgebaute Häuser oder ein dekoratives
Ruinengebäude ersetzen diese Strukturinformationen nicht.

Suche vor dem Test geeignete Strukturen mit der Vanilla-Struktursuche und passe
das Dorf-/Wegenetz daran an. Plane die beiden Nachbardörfer und einen zugänglichen
Weg in die Ancient City so, dass Erkundung statt langer Zufallssuche möglich ist.
Odo und sichtbare Ortshinweise können den Einstieg in die Tiefe markieren.
Erkundungsziele besitzen keinen konfigurierten Orts-Wegweiser; die Vorlage
erfindet dafür keine nicht unterstützten `area`-Verweise.

Stelle außerdem Leder und Zuckerrohr bzw. drei normale Books für das Archiv
bereit. Pflanzen und Erzvorkommen müssen zur bestehenden Erfassungslogik passen:
reife Kulturen ernten und natürliche, nicht bloß für Zähler platzierte Blöcke abbauen.

## Reihenfolge und Annahme

| Kampagne | Quests in Pfadreihenfolge |
| --- | --- |
| `prologue_arrival` | `the_old_farmers_request` → `p2_firewood_for_elin` → `p3_shapes_beyond_the_fields` |
| `ashwood_alarm` | `timber_for_the_barricades` → `c1_stones_for_the_wall` → `defend_ashwood` |
| `broken_banner` | `rebuild_the_arsenal` → `c2_fuel_for_the_forge` → `c2_banner_scouts` → `last_stand_at_dawn` |
| `roads_beyond` | `scouts_on_the_road` → `routes_for_the_watch` → `creatures_at_the_treeline` → `storm_the_raider_camp` |
| `hollow_below` | `c4_whispers_in_the_archive` → `c4_deep_ore` → `c4_the_ancient_city` → `c4_morwens_end` |

Jede Kampagne nach dem Prolog verlangt den Abschluss der vorigen. `READY` genügt
noch nicht: Belohnungen abholen setzt den Abschluss und macht die nächste
Aufgabe/Kampagne verfügbar. Starte und verfolge den Prolog über `/campaigns`.
Die Sidebar zeigt aktive Storyquests automatisch; `/adventara` und **Next steps**
im Journal öffnen die dazugehörigen nächsten Schritte.

Dialog-Annahme: Hands for the Harvest bei Elin, Banner Scouts und Storm the
Raider Camp bei Rowan, Whispers in the Archive bei Odo, Morwen's End bei Rowan.
Andere NPC-Einstiege werden im NPC-Menü mit einem Shift-Linksklick gleichzeitig
freigeschaltet und angenommen. Journalangebote lassen sich dort annehmen; die
Guidance zeigt jeweils den passenden Weg. Diese Bedienhinweise stehen in der
Doku und im GUI, nicht im Storytext.

Vier optionale Jobs bleiben ohne Kampagne: Mira bietet `a_lumberjacks_day`,
danach folgt die Lieferung `supplies_for_the_watch` an Rowan. Bram bietet
`miners_materials` unabhängig davon und anschließend `the_miners_spare_tools`.
Die Hauptstory verlangt keinen dieser Jobs.

Deep Ore verlangt Mining 3 statt des ursprünglichen Planwerts 5. Pflicht-Erzabbau
und die Storybelohnungen (u. a. 70 Mining XP für Rebuild the Arsenal) erreichen
bei der mitgelieferten XP-Kurve Mining 3, für Mining 5 müsste man grinden; ein
Test prüft das. Eigene
XP-Kurven und Ability-Multiplikatoren können diese Balance verändern.

## Story-Achievements und unterstützte Felder

Ashwood Defender, Banner Breaker, Pathfinder und Light in the Hollow folgen den
Kapitelabschlüssen. A Place at the Table zeichnet den Prolog aus; Saga of Ashwood
verlangt alle fünf eigenen Kampagnen-Erfolge. Helping Hands verlangt alle vier
Nebenquest-Erfolge. Die bisherigen Achievements bleiben erhalten.

Achievement-Ziellisten werden derzeit nicht unterstützt. Die Vorlage nutzt
stattdessen vier einzelne `QUEST_COMPLETED`-Erfolge als Voraussetzungen für
Helping Hands und eine Anzahlbedingung. Saga kombiniert ebenfalls eine Anzahl
mit den fünf spezifischen Kampagnen-Erfolgen. Dadurch ersetzen fremde Quests
oder Kampagnen keinen fehlenden eigenen Storyabschluss.

Kill-Ziele sind an Mob-Art und Gebiet gebunden, nicht an eine Encounter-ID.
Gleiche passende Gegner im Gebiet können ebenfalls zählen. Die Dialoge sichern
die Annahme und Wiederholung; es wurde kein neues Encounter-Objective erfunden.

## Durchlauf prüfen

Teste zuerst mit einem frischen Spieler und vollständiger, aktueller Vorlage.
Prüfe an jedem Übergang die nächste Guidance, Dialog-Annahme, Liefer-Teilabgaben,
Encounter-Wiederholung, Gebietsgrenzen und die neuen Achievements. Protokolliere
reale Spielzeit, Ressourcenknappheit und Reisen; passe danach Orte und Balance
für deine Welt an. Wiederhole auf Folia, wenn du es einsetzt, und kontrolliere
Region-/Ownership-Fehler. Automatisierte Definitionstests ersetzen diese
Serverprüfung nicht.

Siehe auch [mitgelieferte Quests testen](../guides/bundled-quests.md),
[Quest-Gebiete](../quests/objectives.md), [Encounter-Dateien](../encounters/definition.md)
und [Achievements](../achievements/overview.md).
