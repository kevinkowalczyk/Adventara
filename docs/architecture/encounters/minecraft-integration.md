# Minecraft Spawning and Presentation

> Part of the [Encounter System documentation](index.md).

## Platform adapter and execution contexts

`BukkitEncounterEntitySpawner` implements `EncounterEntitySpawner` without making
the core service depend on Bukkit. Work is assigned to the object that owns it:

| Operation | Execution context |
| --- | --- |
| Wave delay and Java coordination | `PlatformTaskScheduler` async scheduling / completion callbacks |
| Chunk preparation | `World.getChunkAtAsync` |
| Terrain checks, entity creation and immediate partial rollback | Selected chunk's `RegionScheduler` |
| Removal of an already spawned entity | That entity's `EntityScheduler` |
| Bossbar show, update and hide | Original player's `EntityScheduler` |
| Chat feedback | Notification subsystem's player scheduling |

Future continuations may run inline on the thread completing them. Core callbacks
only manipulate Java state; any new platform operation must retain an explicit
scheduler boundary. See [platform execution contexts](../execution-contexts.md).

## Enemy resolution

The adapter resolves the configured world by name and fails if it is not loaded.
It resolves the configured `EnemyKey` directly to a matching Bukkit `EntityType`.
The adapter checks that it is a living, spawnable type before creating the entity.
There is no quest-target catalog or alias selection order. A failed lookup still
uses the existing session rollback and cleanup behavior.

This creates ordinary Bukkit entities associated with the existing semantic
targets. It does not construct packet-only enemies or add custom equipment,
appearance or a separate client-side simulation. Visibility and AI target changes
are restricted by the Bukkit adapter and target listener described below.

## Horizontal candidates and chunk loading

`EncounterSpawnPositions.select` samples a point uniformly over the configured
disk. It uses a random angle and `sqrt(random) * radius`, avoiding concentration
near the center that a uniformly sampled distance would cause.

The adapter validates sampled coordinates against the finite Minecraft range
`[-30,000,000, 30,000,000)` and floors them to block coordinates. The selected
chunk is loaded asynchronously with generation enabled. Terrain work is then
dispatched to that chunk's owning region.

An unsuitable terrain candidate triggers another sample, with at most 16
candidates per entity. Chunk-load, scheduling or actual spawn failures fail that
spawn rather than consuming terrain retries. Exhausting the terrain attempts
also fails the wave and invokes session rollback.

## Surface strategy

`EncounterSpawnLocationStrategy.resolve` determines a suitable Y coordinate and
returns `Optional<Location>`. Its contract requires the caller to have loaded and
owned the candidate's chunk. A strategy must preserve the selected world and
exact X/Z; selecting another column requires a fresh load and region dispatch.

`SurfaceEncounterSpawnLocationStrategy` currently:

1. queries `HeightMap.MOTION_BLOCKING_NO_LEAVES` for the selected column;
2. checks the ground and two headroom blocks against world-height bounds;
3. requires occluding ground without a configured hazard;
4. requires passable, nonliquid and harmless feet/head blocks;
5. checks the resulting location against the world border.

Hazards include magma, cactus, campfires, powder snow, fire, wither roses and sweet
berry bushes. Exact horizontal coordinates are preserved instead of snapping to a
block center outside a small radius. The result is a spawn-time terrain check;
it does not enforce containment or safety after the enemy starts moving.

Only the surface strategy is wired into Spring. Alternative terrain policies can
implement the interface, but multiple registered implementations would require
an explicit selection policy. Water and flying-enemy policies do not exist yet.

## Creation and assignment

Entities spawn with `SpawnReason.CUSTOM`. The creation callback captures the
partially created entity and assigns plugin-namespaced persistent-data fields:

| Key | Value |
| --- | --- |
| `encounter_session` | Session UUID string |
| `encounter_player` | Assigned player UUID string |
| `encounter_id` | Configured encounter ID as its raw string (`EncounterId.value()`) |

The entity is marked nonpersistent and invisible by default; mobs additionally
disable distance-based despawning. Session metadata is assigned even if the player
has become unavailable. Initial targeting is attempted only when the spawn context
also owns the assigned player, allowing the target listener to validate it.

After verifying a valid entity, the adapter stores its live reference and schedules
`showEntity` through the original player's entity scheduler. An absent player or
retired scheduler fails the spawn and triggers rollback. A queued visibility
callback checks the exact live-reference entry before showing, so an entity already
removed by cleanup is not shown again. Successful scheduling precedes spawn-stage
completion; actual visibility is applied asynchronously.

