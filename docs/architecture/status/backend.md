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
| `QuestStatusStore` | outbound | implemented by `QuestStatusCache` |
| `QuestStatusRepository` | outbound | implemented by `QuestStatusDao` |

Only the lifecycle use cases, the initializer and the administration port write
statuses. Other features can no longer reach a write method.

### Reads

`QuestStatusQueryService` answers from the store:

- `statusOf` returns `Optional.empty()` for unknown quests or players that are not loaded;
- `keysWithStatus` filters one player's cached map and returns quest keys;
- `allFor` returns an immutable `PlayerQuestStatuses` snapshot for rendering a whole menu;
- `isActive` checks a single quest.

### Updates

`QuestStatusWriter` is the single write path for observable changes. It stores the
status, which marks aggregate player data dirty, and publishes
`QuestStatusUpdatedEvent`. It does not validate transitions; the lifecycle decides
them through `QuestTransitions` before writing.

### Missing quest initialization

`QuestStatusInitializer.initializeMissing` compares the cached keys with the
playable catalogue, inserts `LOCKED` rows through `QuestStatusRepository.insertInitial`
and places the same state in the store. It blocks on database I/O and is called by
`PlayerDataLoader` on the shared database worker after the cached statuses were applied.
It publishes no events; unlocking follows through the unlock use case.

### Administrative overrides

`QuestStatusAdministration.forceStatus` writes a status for a known quest through
`QuestStatusWriter`. It deliberately bypasses the lifecycle: no progress tracker is
created or removed and no activation or completion events are published. Unknown quest
keys are rejected.

## `QuestStatusCache`

The cache extends `QuestStatusStore` and uses concurrent maps:

```text
UUID -> quest key -> QuestStatus
```

- `put` changes a status and marks the player dirty;
- `putAll(PlayerQuestStatuses)` replaces one player's complete snapshot without marking dirty;
- `getAll` and `remove` return `PlayerQuestStatuses` records with immutable copies, empty when the player is not cached;
- `getAllCached` returns an immutable list with one `PlayerQuestStatuses` per cached player;
- `empty` clears all players.

`putAll` is reserved for applying persisted state. Replacement semantics ensure a current accepted load defines the complete cached status set rather than merging stale entries.

## Lifecycle ownership

`quest.application.service.QuestLifecycleService` applies the transitions described by
the pure domain rule `QuestTransitions`:

- quest requirements unlock `LOCKED -> UNLOCKED`;
- interaction activates `UNLOCKED -> ACTIVE` and starts progress tracking;
- `QuestReadyEvent` causes `ACTIVE -> READY` and removes progress;
- interaction completes `READY -> COMPLETED` only when campaign scope permits it.

`QuestLifecycleEventListener` in `quest.infrastructure.listener` translates the
interaction and readiness events into use-case calls, so the lifecycle itself is
tested without an event bus. The status subsystem records those decisions and exposes
them to other features. It does not replicate the rules, which prevents lifecycle policy
from diverging between cache and database code.
