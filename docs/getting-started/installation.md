# Installation

## Voraussetzungen

- ein Paper-Server mit der in `plugin.yml` angegebenen API-Version `26.2`
- Java 25
- das Plugin Vault und ein dazu passender Economy-Anbieter
- ein Permission-Plugin wie LuckPerms, wenn Administrations- und Debug-Befehle
  verwendet werden sollen
- Schreibzugriff auf den Plugin-Datenordner

Vault ist eine verpflichtende Abhängigkeit von Adventara. Fehlt Vault, lädt
Paper das Plugin nicht.

Für die Rechteverwaltung wird ein Permission-Plugin wie LuckPerms empfohlen.
Die in `plugin.yml` deklarierten Administrations- und Debug-Rechte sind
standardmäßig deaktiviert (`default: false`) und müssen über das
Permission-Plugin gezielt an die entsprechenden Gruppen oder Spieler vergeben
werden.

## Plugin installieren

1. Baue Adventara mit `mvn clean package` im Projektordner oder verwende
   eine bereits bereitgestellte JAR-Datei.
2. Kopiere die JAR in den Ordner `plugins` deines Paper-Servers.
3. Installiere Vault und einen kompatiblen Economy-Anbieter.
4. Starte den Server.
5. Prüfe die Konsole auf Fehlermeldungen.

::: warning Kein `/reload`
Adventara lädt die Spielerdaten, während sich ein Spieler anmeldet. Wird das
Plugin bei laufendem Server neu geladen (`/reload`, PlugMan), hat kein
eingeloggter Spieler Daten. Adventara wirft diese Spieler deshalb mit der Bitte
um einen Reconnect vom Server. Starte den Server stattdessen neu.
:::

Beim ersten Start erstellt Adventara seinen Datenordner und kopiert die
benötigten Standarddateien. Die genaue Struktur wird auf der Seite
[Dateien und Ordner](./directory-structure.md) beschrieben.

## Dokumentation lokal starten

Für die Dokumentation benötigst du zusätzlich eine aktuelle Node.js-LTS-Version:

```bash
npm install
npm run docs:dev
```

Damit startest du nur die Dokumentationswebsite; ein Minecraft-Server ist dafür
nicht erforderlich.
