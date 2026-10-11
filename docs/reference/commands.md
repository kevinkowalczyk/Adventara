# Befehle und Rechte

## Spielerbefehle

| Befehl                            | Zweck                                                  |
|-----------------------------------|--------------------------------------------------------|
| `/adventara` (`/menu`, `/journal`) | Hauptmenü mit Story-Banner und allen Menüs öffnen      |
| `/adventara sidebar on\|off`     | Story-Block der Sidebar dauerhaft an- oder ausschalten |
| `/quests`                         | Quest-Journal öffnen                                   |
| `/campaigns`                      | Kampagnenauswahl öffnen                                |
| `/skills`                         | Skillmenü öffnen                                       |
| `/achievements`                   | Achievement-Menü öffnen                                |
| `/ability activate <abilityType>` | eine aktive Fähigkeit auslösen                         |
| `/targets <targetType>`           | zugeordnete Minecraft-Ziele eines Target-Typs anzeigen |

Menübefehle können nur von Spielern ausgeführt werden, nicht von der Konsole.

## Administration und Entwicklung

| Befehl                                | Zweck                                                  |
|---------------------------------------|--------------------------------------------------------|
| `/skill <player>`                     | Skillwerte eines Online-Spielers anzeigen              |
| `/skill <player> <skillType> <level>` | Skill-Level ändern                                     |
| `/playerdebug OFF\|ALL\|SELECTED`     | Umfang des Player-Debug-Logs festlegen                 |
| `/playerdebug add\|remove <player>`   | Spieler für den selektiven Debug-Modus verwalten       |

Der Befehl `/playerdebug` ist vor allem ein Entwicklungswerkzeug und sollte auf
einem öffentlichen Server nicht frei zugänglich sein.

## Deklarierte Rechte

| Recht                 | Zweck |
|-----------------------| --- |
| `adventara.debug.set` | Debug-Modus verändern |
| `adventara.skill.get`  | Skillwerte lesen |
| `adventara.skill.set`  | Skill-Level setzen |

Vault und ein Permission-Anbieter müssen verfügbar sein, damit die
entsprechenden Administrationsbefehle freigegeben werden können. Ein Plugin wie
LuckPerms wird dafür empfohlen: Die in `plugin.yml` deklarierten Rechte sind
standardmäßig deaktiviert (`default: false`) und müssen gezielt an die
entsprechenden Gruppen oder Spieler vergeben werden.
