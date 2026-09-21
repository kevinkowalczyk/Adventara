# Exploration Discovery and Event Flow

> Part of the [Exploration System](README.md). See also:
> [minecraft-integration.md](minecraft-integration.md),
> [persistence.md](persistence.md), and the
> [Progress System](../progress/README.md).

## 1. Responsibility

The discovery layer converts a spatial encounter into durable player state and
a domain event.

Its central components are:

| Component                  | Responsibility                                            |
|----------------------------|-----------------------------------------------------------|
| `ExplorationService`       | Application-facing discovery operation                    |
| `PlayerDiscoveryCache`     | Runtime source of truth for already discovered structures |
| `StructureDiscoveredEvent` | Decoupled notification of a new discovery                 |

---

## 2. Discovery Identity and Deduplication

The surrounding cache hierarchy and `StructureDiscovery` record form this
identity:

```text
player UUID
  + world UUID
  + structure type
  + structure key
```

Every dimension matters:

* different players discover independently;
* identical coordinates in different worlds are independent;
* different structure types at the same origin are independent;
* revisiting the exact same structure is not a new discovery.

`PlayerDiscoveryCache.add(...)` uses set insertion as the atomic deduplication
operation. Its boolean result decides whether the service continues.

---

## 3. `ExplorationService.discover(...)`

The operation follows this order:

1. create a minimal `StructureDiscovery` from the runtime location;
2. add it to `PlayerDiscoveryCache`;
3. return immediately if it was already present;
4. mark the player's aggregate PlayerData dirty;
5. publish `StructureDiscoveredEvent`;
6. return `true`.

```text
StructureLocation
      │
      ▼
PlayerDiscoveryCache.add(...)
      │
      ├── false ──► no dirty mark, no event
      │
      └── true
             │
             ├── PlayerDataCache.markDirty(player)
             └── EventBus.post(StructureDiscoveredEvent)
```

The cache mutation happens before event publication. Consumers can therefore
observe a consistent state in which the event's structure is already known as
discovered.

---

## 4. Why Discoveries Are Independent of Active Quests

Exploration records a world-history fact: the player has encountered this
specific generated structure.

The service does not query quest status before recording it. Consequently:

* a structure discovered without an active matching quest is still remembered;
* accepting a quest later does not make the old structure new again;
* the player must find another undiscovered structure to gain new discovery
  progress.

This design prevents farming one location by repeatedly activating quests and
keeps Exploration reusable by achievements, statistics, or future gameplay
systems.

### Advantages

* stable and unsurprising definition of "discovered",
* no dependency from Exploration to quest lifecycle/status,
* one event at most per structure identity,
* reusable permanent player history.

### Disadvantages

* discoveries are not applied retroactively when a quest is activated later;
* quest authors must phrase objectives as "discover a new structure", not
  merely "visit a structure".

A future `VISIT_VILLAGE` mechanic should be modeled as a separate event or
objective semantic. It should not weaken discovery deduplication.

---

## 5. `StructureDiscoveredEvent`

The event contains only framework-independent values:

* player UUID,
* world UUID,
* `StructureType`,
* compact structure key.

It implements `PlayerEvent` and `DebuggableEvent`, allowing shared event
infrastructure and player-scoped debugging without introducing Bukkit types.

EventBus dispatch is synchronous: listeners run on the posting thread.

---

## 6. Quest Progress Integration

Quest Progress consumes the event through
`ExplorationQuestProgressListener`, which lives outside the Exploration
package.

```text
StructureDiscoveredEvent
        │
        ▼
ExplorationMapper
        │
        ├── StructureType.ANCIENT_CITY
        │       └── QuestTargetType.ANCIENT_CITY
        │
        └── StructureType.VILLAGE
                └── QuestTargetType.VILLAGE
        │
        ▼
QuestProgressService.handleProgress(player, target)
```

This adapter is deliberately owned by Progress because it translates an
Exploration event into Quest semantics. Exploration itself does not depend on
`QuestProgressService`, quest status, or quest definitions.

Only quests with an existing active progress tracker can change. Posting a
discovery event does not create or activate a quest.

---

## 7. Event Delivery Semantics

The system provides **at-most-once publication per loaded discovery state** and
durable deduplication after successful persistence.

It is not a transactional event system:

* the cache is changed before the asynchronous persistence boundary;
* a process crash before autosave/logout can lose the most recent discovery;
* after such a loss, entering the structure again may publish the event again;
* EventBus delivery is in-process and has no durable event log.

These trade-offs match the rest of PlayerData: gameplay remains free of direct
database writes, while autosave and logout provide normal durability.

