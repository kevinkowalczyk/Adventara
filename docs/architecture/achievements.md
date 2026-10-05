# Achievements

Achievement identity is a stable YAML string key. Category, rank, presentation,
requirement type and threshold are independent of that identity. Definitions
and registry views are immutable and deterministic. Startup validates duplicate
keys, targets, prerequisite references and cycles; providers can additionally
validate references against their canonical definition source.

## Progress and unlocks

Providers read quest/campaign statuses, synchronized skill levels and distinct
structure discoveries. Those sources remain authoritative and are not copied
into persistent achievement counters. Eligible block breaks and attributed kills
use cumulative statistics keyed by requirement type and target. Several
achievement thresholds share one statistic; an aggregate "*" statistic is updated
alongside a concrete action target.

The cache has 64 coordination monitors. Every operation on one player's mutable
achievement state, including snapshotting, replacement, first unlock and removal,
uses the same monitor. Other players can progress independently, apart from
brief contention when they select the same monitor. No event bus serialization
or universal Minecraft main thread is assumed.

Events select definitions through a type/target index. Evaluation reads each
measurement once per cascade. An eligible first transition records the UTC
instant, marks the common player dirty version and emits AchievementUnlockedEvent.
Dependent achievements are reconsidered in that cascade. Later reads, GUI opens,
repeated evaluation and restoring existing unlocks do not emit another unlock.
Historical unlocks remain valid when source progress decreases or definitions
change.

## Coordinated persistence

AchievementPersistenceService participates in the existing
PlayerDataPersistenceService lifecycle. Prepared loads query the database on
the existing player-data executor and defer cache publication until the shared
session-generation check succeeds. All player-data parts must load successfully
before they are published. Post-load database preparation runs outside the session
guard so a join or leave cannot wait for database work. The short in-memory
achievement reconciliation uses the coordinator's current-session guard, without
depending on an online player scheduler.

Inputs received before reconciliation are buffered in arrival order. Cumulative
actions apply on top of the loaded counters. Immutable source facts from this
unfinished load merge with canonical identities to avoid losing an observed
completion to an older snapshot or counting overlap twice. These temporary facts
are not a second persisted source. Failed initial loads keep pending inputs for
a later successful load and expose a failure state to the menu.

Autosave, leave and shutdown use the common dirty-version and retry contract.
Immutable achievement snapshots contain unlocks and cumulative statistics.
Migration V9 stores UTC instants as ISO-8601 strings and uniquely keys each unlock
by player and achievement ID. Transactional saves preserve first timestamps,
upsert monotonic counters, and retain historical IDs without a current definition.

## Player presentation

AchievementGui is a per-opening InventoryHolder and PaginatedMenu. It renders
immutable AchievementOverview data and owns only its inventory, item factory and
navigation state. It has no service, EventBus or scheduler dependency. Filtering
and page selection use the shared Pagination implementation.

AchievementMenuController obtains display snapshots and coordinates opening,
updates and loading refreshes through PlatformTaskScheduler.executeForPlayer.
Click cancellation is immediate; navigation executes on a subsequent player tick.
Close operations compare the exact holder identity, and pending updates cannot
mutate replacement menus. Progress and unlock signals coalesce into one scheduled
refresh per holder.

The menu reserves 45 content slots and nine navigation slots, with category and
status filters, prerequisite states, bounded pages and clamped progress bars.
Rendering uses in-memory snapshots and cannot unlock an achievement or query the
database. Loading, failed loads and empty results have distinct displays.

New unlock events enter the existing notification manager at HIGH priority.
Configured display names and ranks use safe MiniMessage placeholders; sound and
rank labels are configurable. Its existing FIFO, queue bounds, display gaps and
player scheduler apply. There is no durable notification outbox or replay of
historical unlocks.

These adapter changes do not establish Folia compatibility for unrelated plugin
features or enable folia-supported. Visual behavior and actual region ownership
still require a live Paper/Folia server check.
