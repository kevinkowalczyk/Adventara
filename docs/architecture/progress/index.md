# Quest Progress

The progress subsystem tracks the objective counters of active quests. It converts normalized gameplay events into progress updates, emits lifecycle and presentation events, and participates in the shared player-data persistence lifecycle.

It deliberately does not decide which quests are available, active, visible, or completable. Those decisions belong to quest lifecycle, campaign scope, and presentation components.

## Responsibilities

The subsystem owns:

- one `QuestProgress` tracker per active quest, held by the player's `QuestLog` next to the statuses;
- one counter and one notification milestone per objective key;
- matching source keys, captured block tags and structure types to quest objectives;
- progress, milestone, and ready events;
- creating progress on activation and dropping it on readiness, both inside the `QuestLog`;
- loading, snapshotting and saving progress data with the statuses.

It does not own:

- quest definitions or validation;
- quest status transitions;
- campaign membership or the tracked campaign;
- rewards;
- raw Bukkit event interpretation;
- menu or sidebar layout.

## Package map

```text
progress/
├── model/          Mutable runtime tracker and immutable persistence snapshot
├── milestone/      Milestone policy and milestone values
├── service/        Progress use cases and event publication
├── database/       jOOQ-backed durable storage (persistence adapter: quest log package)
├── listener/       EventBus adapters for gameplay and exploration events
└── mapper/         Exploration structure-to-target translation
```

The incoming classification and independent XP coordination are described in
[target resolution](target-resolution.md).

## End-to-end flow

```text
Bukkit listener / exploration service
             │
             ▼
     normalized domain event
             │
             ▼
   progress EventBus listener
             │
             ▼
 QuestProgressRecorder (QuestProgressService)
       │          │          │
       │          │          └─ QuestReadyEvent ──► notification UI
       │          └─ milestone event ─────────────► notification UI
       └─ progress event ─────────────────────────► sidebar UI
             │
             ▼
       QuestLog marked dirty (QuestLogRepository.changed)
             │
             ▼
 shared PlayerData autosave/logout pipeline
```

The `QuestLog` decides which trackers take part: only active quests have one. A tracker is created when a quest is activated and removed when the quest becomes ready. The service asks the log, so the log's active quests are the runtime boundary for progress.

## Important design decisions

### Cache-first gameplay updates

Gameplay increments do not write to the database. They mutate the in-memory tracker and mark the player's aggregate `PlayerData` dirty.

**Why:** block, combat, and movement events can be frequent. Keeping database access out of this path protects the server tick.

**Trade-off:** progress since the last successful save can be lost after an abrupt process failure. Autosave and logout persistence reduce, but cannot eliminate, that window.

### Stable keys at subsystem boundaries

The runtime and events use `QuestId` and `ObjectiveKey`. The DAO resolves quest ids to numeric database identifiers and stores the objective key as text (`ObjectiveKey.value()` when writing, `ObjectiveKey.of` when reading).

**Why:** YAML definitions and user-facing integrations remain independent of database-generated IDs, while relational storage keeps compact foreign keys.

**Trade-off:** definition synchronization must run before progress is persisted, and renamed objective keys are data migrations rather than cosmetic edits.

### Synchronous domain-event reactions

greenrobot `EventBus` invokes subscribers on the posting thread. The log records a progress update and any readiness in the same call, and the events are published right after, so a quest can be ready before the original call returns.

**Why:** the transition is deterministic and ordering is simple.

**Trade-off:** subscribers must be fast and thread-aware; publishing an event from an asynchronous source also runs its subscribers asynchronously.

## Documentation map

- [Backend and domain model](backend.md)
- [Event contracts and lifecycle flow](events.md)
- [Persistence and player-data lifecycle](persistence.md)
- [Concurrency and consistency](concurrency.md)
- [Menus, sidebar, and notifications](presentation.md)
