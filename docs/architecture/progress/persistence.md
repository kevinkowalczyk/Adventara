# Persistence and Player-Data Lifecycle

> Part of the [Quest Progress documentation](index.md). Concurrency guarantees are detailed in [concurrency.md](concurrency.md).

## Database model

`quest_progress` stores one row per player, quest definition, and objective:

| Column                | Meaning                                       |
|-----------------------|-----------------------------------------------|
| `player_id`           | Numeric foreign key to `players.id`           |
| `quest_definition_id` | Numeric foreign key to `quest_definitions.id` |
| `objective_key`       | Stable objective identifier from YAML         |
| `current_progress`    | Non-negative counter                          |
| `milestone`           | Highest stored milestone                      |

The composite primary key is `(player_id, quest_definition_id, objective_key)`. Both foreign keys use `ON DELETE CASCADE`.

Numeric foreign keys keep repeated rows smaller than UUID and quest-key text. The public service still uses UUIDs and stable quest keys; repositories resolve those values at the database boundary.

## DAO behavior

`QuestProgressDaoJooqImpl` provides three persistence operations.

### Loading

`getActiveQuestProgress(player)` joins progress rows with quest definitions, groups rows into one `QuestProgress` per quest key and returns them as a `PlayerQuestProgress`. Deprecated definitions are filtered out.

Missing players and missing rows return empty maps or optionals. They are normal absence states.

### Saving

`saveQuestProgress` accepts a `ProgressSnapshot` and performs batched upserts for all objectives. It resolves the quest through `findPlayableIdByKey`; missing or deprecated definitions are not written. The player row is created only after a playable quest has been resolved, preventing orphan players for rejected data.

Upserts make autosave idempotent: saving the same snapshot twice has the same durable result.

### Deleting

`removeProgressExcept(player, keep)` deletes every row of the player whose quest is not in `keep`. An empty `keep` set deletes all rows of the player. It resolves quest keys through the definition table, so cleanup works for a deprecated quest too. An unknown player is ignored.

## Merged quest log persistence adapter

`QuestLogPersistenceService` persists statuses, progress and [reward claims](../rewards/index.md#reward-claims) together. It implements `PlayerDataPart`:

- `prepareLoad` reads the statuses, the active-quest progress and the reward claims on the database worker and returns a deferred step that puts `QuestLog.restore(statuses, progress, claims)` into the cache. Progress of quests that are not active is dropped during the restore.
- `savePlayer` takes one `persistenceSnapshot()` of the cached log. A player without a cached log is not touched, so a save can never delete the rows of an unloaded player. It then writes the statuses, deletes the stored progress of every quest that is not active in that snapshot, upserts the progress of each active quest and replaces the stored reward claims. Deletions come first, so a quest that was restarted is written with its new progress. All of these writes are one transaction: a failure leaves the stored log as it was.
- `saveAll` attempts every cached player and reports an aggregate failure afterwards;
- `unloadPlayer` removes the player's log from the cache without writing it.

The deferred load is important. Database work can finish after a player has left or rejoined. Returning `PreparedPlayerDataLoad` lets the shared coordinator decide whether the result still belongs to the current login session before it touches the cache.

## Shared `PlayerData` lifecycle

Progress does not have an independent login, logout, or autosave lifecycle. `PlayerDataPersistenceService` coordinates progress with quest status, skills, campaigns, and discovered structures.

### Login

```text
begin player session generation
        │
        ├─ prepare quest log load (statuses and progress)
        ├─ prepare skill load
        ├─ prepare campaign load
        └─ prepare discovery load
                │
                ▼
     wait for all database reads
                │
        generation still current?
          │ yes             │ no
          ▼                 ▼
 apply all prepared data   discard results
```

Applying the restored log does not mark the player dirty because loading existing durable state is not a gameplay change.

### Autosave

The fixed-delay autosave asks the shared service to save dirty players. Per-player saves are queued on the shared database worker. Progress contributes immutable snapshots; it does not independently mark the player clean.

Only after every feature save succeeds does the coordinator mark the captured dirty version clean. A failure leaves the player dirty for a later retry, and one player's failure does not prevent attempts for the remaining players.

### Logout and rejoin

Logout queues save-before-remove behind earlier work for the same player. Caches are removed only after a successful save and only if the session is still inactive. A quick rejoin invalidates the old removal request, so the new session cannot be erased by an older logout task.

### Shutdown

Shutdown invokes component-wide saves and isolates failures so one component does not prevent the remaining components from attempting persistence. `saveAll` itself also attempts all cached progress players before throwing an aggregate exception.

## Why progress rows are deleted at `READY`

Durable progress is working state, not quest history. Quest status records that the quest is ready or completed; retaining objective rows would duplicate state and could restore an obsolete tracker on a later login.

The benefit is a smaller, unambiguous table. The trade-off is that completed objective detail is not available for analytics. Such history would require a separate audit or completion table rather than keeping live progress rows.
