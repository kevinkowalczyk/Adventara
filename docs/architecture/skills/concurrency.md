# Skill Progress Concurrency

> Part of the [Skill Progress System](README.md). See also: [core.md](core.md), [persistence.md](persistence.md).

## 1. Execution Contexts

| Operation                                                                                   | Execution context    | Notes                                                                           |
|---------------------------------------------------------------------------------------------|----------------------|---------------------------------------------------------------------------------|
| Gameplay XP mutation (`SkillProgressionService.addExperience` → `Skill.addExperience(...)`) | Bukkit main thread   | Synchronous, in-place mutation of the cached `Skill` object                     |
| Join-time load (`SkillsCacheLoader`)                                                        | `skillExecutor`      | Async; loads skill state and populates the cache                                |
| Leave-time save/unload (`SkillsUnloader`)                                                   | `skillExecutor`      | Async; persists and removes the player's cached skill state                     |
| Autosave (`SkillPersistenceService.saveAll()`)                                              | Own scheduler thread | Periodic batch persistence; currently reads live `Skill` objects from the cache |
| `AdminSkillService.setLevel`                                                                | Bukkit main thread   | Mutates the cached `Skill` in place                                             |
| `AdminSkillService.getSkills`                                                               | Bukkit main thread   | Reads the cached skills and returns them to the caller                          |

The normal live skill state is therefore owned by the Bukkit main thread. Persistence is the primary execution-context boundary: asynchronous persistence currently reads the live cached `Skill` objects directly.

---

## 2. Join Race

Join-time loading is asynchronous because `SkillsCacheLoader` performs its work on `skillExecutor`. This creates a window after a player joins in which gameplay events may be processed on the Bukkit main thread before the player's skill state has finished loading.

For example:

1. The player joins.
2. `SkillsCacheLoader` starts loading the player's skills asynchronously.
3. The player performs a gameplay action before the load completes.
4. `SkillProgressionService` attempts to update the player's cached skill state.
5. The cache may not contain the player's skills yet.

The shared player-data lifecycle now prepares database results off-thread and applies them only when the corresponding login-session generation is still current. Per-player operation queues also order load, autosave, and unload work; see the [Progress concurrency documentation](../progress/concurrency.md#login-and-logout-ordering) for the shared coordination model.

This should be addressed separately from the autosave concurrency issue.

---

## 3. In-Place Mutation vs. Autosave

`Skill.addExperience(...)`, invoked through `SkillProgressionService`, mutates the cached `Skill` object in place on the Bukkit main thread. `AdminSkillService.setLevel` follows the same pattern for administrative level changes.

Autosave runs on a separate scheduler thread and currently reads the same live `Skill` objects for persistence.

This creates a cross-thread visibility and consistency problem: the autosave thread can read the live object while the Bukkit main thread is mutating it. In particular, related fields may not be observed as one consistent state without an explicit synchronization boundary.

`ConcurrentHashMap` or another concurrent map around the cache does not by itself solve this problem. The map protects access to the map structure; it does not make mutations to an object already stored inside the map atomic or provide a consistent snapshot of that object's complete state.

For example, a `Skill` may conceptually contain several related values:

```
abilityLevel = 5
experience   = 900
```

The main thread may update these values as part of one logical operation while the autosave thread reads them independently. Persistence should instead receive a consistent representation of the state at a defined point in time.

---

## 4. Known Concurrency Risks

* **In-place mutation vs. autosave** — confirmed. Gameplay and administrative operations mutate cached `Skill` objects on the Bukkit main thread while autosave reads those same objects from a separate scheduler thread.
* **Join-time race** — confirmed as a lifecycle/concurrency boundary. Gameplay can occur before asynchronous skill loading has completed.
* **Possible loss of recent in-memory updates** — if autosave or leave-time persistence does not occur before the process terminates, recent changes that only exist in memory may be lost.

The concurrency issues above are architectural constraints identified from the current implementation. They should not be interpreted as evidence that every execution will produce incorrect data; the issue is that the current architecture does not provide the guarantees required for cross-thread reads of mutable live state.

---

## 5. Recommended Fixes

### 5.1 Thread-safe state and immutable snapshots for persistence

The recommended solution for the in-place mutation/autosave issue is to make the mutable `Skill` state explicitly thread-safe and expose immutable snapshots for persistence.

The current problem is not solved by synchronizing `snapshot()` alone. A synchronized snapshot could still run concurrently with an unsynchronized mutation such as `addExperience()` or `setLevel()`. The mutation methods and the snapshot operation therefore need to use the same synchronization mechanism.

Conceptually:

```java
public synchronized void addExperience(...) {
    // mutate skill state
}

public synchronized void setLevel(...) {
    // mutate skill state
}

public synchronized SkillSnapshot snapshot() {
    return new SkillSnapshot(
            // immutable copies of all persistent state
    );
}
```

All methods that read or mutate state participating in the snapshot must use the same synchronization boundary.

For a single `Skill` instance, this means that only one synchronized operation can execute at a time. 
If the Bukkit main thread is currently mutating the skill, an asynchronous persistence thread requesting a snapshot
waits until that mutation has completed. Conversely, a mutation waits while a snapshot is being created.

### 5.2 Join-time loading

The join-time race should be addressed independently of persistence synchronization.

A suitable solution is to explicitly distinguish between a player whose skill state is **not loaded yet** and a player whose skill state is **loaded but empty**.

Gameplay events occurring while the state is loading should not be interpreted as evidence that the player has no skill state. Depending on the required gameplay semantics, these events can either be temporarily queued and replayed after loading or be rejected until loading has completed.

This is structurally similar to the corresponding Progress lifecycle issue.
