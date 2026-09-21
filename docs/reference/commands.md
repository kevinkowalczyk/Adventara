# Befehle und Rechte

## Spielerbefehle

| Befehl                            | Zweck                                                  |
|-----------------------------------|--------------------------------------------------------|
| `/quests`                         | Questmenü öffnen                                       |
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
| `/npc create <name>`                  | einfachen Villager-NPC an der Spielerposition erzeugen |

Die Befehle `/playerdebug` und `/npc create` sind derzeit vor allem
Entwicklungswerkzeuge und sollten auf einem öffentlichen Server nicht frei
zugänglich sein.

## Deklarierte Rechte

| Recht                 | Zweck |
|-----------------------| --- |
| `adventara.debug.set` | Debug-Modus verändern |
| `adventara.skill.get`  | Skillwerte lesen |
| `adventara.skill.set`  | Skill-Level setzen |
| `adventara.npc.create` | NPCs mit `/npc create` erzeugen |

Vault und ein Permission-Anbieter müssen verfügbar sein, damit die
entsprechenden Administrationsbefehle freigegeben werden können. Ein Plugin wie
LuckPerms wird dafür empfohlen: Die in `plugin.yml` deklarierten Rechte sind
standardmäßig deaktiviert (`default: false`) und müssen gezielt an die
entsprechenden Gruppen oder Spieler vergeben werden.
