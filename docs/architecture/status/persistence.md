# Persistence and Player-Data Coordination

> Part of the [Quest Status documentation](index.md).

## Database schema

`quest_status` stores one row per player and quest definition:

| Column                | Meaning                                       |
|-----------------------|-----------------------------------------------|
| `player_id`           | Numeric foreign key to `players.id`           |
| `quest_definition_id` | Numeric foreign key to `quest_definitions.id` |
| `quest_status`        | Checked `QuestStatus` name                    |

The composite primary key prevents duplicate state for the same player and quest. Both foreign keys cascade on delete.

Quest keys remain the service boundary, while the DAO resolves compact numeric definition IDs. This keeps YAML-facing code independent of generated database identity.

## DAO behavior

`QuestStatusDaoJooqImpl` provides batch initialization and saving plus focused read helpers.

- Unknown-player reads return empty collections or `null` without creating a player row.
- `insertQuestStatuses` creates the player when necessary and inserts new rows as `LOCKED`.
- `savePlayer` batch-updates existing rows and skips definitions that no longer exist.
- status queries join `quest_definitions` to return stable quest keys and quest types.

Initial rows are inserted separately from ordinary saves. The save path uses updates because `PlayerDataLoader` guarantees that every playable definition has first received a concrete row.

Status loading does not filter deprecated quest definitions. Existing rows can therefore remain available as historical status data until the configured definition-cleanup policy removes them. By contrast, only currently playable definitions are considered when adding missing quests.

## Persistence adapter

`QuestLogPersistenceService` connects the cache to the shared player-data lifecycle. It saves statuses, progress and [reward claims](../rewards/index.md#reward-claims) together, as described in [progress persistence](../progress/persistence.md):

- `prepareLoad` reads the statuses, the active progress and the reward claims on the shared `DatabaseWorker` and returns a deferred `put` action that restores the log;
- `savePlayer` takes one snapshot of the cached log, writes the statuses, deletes the progress of quests that are no longer active writes the progress of active quests and replaces the reward claims, all in one transaction (see [transactions](../playerdata/lifecycle.md#transactions));
- `saveAll` attempts every cached player and aggregates failures afterwards;
- `unloadPlayer` removes one player's cached log.

The deferred action prevents an old asynchronous load from mutating the cache before the shared coordinator verifies its login-session generation.

## Login flow

```text
prepare persisted status load
        │
        ▼
generation still current?
        │ yes
        ▼
replace player status cache
        │
        ├─ insert missing playable quests as LOCKED
        └─ evaluate campaign and quest unlocks on main thread
```

A stale load is discarded. A quick leave/rejoin therefore cannot let an earlier result overwrite the new session.

## Save and unload guarantees

The shared `PlayerDataCache` uses dirty versions. A save captures the current version and clears it only after status, progress, skills, campaigns, and exploration all save successfully. A concurrent status change receives a newer version and stays dirty.

Logout save/remove is serialized with earlier per-player work. Cache removal occurs only after success and only if the captured session is still inactive. Failed saves retain status data for retry, and rejoining prevents an older unload from deleting current state.

The cache-first model avoids database work during lifecycle transitions. Its trade-off is that an abrupt process failure can lose state newer than the last successful save.