The service maintains its own UUID ownership index. Persistent-data tags are
metadata for the created entity; the current lifecycle does not reconstruct
sessions or ownership indexes from them after restart.

If creation or assignment fails, immediate rollback runs in the same owning
region. When even that removal fails, the adapter retains the reference and
returns an `EncounterSpawnException` carrying its UUID. Core cleanup can then
retry instead of losing track of the partial spawn.

## Removal and retired callbacks

The adapter's live-reference map is cleared by entity death/removal events and
confirmed explicit removal. An absent reference counts as already removed.
Otherwise removal is scheduled through the entity's scheduler.

A retired entity callback runs in a restricted entity context. It removes only
the Java reference there and dispatches future completion through
`PlatformTaskScheduler.executeAsync`. If that scheduler no longer accepts work,
`completeAsync` supplies a Java-executor fallback. This keeps chained core
continuations out of the retired callback, where they might otherwise initiate
new chunk-loading operations.

## Platform lifecycle events

`EncounterLifecycleListener` reports every entity death to the service, which
ignores untracked UUIDs. It does not filter by killer. For an owned entity removed
for a nondeath cause, the listener stops its session unless it is already
`STOPPING`. This prevents an unexpected disappearance from blocking the next wave.

`PlayerDataUnloader` handles the domain `PlayerLeftEvent` through the coordinated
player-data save path. That path stops the exact departing login and awaits its
result application before saving and unloading caches. The Bukkit listener also
stops sessions on `PlayerDeathEvent`. Cleanup stays asynchronous and can continue
after the player leaves; result processing does not wait for entity removal.
See [Outcome lifecycle](outcome-lifecycle.md) for login-generation guards.

Spring calls `EncounterSessionService.close()` when the context closes. It rejects further
starts and stops every reserved session, including pending wave delays. It does
not block a region thread while waiting for platform removal. The spawner removes
an entity immediately if the caller owns its region; otherwise it uses the entity
scheduler. Disable-time limitations are described in
[Testing and limitations](testing-and-limitations.md).

## Encounter target policy

`EncounterTargetListener` handles `EntityTargetLivingEntityEvent` at `HIGHEST`
priority and respects events already cancelled by other plugins. Ordinary mobs
without the plugin's session tag are unaffected.

The listener resolves the tagged encounter ID and exact session UUID against the
current reservation. This uses metadata rather than only the reverse entity index:
an initial target event can occur inside the spawn callback before core ownership
has been recorded. Missing, replaced or stopping sessions cause the target to be
cleared.

A nonnull target change is redirected to the assigned player only when that player
is online, alive, in the same world and owned by the event's current Folia region.
Player world/liveness reads happen only after the ownership check. Otherwise the
target is cleared, avoiding foreign-region access and attacks on another entity.

Null targets are allowed for valid active sessions so normal target loss and player
death are not turned into forced pursuit. This listener filters actual target
changes; it does not run a repeating task to force an out-of-range player as a
permanent target. Other plugins can still affect event results according to event
ordering.

Collision rules, third-party damage, projectiles and area damage are separate
policies. Hiding an entity and restricting its target do not provide complete
combat isolation.

## Bossbar lifecycle

`EncounterBossBarController` subscribes to reservation lifecycle events and stores
views by session UUID. `RESERVED` schedules creation on the original player's
scheduler. Before showing, it looks up the authoritative reservation and checks
the UUID, rejecting a release or replacement that happened while work was queued.

The bar refreshes every five player-scheduler ticks. Its content is derived from
the current snapshot:

| Condition | Text / color | Progress |
| --- | --- | --- |
| `STOPPING` | Cleanup / white | Zero |
| `WAITING` or positive remaining delay | Next wave countdown / blue | Remaining delay divided by configured delay |
| `STARTING` after delay | Preparing enemies / yellow | Full |
| `RUNNING` | Wave number and remaining enemies / red | Tracked count divided by configured count |

Progress is clamped to `[0, 1]`. `RELEASED` hides the exact session's view on its
player scheduler. Periodic reads also cancel and hide a missing or replaced
reservation, providing a fallback for stale event delivery.

Player quit removes that player's views. A retired refresh callback removes the
Java view entry without performing player operations. Controller destruction
unregisters its `@Subscribe` handlers, then cancels refresh tasks and attempts
scheduled hiding.
This presentation cleanup does not itself stop or remove encounter enemies.
