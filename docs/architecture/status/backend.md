# Service, Cache, and Lifecycle Boundary

> Part of the [Quest Status documentation](index.md).

## `QuestStatus`

The enum represents five player-specific states:

| Status      | Meaning                                                          |
|-------------|------------------------------------------------------------------|
| `LOCKED`    | Requirements or campaign eligibility have not unlocked the quest |
| `UNLOCKED`  | The quest may be accepted                                        |
| `ACTIVE`    | Objective progress is being tracked                              |
| `READY`     | Objectives are complete and the quest may be turned in           |
| `COMPLETED` | The lifecycle has completed the quest                            |

Status is distinct from progress. An active quest owns a progress tracker; a ready or completed quest does not need live objective state.

## Ports

Status access is split by caller role. All ports live in `quest.application.port.outbound`
(outbound) and `quest.application.port.inbound` (inbound).

| Port | Direction | Callers |
| --- | --- | --- |
| `QuestStatusQuery` | inbound, read-only | achievements, campaign, dialogue, delivery, notifications, quest and NPC menus |
| `QuestStatusInitializer` | inbound | `PlayerDataLoader` |
| `QuestStatusAdministration` | inbound | `QuestStatusCommand` |
| `QuestLogRepository` | outbound | implemented by `QuestStatusCache` |
| `QuestStatusRepository` | outbound | implemented by `QuestStatusDao` |

Only the lifecycle use cases, the initializer and the administration port write
statuses. Other features can no longer reach a write method.

### Reads

`QuestStatusQueryService` answers from the cached logs (`QuestLogRepository.find`, which never registers a player):

- `statusOf` returns `Optional.empty()` for unknown quests or players that are not loaded;
- `keysWithStatus` filters one player's cached map and returns quest keys;
- `allFor` returns an immutable `PlayerQuestStatuses` snapshot for rendering a whole menu;
- `isActive` checks a single quest.

### Updates

Every observable change goes through a `QuestLog` method. A successful transition
updates the status and records its events:

| Method | Transition | Recorded events, in order |
| --- | --- | --- |
| `unlock` | `LOCKED -> UNLOCKED` | `QuestStatusUpdatedEvent`, `QuestUnlockedEvent` |
| `activate` | `UNLOCKED -> ACTIVE` | `QuestStatusUpdatedEvent`, `QuestActivatedEvent` |
| `markReady` | `ACTIVE -> READY` | `QuestStatusUpdatedEvent` |
| `complete` | `READY -> COMPLETED` | `QuestStatusUpdatedEvent`, `QuestCompletedEvent` |

A method returns `false` for an unknown quest or a status other than the one it moves
from, and then nothing changes and nothing is recorded. The caller then calls
`QuestLogRepository.changed`, which marks the player dirty, and publishes the pulled
events before any side effect that must follow them. `QuestLifecycleService` starts
tracking between the status update and the activation event, and stops it after the
ready update, so listeners see the same order as before.

### Missing quest initialization

`QuestStatusInitializer.initializeMissing` compares the cached keys with the
playable catalogue, inserts `LOCKED` rows through `QuestStatusRepository.insertInitial`
and then calls `QuestLog.addMissing` on the live log. It blocks on database I/O and is
called by `PlayerDataLoader` on the shared database worker after the cached statuses were
applied. `addMissing` records no events; unlocking follows through the unlock use case.

### Administrative overrides

`QuestStatusAdministration.forceStatus` calls `QuestLog.overrideStatus` for a known quest.
It deliberately bypasses the lifecycle: no progress tracker is created or removed and no
activation or completion events are published. It records and publishes only
`QuestStatusUpdatedEvent`, even when the status does not change. Unknown quest keys are
rejected.

## `QuestStatusCache`

The cache implements `QuestLogRepository` and holds one live `QuestLog` per loaded player:

```text
UUID -> QuestLog (quest key -> QuestStatus, pending events)
```

- `of(player)` returns the live log and registers an empty one for an unknown player, so writes are kept;
- `find(player)` returns the live log only for a cached player and never registers one;
- `changed(log)` marks the player dirty; the services call it after every successful change;
- `putAll(PlayerQuestStatuses)` restores one player's complete snapshot as a new log, without marking dirty;
- `getAll` and `remove` return `PlayerQuestStatuses` snapshots with immutable copies, empty when the player is not cached;
- `getAllCached` returns an immutable list with one `PlayerQuestStatuses` per cached player;
- `empty` clears all players.

`putAll` is reserved for applying persisted state. Replacement semantics ensure a current accepted load defines the complete cached status set rather than merging stale entries.

## Lifecycle ownership

`quest.application.service.QuestLifecycleService` applies the transitions of the
`QuestLog` aggregate, after checking the requirements and campaign scope:

- quest requirements unlock `LOCKED -> UNLOCKED`;
- interaction activates `UNLOCKED -> ACTIVE` and starts progress tracking;
- `QuestReadyEvent` causes `ACTIVE -> READY` and removes progress;
- interaction completes `READY -> COMPLETED` only when campaign scope permits it.

`QuestLifecycleEventListener` in `quest.infrastructure.listener` translates the
interaction and readiness events into use-case calls, so the lifecycle itself is
tested without an event bus. The status subsystem records those decisions and exposes
them to other features. It does not replicate the rules, which prevents lifecycle policy
from diverging between cache and database code.
