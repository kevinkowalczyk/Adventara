# Befehle und Rechte

## Spielerbefehle

| Befehl | Zweck |
| --- | --- |
| `/quests` | Questmenü öffnen |
| `/campaigns` | Kampagnenauswahl öffnen |
| `/skills` | Skillmenü öffnen |
| `/achievements` | Achievement-Menü öffnen |
| `/ability activate <abilityType>` | eine aktive Fähigkeit auslösen |
| `/targets <targetType>` | zugeordnete Minecraft-Ziele eines Target-Typs anzeigen |

Menübefehle können nur von Spielern ausgeführt werden.

## Administration und Entwicklung

| Befehl | Zweck |
| --- | --- |
| `/skill <player>` | Skillwerte eines Online-Spielers anzeigen |
| `/skill <player> <skillType> <level>` | Skill-Level ändern |
| `/playerdebug OFF\|ALL\|SELECTED` | Umfang des Player-Debug-Logs festlegen |
| `/playerdebug add\|remove <player>` | Spieler für den selektiven Debug-Modus verwalten |
| `/npc create <name>` | einfachen Villager-NPC an der Spielerposition erzeugen |
| `/questsStatus <quest> <status>` | Queststatus zu Testzwecken setzen |

Die letzten beiden Befehle sind in ihrem aktuellen Stand vor allem
Entwicklungswerkzeuge und sollten auf einem öffentlichen Server nicht frei
zugänglich sein.

## Deklarierte Rechte

| Recht | Zweck |
| --- | --- |
| `myplugin.debug.set` | Debug-Modus verändern |
| `myplugin.skill.get` | Skillwerte lesen |
| `myplugin.skill.set` | Skill-Level setzen |

Die Permission-Namen verwenden derzeit noch den technischen Präfix `myplugin`.
Vault und ein Permission-Anbieter müssen verfügbar sein, damit die geprüften
Administrationsbefehle freigegeben werden können.
