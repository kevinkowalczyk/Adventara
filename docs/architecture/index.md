# Technical Architecture

This section is for developers extending Adventara or learning how its internal
systems work. Pages describe the implementation and its design trade-offs.

## Feature guides

- [Domain event transport](./domain-events.md)
- [Ports and adapters conventions](./ports-and-adapters.md)
- [Definition loading](./definition-loading.md)
- [Shared cache concurrency decisions](./cache-concurrency.md)
- [Platform execution contexts](./execution-contexts.md)
- [Notification delivery](./notifications.md)
- [Player data lifecycle](./playerdata/lifecycle.md)
- [Player data readiness](./playerdata/readiness.md)
- [Blocktracker lifecycle and persistence](./blocktracker.md)
- [Menu kit, hub and navigation](./gui/menu-kit.md)

- [Campaigns](./campaign/index.md)
- [Static NPC presentation](./npc/index.md)
- [NPC dialogues](./dialogue/index.md)
- [Encounters](./encounters/index.md)
- [Exploration](./exploration/index.md)
- [Progress](./progress/index.md)
- [Quest definitions and delivery objectives](./quests/index.md)
- [Skills](./skills/index.md)
- [Quest status](./status/index.md)

Server operators and content authors should start with the
[user documentation](../getting-started/introduction.md), which explains YAML
configuration and in-game behavior in German.
