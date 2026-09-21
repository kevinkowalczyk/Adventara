# Installation

## Voraussetzungen

- ein Paper-Server mit der in `plugin.yml` angegebenen API-Version `26.2`
- Java 25
- das Plugin Vault und ein dazu passender Economy-Anbieter
- Schreibzugriff auf den Plugin-Datenordner

Adventara deklariert Vault als verpflichtende Abhängigkeit. Fehlt Vault, lädt
Paper das Plugin nicht.

## Plugin installieren

1. Baue Adventara mit `mvn clean package` im Ordner `QuestPlugin` oder verwende
   eine bereitgestellte JAR-Datei.
2. Kopiere die JAR in den Ordner `plugins` deines Paper-Servers.
3. Installiere Vault und einen kompatiblen Economy-Anbieter.
4. Starte den Server.
5. Prüfe die Konsole auf Fehlermeldungen.

Beim ersten Start erstellt Adventara seinen Datenordner und kopiert die
benötigten Standarddateien. Die genaue Struktur beschreibt die Seite
[Dateien und Ordner](./directory-structure.md).

## Dokumentation lokal starten

Für die Dokumentation wird zusätzlich eine aktuelle Node.js-LTS-Version
benötigt:

```bash
cd QuestPlugin
npm install
npm run docs:dev
```

Dieser Vorgang startet nur die Dokumentationswebsite. Ein Minecraft-Server ist
dazu nicht erforderlich.
