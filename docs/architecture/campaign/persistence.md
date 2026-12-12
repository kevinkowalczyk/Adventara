# Persistence and Concurrency

> Part of the [Campaign System documentation](index.md).

## Runtime cache

`CampaignLogCache` keeps two concurrent maps:

```text
UUID -> CampaignId -> CampaignStatus
UUID -> tracked CampaignId
```

Status and tracking are separate because several campaigns may be in progress while only one may be selected for presentation.

Gameplay changes mark the aggregate `PlayerDataCache` dirty. Load methods do not:

- `put` changes one status and marks dirty;
- `setTrackedCampaign` marks dirty only when the selection changes;
- `clearTrackedCampaign` marks dirty only when a selection existed;
- `putAll` and `loadTrackedCampaign` restore state without marking dirty;
- `remove` unloads both statuses and tracking.

Reads return immutable copies or optionals. `getAll` returns a `PlayerCampaignStatuses` record, and `getAllCached` returns an immutable list of those records so persistence does not iterate live map structures.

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

The persistence adapter snapshots cached status maps and the tracked selection, then writes both in one
`DatabaseTransactions` transaction. A failure rolls back the status changes as well, so the stored statuses and
the stored selection always belong together. The shared coordinator captures the player's dirty version before saving every feature. It marks that version clean only when all feature saves succeed.

A concurrent status or tracking change receives a newer dirty version and remains scheduled for the next save. A database failure also leaves the player dirty.

### Logout, rejoin, and shutdown

Per-player queues order autosave and logout work. Cache removal occurs only after a successful save and only while the exact session remains inactive. A rejoin therefore prevents an older logout operation from deleting new cache state.

`saveAll` attempts every cached player and aggregates failures after all attempts. Plugin shutdown similarly isolates component failures so another feature still gets a save attempt.

## Design trade-offs

Cache-first status reads keep menus and lifecycle operations free of database access. The cost is the usual durability window between a mutation and the next successful save.

Missing definitions are added during login rather than lazily during arbitrary reads. This gives every configured campaign a concrete status and keeps `Optional.empty()` reserved for genuinely unloaded or unknown state.
