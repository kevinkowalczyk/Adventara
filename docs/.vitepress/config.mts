import { defineConfig } from 'vitepress'

export default defineConfig({
  base: process.env.DOCS_BASE ?? '/',
  lang: 'de-DE',
  title: 'Adventara',
  description: 'Dokumentation für das Adventara Minecraft-Plugin',
  cleanUrls: true,
  lastUpdated: true,
  markdown: { lineNumbers: true },
  themeConfig: {
    siteTitle: 'Adventara',
    search: { provider: 'local' },
    nav: [
      { text: 'Anleitung', link: '/getting-started/introduction' },
      { text: 'Referenz', link: '/quests/overview' },
      { text: 'Architektur', link: '/architecture/' }
    ],
    sidebar: [
      {
        text: 'Erste Schritte',
        items: [
          { text: 'Einführung', link: '/getting-started/introduction' },
          { text: 'Installation', link: '/getting-started/installation' },
          { text: 'Erster Serverstart', link: '/getting-started/first-start' },
          { text: 'Dateien und Ordner', link: '/getting-started/directory-structure' }
        ]
      },
      {
        text: 'Anleitungen',
        items: [
          { text: 'Erste Quest', link: '/guides/first-quest' },
          { text: 'The Ember Banner spielen', link: '/guides/bundled-quests' },
          { text: 'Story auf deiner Welt einrichten', link: '/guide/story-setup' },
          { text: 'Erste Kampagne', link: '/guides/first-campaign' },
          { text: 'Quest mit NPC', link: '/guides/npc-quest' },
          { text: 'Quest mit Teilabgabe', link: '/guides/delivery-quest' },
          { text: 'Einen Hof verteidigen', link: '/guides/first-encounter' }
        ]
      },
      {
        text: 'Quests',
        collapsed: false,
        items: [
          { text: 'Überblick', link: '/quests/overview' },
          { text: 'Quest-Datei', link: '/quests/definition' },
          { text: 'Objectives und Ziele', link: '/quests/objectives' },
          { text: 'Voraussetzungen', link: '/quests/requirements' },
          { text: 'Belohnungen', link: '/quests/rewards' },
          { text: 'Gebiete', link: '/quests/areas' }
        ]
      },
      {
        text: 'Kampagnen und NPCs',
        items: [
          { text: 'Kampagnen', link: '/campaigns/overview' },
          { text: 'Kampagnen-Datei', link: '/campaigns/definition' },
          { text: 'NPCs', link: '/npcs/overview' },
          { text: 'Dialoge für NPCs', link: '/dialogues/overview' }
        ]
      },
      {
        text: 'Encounters',
        items: [
          { text: 'Überblick', link: '/encounters/overview' },
          { text: 'Encounter-Datei', link: '/encounters/definition' }
        ]
      },
      {
        text: 'Achievements',
        items: [
          { text: 'Überblick', link: '/achievements/overview' },
          { text: 'Achievement-Datei', link: '/achievements/definition' },
          { text: 'Bedingungstypen', link: '/achievements/requirements' },
          { text: 'Zulässige Targets', link: '/achievements/targets' }
        ]
      },
      {
        text: 'Konfiguration',
        items: [
          { text: 'Überblick', link: '/configuration/overview' },
          { text: 'Allgemeine Einstellungen', link: '/configuration/general' },
          { text: 'Skills und Fähigkeiten', link: '/configuration/skills' },
          { text: 'Benachrichtigungen', link: '/configuration/messages' }
        ]
      },
      {
        text: 'Referenz',
        items: [
          { text: 'Quest-Typen und Ziele', link: '/reference/quest-targets' },
          { text: 'Befehle und Rechte', link: '/reference/commands' },
          { text: 'Fehlerbehebung', link: '/troubleshooting/' }
        ]
      },
      {
        text: 'Für Entwickler',
        collapsed: true,
        items: [
          { text: 'Architektur', link: '/architecture/' },
          { text: 'Ports and adapters', link: '/architecture/ports-and-adapters' },
          { text: 'Domain events', link: '/architecture/domain-events' },
          { text: 'Definition loading', link: '/architecture/definition-loading' },
          { text: 'Testing', link: '/testing' },
          { text: 'Campaign', link: '/architecture/campaign/' },
          { text: 'Dialogues', link: '/architecture/dialogue/' },
          { text: 'Exploration', link: '/architecture/exploration/' },
          { text: 'Quest definitions and delivery', link: '/architecture/quests/' },
          { text: 'Reward delivery', link: '/architecture/rewards/' },
          { text: 'Progress', link: '/architecture/progress/' },
          { text: 'Skills', link: '/architecture/skills/' },
          { text: 'Static NPC presentation', link: '/architecture/npc/' },
          { text: 'Status', link: '/architecture/status/' }
        ]
      }
    ],
    outline: { level: [2, 3], label: 'Auf dieser Seite' },
    docFooter: { prev: 'Vorherige Seite', next: 'Nächste Seite' },
    lastUpdated: { text: 'Zuletzt aktualisiert' },
    returnToTopLabel: 'Nach oben',
    sidebarMenuLabel: 'Menü',
    darkModeSwitchLabel: 'Darstellung',
    lightModeSwitchTitle: 'Helles Design',
    darkModeSwitchTitle: 'Dunkles Design'
  }
})
