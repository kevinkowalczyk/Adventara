# Player Data Lifecycle

Player data is spread over several features (quest status and progress, skills, campaigns,
discoveries, achievements, encounter outcomes). Each keeps its own cache while the player is
online. `playerdata` loads, saves and unloads all of them together and makes sure that
asynchronous work of one login never touches the data of another.

## Who does what

| Class | Responsibility |
|-------|----------------|
| `PlayerDataPart` | Contract a feature implements to take part: `prepareLoad`, `savePlayer`, `saveAll`, `unloadPlayer`, optional `beginLoad`/`loadFailed` hooks. Implemented by each feature's `…PersistenceService`. |
| `PlayerLoadParticipant` | Contract for login work: `reconcile`, `completeLoad` and `unlock`, all optional. |
| `PlayerSessionEndParticipant` | Contract for work that changes data and must finish before the final save: `beforeLogoutSave`, `beforeShutdownSave`. |
| `PlayerLoadCoordinator` | Login generations, cache ownership, readiness and guarded cache access. Owns the per-player operation queue. |
| `PlayerOperationQueue` | Runs asynchronous operations of the same player strictly one after another. |
| `PlayerDataPersistenceService` | Load, save, logout and abandoned-login unload of all parts, each as one queued operation. |
| `PlayerDataSaveService` | `PlayerDataSaveUseCase`: lets a feature save a player at once, for work that may only start when the current state is stored (quest rewards). |
| `PlayerLoginService` | `PlayerLoginUseCase`: `loadBeforeJoin` loads and reconciles during pre-login and waits up to 10 s, gives up logins that fail, time out or never join; `join` continues them. |
| `PlayerDataLoader` | The three load phases: load → reconcile (pre-login) → unlock (after the join). |
| `PlayerPreLoginListener`, `PlayerJoinListener` | Bukkit adapters in `bukkit.listener`; they only call `PlayerLoginUseCase`. |
| `PlayerDataUnloader` | Logout flow; waits for pending saves on shutdown. |
| `PlayerDataAutosaveTask` | Saves all dirty players every five minutes. |
| `PlayerDataCache` | Versioned dirty marks; a save only clears the version it captured. |

`playerdata` depends on no feature. Features implement the three contracts above;
`PlayerDataBoundaryRulesTest` enforces this.

## Core idea: login generations

Every login attempt gets a new, globally increasing generation. Each asynchronous step carries the
generation it was started for and checks it before touching caches. A quick leave and rejoin
therefore cannot apply old data to the new login.

| Field | Meaning |
|-------|---------|
| `presence` | `PENDING` while pre-login loads, `ONLINE` after the join, `OFFLINE` after logout or when a pending login is given up. A login is *current* while pending or online. An offline entry stays until its data is saved and unloaded. |
| `cacheOwner` | Generation whose data is in the caches. A new login becomes owner only when its data is published. Until then, late results of the previous login (e.g. an encounter outcome) still apply to the data they belong to. |
| `readiness` | `LOADING` from pre-login until the unlock after the join, then `READY` or `FAILED`; `UNAVAILABLE` once offline. See [readiness](./readiness.md). |

All checks and the action they guard run inside one per-player map operation, so a concurrent
login or leave cannot slip in between.

## Database work

All player-data database work runs on the one shared `DatabaseWorker` (`shared.infrastructure.persistence`),
in submission order across all features. Callers may rely only on the order of one player's operations,
which the per-player queue provides. Shutdown saves (`saveAll`, which use `SaveAll.onWorker`) go through `DatabaseWorker.call`, so they
never run in parallel with queued work. `PluginShutdown` first awaits every
`PlayerSessionEndParticipant.beforeShutdownSave` (encounters apply their outcomes there, rewards reopen waiting claims), then calls `saveAll` on every
`PlayerDataPart`. A failure of one is logged, with the part's name for `saveAll`, and saving goes on. The order of the
parts does not matter because all outcomes are applied before the first save.
The achievement save skips players whose data is neither loaded nor changed; see [achievements](../achievements.md). Code running on the worker must not wait for other worker work.

### Transactions

`DatabaseTransactions` (`shared.infrastructure.persistence`) runs writes that must succeed or fail together.
Use it when several statements must commit as one unit. A single statement commits by itself and needs no
transaction.

- The transaction is bound to the thread that starts it, so every DAO call inside the work must run on the
  database thread. `inTransaction` checks this and throws `IllegalStateException` on any other thread.
- If the work throws, all of its writes are rolled back and the same exception is rethrown. A transaction
  started inside another one is a savepoint, so only its own writes are rolled back.
- The jOOQ context comes from `DslContexts`, which binds transactions to the thread. Do not start a jOOQ
  transaction on a context made elsewhere.
- A transaction takes SQLite's write lock when it begins (`BEGIN IMMEDIATE`, set in `SqliteDataSources`), even if
  it only reads. The block tracker writes to the same file from its own thread. A transaction that took the lock
  only at its first write would fail at once with `SQLITE_BUSY_SNAPSHOT` if that thread had committed since its
  first read. Instead, the other writer waits, up to the busy timeout of 5 seconds. Keep transactions short.

Atomicity is per part. A part's save either stores all of its writes or none, but a player's save can still
leave some parts written and others not. Nothing is marked clean in that case, and the next save writes every
part again. Two forms are in use:

