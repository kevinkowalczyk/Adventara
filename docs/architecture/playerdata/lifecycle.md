# Player Data Lifecycle

Player data is spread over several features (quest status and progress, skills, campaigns,
discoveries, achievements, encounter outcomes). Each keeps its own cache while the player is
online. `playerdata` loads, saves and unloads all of them together and makes sure that
asynchronous work of one login never touches the data of another.

## Who does what

| Class | Responsibility |
|-------|----------------|
| `PlayerDataPart` | Contract a feature implements to take part: `prepareLoad`, `savePlayer`, `unloadPlayer`, optional `beginLoad`/`loadFailed` hooks. Implemented by each feature's `…PersistenceService`. |
| `PlayerLoadCoordinator` | Login generations, cache ownership, readiness and guarded cache access. Owns the per-player operation queue. |
| `PlayerOperationQueue` | Runs asynchronous operations of the same player strictly one after another. |
| `PlayerDataPersistenceServiceImpl` | Load, save and logout of all parts, each as one queued operation. |
| `PlayerDataLoader` | Join flow: load → reconcile → unlock (see below). |
| `PlayerDataUnloader` | Logout flow; waits for pending saves on shutdown. |
| `PlayerDataAutosaveTask` | Saves all dirty players every five minutes. |
| `PlayerDataCache` | Versioned dirty marks; a save only clears the version it captured. |

`playerdata` depends on other features only through `PlayerDataPart` and their inbound ports;
`PlayerDataBoundaryRulesTest` enforces this.

## Core idea: login generations

Every join gets a new, globally increasing generation. Each asynchronous step carries the
generation it was started for and checks it before touching caches. A quick leave and rejoin
therefore cannot apply old data to the new login.

| Field | Meaning |
|-------|---------|
| `active` | The login is online. After logout the entry stays (inactive) until its data is saved and unloaded. |
| `cacheOwner` | Generation whose data is in the caches. A new login becomes owner only when its data is published. Until then, late results of the previous login (e.g. an encounter outcome) still apply to the data they belong to. |
| `readiness` | `LOADING` → `READY` or `FAILED`; `UNAVAILABLE` after logout. See [readiness](./readiness.md). |

All checks and the action they guard run inside one per-player map operation, so a concurrent
join or leave cannot slip in between.

## Join

```text
PlayerJoinedEvent
  │
  ├─ 1. Load        (queue, DB executor)
  │     beginSession → generation n, LOADING
  │     unsaved data of the previous login still cached?  → adopt it
  │     otherwise                                          → prepareLoad on every part in parallel,
  │                                                          publish all at once if n is still current
  │     cache owner := n
  │
  ├─ 2. Reconcile   (queue, DB executor)
  │     create missing quest/campaign statuses for new definitions, finish achievement load
  │
  └─ 3. Unlock      (player context)
        unlock eligible campaigns and quests → READY → PlayerLoadedEvent
```

A failure in any phase marks generation `n` as `FAILED`; a newer login is never affected.

## Save

`save(player)` is queued behind every earlier operation of the player. It captures the dirty
version, writes every part and marks the player clean **only for that version** — changes made
while writing keep the player dirty for the next save. If any part fails, nothing is marked clean
and the next attempt writes all parts again; the order of the parts is therefore irrelevant.

## Logout

```text
PlayerLeftEvent
  endSessionAndEnqueue      login becomes inactive and its save is queued in one step
  stop running encounters   their results are applied to the still cached data first
  save, then unload         only if the data is clean and no rejoin happened
```

`endSessionAndEnqueue` shares its lock with `beginSession`: a rejoin happens either before the
logout or queues its load behind the logout save, never in between. If the final save fails, the
data stays cached and dirty; the next autosave retries and unloads the offline player afterwards.

## Rules for new parts

- `prepareLoad` may read the database but must not touch caches; publish in the returned
  `PreparedPlayerDataLoad`, which runs under the generation guard.
- `savePlayer` throws on failure; do not swallow errors, otherwise the player is marked clean.
- Mark changes dirty through `PlayerDataCache.markDirty` (usually via the feature's store).
- Loading existing data must not mark the player dirty.
