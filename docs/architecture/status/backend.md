# Service, Cache, and Lifecycle Boundary

> Part of the [Quest Status documentation](README.md).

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

## `QuestStatusService`

The service is a cache-backed facade.

### Reads

- `getQuestStatus` returns the cached status or `null` when no entry exists.
- `getQuestsWithStatus` filters one player's cached map and returns quest keys.
- `findMissingQuests` compares cached keys with `QuestService.getPlayableQuests()`.

The nullable single-status API is a current compatibility contract. Lifecycle callers expect player initialization to have created every playable status before interaction. New code should validate external quest keys before dereferencing the result.

### Updates

`updateStatus` rejects null player, key, or status values. A valid call writes to the cache, marks aggregate player data dirty, and publishes `QuestStatusUpdatedEvent`.

The method does not suppress writes where the old and new values are equal. Such a call still marks data dirty and publishes an event. Lifecycle methods avoid redundant transitions before calling it.

### Missing quest initialization

`addMissingQuests` inserts database rows with `LOCKED` status and places the same state in the cache. It is invoked after login for playable definitions not represented in the loaded cache.

The database insert makes the initial status durable immediately. Cache insertion also marks the player dirty, so the aggregate lifecycle remains aware that player state changed during initialization.

### Clearing state

`empty` clears the complete status table and cache. It is primarily useful for tests or explicit administrative reset operations and must not be used as normal player cleanup.

## `QuestStatusCache`

The cache uses concurrent maps:

```text
UUID -> quest key -> QuestStatus
```

- `put` changes a status and marks the player dirty;
- `putAll` replaces one player's complete map without marking dirty;
- `getAll` and `remove` return immutable copies;
- `getAllCached` copies every nested map;
- `empty` clears all players.

`putAll` is reserved for applying persisted state. Replacement semantics ensure a current accepted load defines the complete cached status set rather than merging stale entries.

## Lifecycle ownership

`QuestLifecycleServiceImpl` validates transitions:

- quest requirements unlock `LOCKED -> UNLOCKED`;
- interaction activates `UNLOCKED -> ACTIVE` and creates progress;
- `QuestReadyEvent` causes `ACTIVE -> READY` and removes progress;
- interaction completes `READY -> COMPLETED` only when campaign scope permits it.

The status subsystem records those decisions and exposes them to other features. It does not replicate the rules, which prevents lifecycle policy from diverging between cache and database code.

