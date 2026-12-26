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
│   ├── model/          Immutable guidance results
│   ├── port/           Outbound: CampaignLogRepository, CampaignStatusRepository
│   │   └── inbound/    State reader, quest scopes, lifecycle, initializer, guidance
│   └── service/        Implementations of the inbound ports (e.g. CampaignLifecycleService), guidance presenter
├── domain/
│   ├── model/          Static campaign definitions
│   ├── events/         Campaign domain events
│   ├── service/        CampaignRequirementEvaluator (pure requirement rule)
│   ├── log/            Per-player CampaignLog: statuses, tracking and lifecycle rules
│   └── CampaignRepository, CampaignStatus
├── infrastructure/
│   ├── log/cache/      Live CampaignLog per player (implements CampaignLogRepository)
│   ├── log/persistence/ Load, save and unload of the log (PlayerDataPart)
│   ├── database/       jOOQ persistence (implements CampaignStatusRepository)
│   ├── definition/     Config beans, loader, parser, validator and mapper for campaign YAML
│   ├── repository/     Validated campaign catalogue with its lookup indexes
│   └── listener/       EventBus adapter delegating to the lifecycle
└── bukkit/
    ├── command/        Menu command
    └── menu/           Shared-kit overview, story detail, card models and UI adapters
```

## Ports and adapters

The campaign feature follows the [ports and adapters conventions](../ports-and-adapters.md).

| Inbound port | Purpose | Main callers |
| --- | --- | --- |
| `PlayerCampaignStateReader` | read-only status, status snapshots and tracked campaign | guidance, menu, achievements, quest scope |
| `PlayerQuestScopeQuery` | visible and playable quest sets | quest/NPC menus, NPC offers, quest playability adapter |
| `CampaignInteractionUseCase` | start an available or track an in-progress campaign | menu controller |
| `CampaignUntrackingUseCase` | clear matching story selection | story menu |
| `CampaignCompletionUseCase` | complete the campaign of a completed final quest | `CampaignListener` (`QuestCompletedEvent`) |
| `CampaignUnlockUseCase` | make campaigns with met requirements available | `CampaignPlayerLoadParticipantAdapter` |
| `CampaignStatusInitializer` | `LOCKED` rows for newly configured campaigns | `CampaignPlayerLoadParticipantAdapter` |
| `CampaignPathQuery` | ordered quest path and statuses | story details |
| `CampaignOverviewQuery` | card data and named requirements | campaign overview |
| `NpcQuestOfferQuery` | actionable default-quest offers of an NPC in the player's scope | guidance |
| `CampaignGuidanceQuery` | next steps of the tracked campaign | campaign and quest menus, notifications |

| Outbound port | Adapter |
| --- | --- |
| `CampaignLogRepository` | `CampaignLogCache` (one live `CampaignLog` per player; bulk snapshot, load and unload stay on the cache) |
| `CampaignStatusRepository` | `CampaignDao` (initial `LOCKED` rows) |

`CampaignRepository` remains the domain contract for definitions, implemented by
the YAML repository. Player load, save, unload and shutdown still use
`CampaignLogPersistenceService`; this is the documented infrastructure boundary until
`playerdata` is migrated. `CampaignBoundaryRulesTest` and
`FeatureBoundaryRulesTest` enforce these boundaries.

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
menu click ──► CampaignInteractionUseCase
                         ▼
               CampaignLifecycleService (application)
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
