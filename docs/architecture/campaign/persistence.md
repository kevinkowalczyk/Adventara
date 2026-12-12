# Persistence and Concurrency

> Part of the [Campaign System documentation](index.md).

## Runtime cache

`CampaignLogCache` holds one live `CampaignLog` per loaded player:

```text
UUID -> CampaignLog { CampaignId -> CampaignStatus, tracked CampaignId or none, pending events }
```

The statuses and the tracked campaign live in one aggregate, so a save always writes a consistent pair. Several campaigns may be in progress while only one may be tracked; the tracked campaign must be `IN_PROGRESS`.

Gameplay changes are `CampaignLog` methods (`activate`, `complete`, `unlock`, `track`, `untrack`). A method that applies records its event and returns `true`; the lifecycle then calls `changed(log)`, which marks the aggregate `PlayerDataCache` dirty. The query `eligibleForUnlock` changes nothing and records no event. Loading and initialisation do not mark dirty:

- `put` replaces the cached log with one restored from persistence;
- `addMissing` adds `LOCKED` statuses that the database already holds, without events;
- `remove` unloads the log.

Transitions of one player are serialized on that player's execution context, so they never overlap. The log's methods are synchronized, which keeps reads from other threads consistent, but the lock does not cover event extraction. After each transition the lifecycle calls `pullEvents()` and publishes outside the lock, before the next transition of that player starts.

Restoring drops a stored tracked campaign that is not `IN_PROGRESS` in the stored statuses, because only an in-progress campaign can be tracked. This is an intended change from the former separate status and selection maps, which restored such a selection unchanged.

Reads return immutable copies or optionals. `statuses()` returns a `PlayerCampaignStatuses` record, and `getAllCached` returns an immutable list of `CampaignLogSnapshot` records (statuses and tracked campaign) so persistence does not iterate live structures.

## Database schema

`player_campaigns` stores one row for each player/campaign pair with a checked status value. Its primary key is `(player_id, campaign_id)`.

`player_tracked_campaign` stores at most one campaign per player. Its composite foreign key references the corresponding row in `player_campaigns`, so a tracked campaign cannot exist without player status. Player deletion cascades through both tables.

Campaign IDs remain text because definitions are configuration-owned and no campaign-definition table currently exists. The DAO converts at this edge: `CampaignId.value()` when writing and filtering, `CampaignId.of` when reading. Player UUIDs are resolved to compact numeric IDs through `PlayerRepository`.

## DAO behavior

`CampaignDaoJooqImpl`:

- inserts new campaign rows as `LOCKED` with conflict-do-nothing semantics;
- batch-updates cached statuses during save;
- reads a player's statuses as a `PlayerCampaignStatuses` without creating unknown players;
- upserts or deletes the tracked selection independently;
- exposes focused status and missing-ID queries (`getCampaignIdsWithStatus`, `getMissingCampaignIds`, `getTrackedCampaignId`) used by services and tests.

Status saving updates existing rows rather than inserting them. New rows are created explicitly by `CampaignStatusInitializer.initializeMissing` through `CampaignStatusRepository.insertInitial`, which guarantees a defined initial state.

## Player-data lifecycle

`CampaignLogPersistenceService` participates in the shared `PlayerDataPersistenceService`.

### Load

`prepareLoad` reads statuses and the tracked campaign on the shared `DatabaseWorker`, then returns one deferred cache action. The player-data coordinator applies that action only if its login-session generation is still current.

After all player data is present, the loader:

1. inserts definitions missing from the player's status map;
2. evaluates campaign availability;
3. evaluates quest unlocks.

Eligibility and quest events run on the main thread.

### Save

The persistence adapter takes one `CampaignLogSnapshot` of the cached log, then writes its statuses and tracked selection in one
`DatabaseTransactions` transaction. A failure rolls back the status changes as well, so the stored statuses and
the stored selection always belong together. The shared coordinator captures the player's dirty version before saving every feature. It marks that version clean only when all feature saves succeed.

A concurrent status or tracking change receives a newer dirty version and remains scheduled for the next save. A database failure also leaves the player dirty.

### Logout, rejoin, and shutdown

Per-player queues order autosave and logout work. Cache removal occurs only after a successful save and only while the exact session remains inactive. A rejoin therefore prevents an older logout operation from deleting new cache state.

`saveAll` attempts every cached player and aggregates failures after all attempts. Plugin shutdown similarly isolates component failures so another feature still gets a save attempt.

## Design trade-offs

Cache-first status reads keep menus and lifecycle operations free of database access. The cost is the usual durability window between a mutation and the next successful save.

Missing definitions are added during login rather than lazily during arbitrary reads. This gives every configured campaign a concrete status and keeps `Optional.empty()` reserved for genuinely unloaded or unknown state.
