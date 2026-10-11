# Campaign System

The campaign system groups quest definitions into story lines and stores each player's campaign state. It controls campaign activation, completion, availability, and the separately persisted selection used by player-facing views.

Campaigns organize quests; they do not replace the quest lifecycle. Quest status, objective progress, rewards, and requirements remain owned by their respective subsystems.

## Responsibilities

The campaign package owns:

- YAML campaign definitions and lookup indexes;
- per-player campaign statuses;
- campaign activation, selection, completion, and unlocking rules;
- the distinction between campaign quests and standalone quests;
- the player's single tracked campaign;
- the campaign inventory and its immutable view model;
- integration with the shared player-data lifecycle.

It does not own:

- quest definitions or quest status transitions;
- objective progress;
- deciding whether an individual quest requirement is met;
- reward delivery;
- generic player-data scheduling.

## Package map

```text
campaign/
├── application/
│   ├── model/       Immutable campaign-guidance results
│   ├── port/        Cached player-state capability and incoming guidance query
│   └── service/     Read-only guidance coordination
├── domain/
│   ├── model/       Static campaign definitions
│   ├── parser/      SnakeYAML mapping
│   └── loader/      Deterministic file loading
├── infrastructure/
│   ├── service/     Status, scope, and read projections
│   ├── cache/       Runtime player state
│   ├── database/    jOOQ persistence
│   ├── events/      Campaign domain events
│   └── listener/    EventBus integration
└── bukkit/
    ├── command/     Menu command
    └── menu/        Inventory controller, renderer, and listeners
```

## State model

```text
LOCKED ── requirements met ──► AVAILABLE
                                  │
                                  │ player starts campaign
                                  ▼
                             IN_PROGRESS
                                  │
                                  │ configured final quest completes
                                  ▼
                              COMPLETED
```

Transitions are forward-only. Multiple campaigns may be `IN_PROGRESS` at the same time. Exactly zero or one of them may additionally be tracked.

```text
Campaign status:  gameplay eligibility and story state
Tracked campaign: presentation focus only
```

Changing the tracked campaign does not pause another campaign, alter quest states, or prevent progress in other in-progress campaigns.

## Main flow

```text
campaign YAML
     │
     ▼
immutable repository indexes
     │
player login ──► load status + tracked selection
     │
     ├─ initialize newly added campaigns as LOCKED
     └─ evaluate locked campaign requirements
                         │
menu click ──────────────┤
                         ▼
               CampaignLifecycleService
                  │              │
                  ▼              ▼
          update cached state   publish events
                  │
                  ▼
        shared PlayerData persistence
```

## Design summary

Definitions and player state are deliberately separate. A campaign YAML file is shared immutable content, whereas status and tracking are player-owned mutable data. This keeps configuration reload concerns out of runtime state and avoids duplicating full definitions per player.

Campaign quest membership is indexed once at startup. Reads can therefore answer campaign-to-quests, quest-to-campaign, and standalone-quest queries without repeatedly scanning all definitions.

## Documentation map

- [Definitions and repository indexes](definitions.md)
- [Lifecycle, tracking, and quest scopes](lifecycle.md)
- [Campaign guidance queries](guidance.md)
- [Transition notifications](transition-notifications.md)
- [Events and subsystem integration](events.md)
- [Persistence and concurrency](persistence.md)
- [Minecraft menu integration](minecraft-integration.md)
