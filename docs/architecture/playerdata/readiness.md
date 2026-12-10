# Player Data Readiness

Campaign guidance must read loaded progress rather than interpret empty caches as
new-player data. `PlayerDataReadinessQuery` is the incoming read-only port under
`playerdata.application.port.inbound`. Its application service delegates to the
existing `PlayerLoadCoordinator`; there is no separate guidance lifecycle or
persisted readiness flag.

## States and login generations

The query returns an immutable `PlayerDataReadiness` containing a login generation
and one of these states:

| State | Meaning |
|-------|---------|
| `LOADING` | The current login is loading persisted data during pre-login, or completing post-load checks after the join. |
| `READY` | Cache publication and the required post-load checks completed successfully for this login. |
| `FAILED` | Loading or post-load processing failed for this login. |
| `UNAVAILABLE` | There is no active login. Generation zero denotes an absent session entry. |

Every login starts a new generation in `LOADING` during pre-login. Logout, or giving
up a pending login, makes its readiness unavailable; rejoining starts another loading generation even when caches from a
previous login are temporarily retained for persistence. Old successes and
failures cannot change the new generation. A ready generation is not downgraded
by a duplicate failure callback, and a failed generation cannot become ready from
a late success.

## Completion boundary

`PlayerDataPersistenceServiceImpl` loads every `PlayerDataPart` (quest statuses,
objective progress, skills, campaigns, discoveries, achievements and encounter
statuses); see [player data lifecycle](./lifecycle.md). Cache adoption alone does **not** mark the player ready.

`PlayerDataLoader` then reconciles missing quest and campaign definitions and
completes achievement loading. Both steps finish during pre-login. Once the player
has joined, it schedules the following checks through
`PlatformTaskScheduler.executeForPlayer`:

1. Unlock eligible campaigns.
2. Unlock eligible quests using the resulting campaign state.
3. Mark the originating generation ready.

The coordinator guards the final checks and readiness transition against a stale
login. The callback performs short in-memory work in the player's execution
context; it must not wait for database operations. The persistence queue does not
wait for a scheduled player callback, which avoids blocking a queued logout save.

Scheduler acceptance means the callback was submitted, not that the checks
finished. Rejected submission or a callback exception produces `FAILED` for the
originating login. An accepted callback that never executes leaves `LOADING`
until logout invalidates that session. A failure while loading or reconciling
during pre-login denies the login instead, so such a player never joins.

## Consumer contract

The readiness query is synchronous, uses only in-memory state and may run on any
thread. It neither loads data nor publishes events. A returned snapshot is not a
reservation: logout may happen immediately afterwards. Consumers must preserve
generation checks when scheduling later work and use the appropriate player
context for platform output.

Guidance consumers may calculate suggestions only for `READY`. `LOADING` must be
shown as loading rather than an empty recommendation list; `FAILED` must remain
distinguishable from having no next step. Missing quest statuses must not be
invented as `LOCKED`.

`PlayerLoadedEvent` is published once after `completePostLoad` succeeds, outside
the coordinator's per-player map operation and in the owning player context. It
contains the originating login generation. Failed, obsolete and already-ready
load callbacks publish nothing. Consumers must still validate readiness and
generation; the event does not reserve the session against a later logout.

The notification binding uses this signal to summarize quests whose status is
`READY`. It stays silent for zero ready quests and hands the immutable count to
the existing notification queue. Platform rendering resolves the player name
only during recipient-context delivery.

See also [campaign lifecycle](../campaign/lifecycle.md) and
[platform execution contexts](../execution-contexts.md).