| Part | Where the transaction is | What commits together |
|------|--------------------------|-----------------------|
| Quest log | `QuestLogPersistenceService`, through `DatabaseTransactions` | statuses, deletion of stored progress of quests that are no longer active, progress of active quests, reward claims |
| Campaigns | `CampaignLogPersistenceService`, through `DatabaseTransactions` | campaign statuses and the tracked campaign |
| Discoveries | `PlayerDiscoveryPersistenceService`, through `DatabaseTransactions` | discoveries of all worlds of one player |
| Skills | `SkillPersistenceService`, through `DatabaseTransactions` | the skills batch of one player |
| Achievements | `AchievementDaoJooqImpl.save`, `dslContext.transaction` | unlocks and action statistics; the player row is created before the transaction |
| Encounters | `EncounterDaoJooqImpl.savePlayer`, `dsl.transaction` | the status batch; the player row is created before the transaction |

A part whose service makes several writes, or whose one batch must be all-or-nothing, opens the transaction in
its persistence service through `DatabaseTransactions`; its DAOs stay unchanged. Achievements and encounters
already open the transaction inside their single save call, so their services need none.

Each player's save is its own transaction. `saveAll` and the autosave attempt every player: a failing
player's rollback touches only that player's writes, and the other players are still saved.

A failed transactional save rolls back its writes, rethrows the original exception and leaves the player dirty,
so error reporting does not change.

All save entry points run on the database worker: `save` and `saveAndRemove` submit to it, and
`PluginShutdown` reaches `saveAll` through `DatabaseWorker.call`. So `DatabaseTransactions` never refuses a
save in production.

## Login and join

Data is loaded **before** the player enters the world. Paper fires `AsyncPlayerPreLoginEvent` on
its own thread, which may block; while it does, the client stays in the login screen. There is
therefore no moment in which a player is in the world without data.

```text
AsyncPlayerPreLoginEvent (HIGHEST)
  │  login already denied by another plugin?            → do nothing
  │  loadBeforeJoin   player still online?               → deny "already logged in"
  │                   otherwise generation n, PENDING, LOADING
  │                   (an older pending login is superseded: the newest connection wins)
  │
  ├─ 1. Load        (queue, database worker)
  │     unsaved data of the previous login still cached?  → adopt it
  │     otherwise                                          → prepareLoad on every part; the reads queue on
  │                                                          the database worker and run one after another;
  │                                                          publish all at once if n is still current
  │     cache owner := n
  │
  ├─ 2. Reconcile   (queue, database worker)
  │     reconcile on every participant (missing quest/campaign statuses), then completeLoad on
  │     every participant under the login guard (achievements)
  │
  │  loadBeforeJoin waits at most 10 s;  failure, timeout, interrupt or newer connection
  │                                       → abandon n, deny the login
  │  success → n stays PENDING; abandoned automatically if no join follows within 60 s
  │            (this also covers a login another plugin denies after HIGHEST)
  │
PlayerJoinEvent
  │  activate         PENDING → ONLINE      no pending login?  → kick "data not loaded"
  │
  └─ 3. Unlock      (player context, next tick)
        unlock on every participant (campaigns before quests) → READY → PlayerLoadedEvent
```

**Abandoning** a pending login takes it offline and queues an unload behind its own load. If the
load already published, the unload removes the data again; if it has not, the generation check
keeps it from publishing at all. Unsaved data of an earlier logout (whose save failed) is never
dropped: the unload only runs while the cache is clean.

A failure in phase 3 marks generation `n` as `FAILED`; a newer login is never affected.

Adventara does not support being enabled while players are online (`/reload`): those players never
went through pre-login, so `onEnable` kicks them with a request to reconnect.

## Save

`save(player)` is queued behind every earlier operation of the player. It captures the dirty
version, writes every part and marks the player clean **only for that version** — changes made
while writing keep the player dirty for the next save. If any part fails, nothing is marked clean
and the next attempt writes all parts again; the order of the parts is therefore irrelevant.

## Logout

```text
PlayerLeftEvent
  endSessionAndEnqueue      login goes offline and its save is queued in one step
  beforeLogoutSave          every participant; encounters apply their results to the still cached data,
                            rewards reopen claims that were not handed out
  save, then unload         only if the data is clean and no new login started
```

`endSessionAndEnqueue` shares its lock with `beginPendingSession`: a new login starts either before
the logout or queues its load behind the logout save, never in between. If the final save fails, the
data stays cached and dirty; the next autosave retries and unloads the offline player afterwards.

A logout stays *pending* from `endSessionAndEnqueue` until its operation has finished, successfully or not.
While it is pending, an autosave may save the data but must not unload it, because the logout still has to
apply encounter outcomes to it. Only the logout itself unloads a pending login, or a save retry once the logout
has failed.

## Rules for new parts

- `prepareLoad` may read the database but must not touch caches; publish in the returned
  `PreparedPlayerDataLoad`, which runs under the generation guard.
- `savePlayer` throws on failure; do not swallow errors, otherwise the player is marked clean.
- Mark changes dirty through `PlayerDataCache.markDirty` (usually via the feature's store).
- Loading existing data must not mark the player dirty.
- A `savePlayer` that writes several statements which must commit together runs them in
  `DatabaseTransactions.inTransaction`, as the quest log, campaign, discovery and skill parts do.

## How a new feature takes part

Implement the contracts in the feature itself and register the implementation as a Spring bean;
`playerdata` and `PluginShutdown` need no change.

- Cached data that is loaded and saved: implement `PlayerDataPart` in the persistence service.
- Work during login: implement `PlayerLoadParticipant` in `infrastructure.adapter` and delegate to inbound ports.
  `reconcile` may use the database, `completeLoad` must not. If `unlock` depends on another feature's unlocks,
  set `@Order` and say why; campaigns (100) run before quests (200), and `ApplicationWiringSmokeTest` pins this.
- Work that must be finished before the final save: implement `PlayerSessionEndParticipant`. A failed
  `beforeLogoutSave` fails the logout and keeps the data cached.
