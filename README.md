# Adventara

[![Build](https://github.com/kevinkowalczyk/Adventara/actions/workflows/build.yml/badge.svg)](https://github.com/kevinkowalczyk/Adventara/actions/workflows/build.yml)
[![Dokumentation](https://github.com/kevinkowalczyk/Adventara/actions/workflows/docs.yml/badge.svg)](https://kevinkowalczyk.github.io/Adventara/)

Adventara erweitert einen Paper-Server um konfigurierbare Quests, Kampagnen,
NPCs, Skills, Fähigkeiten, Erkundungsziele und Achievements. Inhalte werden in
YAML-Dateien beschrieben und können ohne Änderungen am Java-Code angepasst
werden.

**Dokumentation:** <https://kevinkowalczyk.github.io/Adventara/>

## Funktionen

- eigenständige Quests und zusammenhängende Kampagnen
- Kampf-, Sammel-, Farming- und Erkundungsziele
- Voraussetzungen durch Quests, Skills und NPC-Interaktionen
- konfigurierbare Belohnungen, Skills und Fähigkeiten
- Quest- und Kampagnenmenüs direkt im Spiel
- persistenter Fortschritt über Logouts und Serverneustarts hinweg

## Technik

- Java 25, Paper-API, Maven
- Hexagonale Architektur (Ports und Adapter), abgesichert mit ArchUnit
- Persistenz mit jOOQ, Flyway und HikariCP; Dependency Injection mit Spring
- Tests mit JUnit 5, Mutationstests mit PIT
- Dokumentation mit VitePress

## Projekt bauen

Voraussetzung ist ein JDK 25.

```bash
mvn clean verify
```

Das Plugin liegt danach unter `target/`. Wie es auf einem Server installiert
wird, steht in der [Installationsanleitung](https://kevinkowalczyk.github.io/Adventara/getting-started/installation).

## Dokumentation lokal öffnen

Voraussetzung ist eine aktuelle Node.js-LTS-Version.

```bash
npm install
npm run docs:dev
```

VitePress zeigt anschließend die lokale Adresse an, üblicherweise
`http://localhost:5173`.

## Schnellzugriff

- [Einführung](https://kevinkowalczyk.github.io/Adventara/getting-started/introduction)
- [Installation](https://kevinkowalczyk.github.io/Adventara/getting-started/installation)
- [Erste eigene Quest](https://kevinkowalczyk.github.io/Adventara/guides/first-quest)
- [Quest-Referenz](https://kevinkowalczyk.github.io/Adventara/quests/definition)
- [Kampagnen](https://kevinkowalczyk.github.io/Adventara/campaigns/overview)
- [Technische Architektur](https://kevinkowalczyk.github.io/Adventara/architecture/)

## Lizenz

Adventara steht unter der [MIT-Lizenz](LICENSE). Für die verwendeten Bibliotheken
gelten deren eigene Lizenzen.
