# Persistence and Player-Data Lifecycle

> Part of the [Skills System documentation](index.md). See [concurrency.md](concurrency.md) for snapshot guarantees.

## Database schema

The `skills` table stores one row per player and skill type:

| Column               | Meaning                                                                      |
|----------------------|------------------------------------------------------------------------------|
| `player_id`          | Numeric foreign key to `players.id`                                          |
| `skill_type`         | `SkillType` enum name                                                        |
| `current_level`      | Current level                                                                |
| `current_experience` | Hundredths of an XP toward the next level, stored as a 64-bit SQLite integer |

The primary key is `(player_id, skill_type)`, and player deletion cascades to skill rows.

New writes use `long` values; SQLite's `INTEGER` storage supports 64-bit integers. Existing development databases created with whole-XP balances must be reset before using this representation.

## DAO layers

`SkillsDaoJooqImpl` is synchronous and owns database mapping. Unknown-player reads return empty results. `saveSkills` batch-upserts immutable `SkillSnapshot` values and creates the numeric player row only when there is state to save.
`SkillPersistenceService.savePlayer` runs that batch in one `DatabaseTransactions` transaction, so a batch that fails
midway stores none of the player's skills.

`AsyncSkillsDaoImpl` is a general asynchronous adapter around the same DAO. It copies snapshot collections before scheduling writes so callers cannot structurally modify the input while work is pending.

The shared player-data lifecycle uses `SkillPersistenceService` directly with `SkillsDao` and the shared database worker; it does not need to compose futures through `AsyncSkillsDao`.

## Cache and snapshots

`SkillCache` (implementing the `SkillStore` port used by the use cases) stores:

```text
UUID -> SkillType -> mutable Skill
```

- `saveSkill` inserts a gameplay-created skill and marks the player dirty;
- `putAll` replaces loaded state without marking dirty;
- `markDirty` delegates in-place mutations to the aggregate `PlayerDataCache`;
- `remove` unloads one player.

The cache's outer snapshot is shallow because `Skill` is a mutable aggregate. Persistence never writes those objects directly: it calls synchronized `Skill.snapshot()` for each entity before DAO access.

## Login

`prepareLoad` reads all skill rows on the shared `DatabaseWorker` and returns a deferred cache replacement. `PlayerLoadCoordinator` applies it only if the corresponding login-session generation is still current.

This prevents a slow result from an earlier login overwriting a newer session. A player with no rows receives an empty cached skill map; individual skills are then created lazily on first XP gain.

## Autosave and logout

XP changes mark aggregate player data dirty. The shared autosave queues one save per dirty player, and the skill adapter contributes immutable snapshots.

The coordinator clears only the dirty version captured before saving. If XP changes while a save is running, the newer version remains dirty. Failures also retain dirty state for retry.

Logout serializes save-before-remove with existing work. Cache removal occurs only after a successful save and only if the exact session remains inactive. A rejoin invalidates the previous unload request.

## Shutdown behavior

`saveAll` attempts every cached player and throws one aggregate exception after collecting failures. Plugin shutdown isolates feature-level failures, so a skill failure does not prevent status, progress, campaign, or exploration save attempts.

## Trade-off

Frequent XP mutations remain cache-only, which protects the main server tick from database work. Progress since the last successful persistence boundary can still be lost in an abrupt process failure.
