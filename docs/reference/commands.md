# Befehle und Rechte

`/adventara help` listet alle Befehle, die du nutzen darfst. Tab-Vervollständigung
schlägt Spieler, Quests, Skills, Fähigkeiten und Ziele vor; Groß-/Kleinschreibung
spielt bei Werten keine Rolle. Fehlt ein Argument, zeigt der Befehl seine Syntax.

## Spielerbefehle

| Befehl                                   | Zweck                                                  |
|------------------------------------------|--------------------------------------------------------|
| `/adventara` (`/adv`)                    | Hauptmenü mit Story-Banner und allen Menüs öffnen      |
| `/adventara help`                        | verfügbare Befehle anzeigen                            |
| `/adventara sidebar on\|off\|toggle`     | Story-Block der Sidebar dauerhaft an- oder ausschalten |
| `/quests`                                | Quest-Journal öffnen                                   |
| `/campaigns`                             | Kampagnenauswahl öffnen                                |
| `/skills`                                | Skillübersicht mit Fähigkeiten und Level-Straße öffnen |
| `/achievements`                          | Achievements mit Kategorie-Reitern und Statusfilter öffnen |
| `/ability <ability>`                     | eine freigeschaltete aktive Fähigkeit auslösen, z. B. `/ability tree_feller` |

Menübefehle können nur von Spielern ausgeführt werden; die Konsole erhält einen Hinweis.

Tree Feller und Super Breaker kannst du nach Freischaltung auch im Skills-Detail
mit **Shift + Linksklick** aktivieren. Cooldowns und Spielregeln gelten genauso
wie beim Befehl; das Menü zeigt die Restzeit und das Ergebnis über der Hotbar.

## Administration

Alle Admin-Befehle liegen unter `/adventara admin`. `/adventara admin` ohne
Argument listet die Befehle, für die du Rechte hast. Spieler ohne Rechte sehen den
Zweig gar nicht. Die Befehle funktionieren auch in der Konsole.

| Befehl                                                             | Zweck |
|--------------------------------------------------------------------|-------|
| `/adventara admin quest <player> <quest> <status>`                 | Queststatus eines Online-Spielers setzen (`LOCKED`, `UNLOCKED`, `ACTIVE`, `READY`, `COMPLETED`) |
| `/adventara admin skill <player>`                                  | Skillwerte eines Online-Spielers anzeigen |
| `/adventara admin skill <player> set <skill> <level>`              | Skill-Level setzen |
| `/adventara admin targets <block\|entity\|structure> [filter\|-] [page]` | Zielschlüssel für Quest-Ziele auflisten; `-` steht für „kein Filter“ |
| `/adventara admin debug off\|all\|selected`                        | Umfang des Player-Debug-Logs festlegen |
| `/adventara admin debug add\|remove <player>`                      | Spieler für den selektiven Debug-Modus verwalten |

`quest` setzt den Status direkt, ohne Voraussetzungen zu prüfen; das ist für Tests
und Support gedacht. `debug` ist ein Entwicklungswerkzeug.

## Rechte

| Recht                     | Zweck |
|---------------------------|-------|
| `adventara.admin`         | alle Admin-Befehle (enthält die folgenden Rechte) |
| `adventara.admin.quest`   | `/adventara admin quest` |
| `adventara.admin.skill`   | `/adventara admin skill` |
| `adventara.admin.targets` | `/adventara admin targets` |
| `adventara.admin.debug`   | `/adventara admin debug` |

Alle Rechte stehen standardmäßig nur Operatoren und der Konsole zu (`default: op`).
Mit einem Rechte-Plugin wie LuckPerms kannst du einzelne Befehle gezielt an Gruppen
vergeben. Vault wird dafür nicht benötigt; es bleibt nur für die Geld-Belohnung nötig.
