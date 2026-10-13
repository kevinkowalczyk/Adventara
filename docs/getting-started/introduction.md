# Einführung

Adventara erweitert deinen Paper-Server um Quests, Kampagnen, NPCs und ein
Skill-System. Als Serverbetreiber beschreibst du die Inhalte in YAML-Dateien;
Programmierkenntnisse sind dafür nicht erforderlich.

## Die wichtigsten Begriffe

**Quest**  
Eine Aufgabe mit einem oder mehreren Zielen, optionalen Voraussetzungen und
Belohnungen. Eine Quest kann allein stehen oder Teil einer Kampagne sein.

**Objective**  
Ein messbares Ziel innerhalb einer Quest – zum Beispiel 16 Weizen ernten,
10 Gegner besiegen oder zwei Dörfer entdecken.

**Kampagne**  
Eine zusammengehörige Questreihe. Kampagnen können Voraussetzungen,
Abschlussbedingungen und Folgekampagnen besitzen.

**NPC**  
Eine in `npcs.yml` konfigurierte Figur. Eine Quest kann verlangen, dass der
Spieler mit einem bestimmten NPC spricht.

**Skill und Ability**  
Spieler sammeln in verschiedenen Skills Erfahrung. Abhängig vom Level können
konfigurierte Fähigkeiten dadurch stärker werden.

## Empfohlener Einstieg

1. [Adventara installieren](./installation.md)
2. den [ersten Serverstart](./first-start.md) durchführen
3. [The Ember Banner einrichten](../guide/story-setup.md) und die [Story ausprobieren](../guides/bundled-quests.md)
4. eine [erste eigene Quest](../guides/first-quest.md) erstellen
5. Quests bei Bedarf zu einer [Kampagne](../guides/first-campaign.md) verbinden
6. NPCs mit eigenen [Dialogen](../dialogues/overview.md) ausstatten

::: tip Änderungen sicher ausprobieren
Lege vor größeren Änderungen eine Kopie deiner YAML-Dateien und der Datenbank
an. Starte den Server nach Änderungen neu und prüfe die Konsole auf Hinweise.
:::
