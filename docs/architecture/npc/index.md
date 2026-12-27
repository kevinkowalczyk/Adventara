# Static NPC presentation

Configured NPCs use an application-owned presentation port. Definitions and coordination
never expose a Bukkit entity. The adapter owns entity handles, spawning, persistent-data
markers and region scheduling. This feature covers static villagers; movement, per-player
visibility and client-side NPCs remain separate features.

## Responsibilities and packages

| Package / type | Responsibility |
|---|---|
| `npc.domain.model.NpcId` | NPC identifier value object; other features refer to NPCs only through it |
| `npc.domain.model.NpcDefinition` | Immutable record of identity (`NpcId`), display name, dialogue IDs and position |
| `npc.application.port.outbound.NpcDefinitionSource` | Outgoing catalogue indexed by `NpcId` and chunk, implemented by `InMemoryNpcDefinitionSource` |
| `npc.application.port.inbound.NpcCatalogQuery` | Read-only catalogue for campaign, dialogue and quest, including `find(NpcId)` and `displayNameOf(NpcId)` (blank or unknown name falls back to the raw ID) |
| `npc.application.model.NpcPresentation` | Immutable identity, display name and position snapshot |
| `npc.application.port.outbound.NpcPresentationPort` | Ensure/remove contract with actual asynchronous outcomes, plus `stopAccepting` for shutdown |
| `npc.application.service.NpcPresentationService` | Chunk-level definition selection, per-ID request ordering and the shutdown order (`NpcPresentationUseCase`) |
| `npc.infrastructure.definition` | `npcs.yml` loading: raw `NpcEntryConfig`/`NpcFileConfig`, parser, `NpcValidator`, `NpcDefinitionMapper`, loader |
| `npc.bukkit.adapter.BukkitNpcPresentationAdapter` | Live entity association and owner-context operations |
| `npc.bukkit.listener.NpcSpawner` | Startup and incoming chunk lifecycle binding |

The NPC quest menu itself (`NpcQuestMenus`, `NpcQuestMenu`, `NpcQuestMenuService`) is quest presentation
on the shared menu kit and lives in `questui.bukkit.menu.npc`. Clicks on an NPC are handled by
`dialogue.bukkit.listener.NpcListener`, which starts a dialogue or opens this menu. A locked quest whose remaining requirement is
talking to this NPC is unlocked and accepted with one click. `NpcBoundaryRulesTest` and `FeatureBoundaryRulesTest` guard these boundaries.

### Loading and validation

`NpcValidator` reports every entry without id or world, every duplicate id and every blank dialogue id
[together](../definition-loading.md#validation), and startup fails. `NpcDefinitionMapper` then turns the
valid file into definitions. A missing or empty file means
[no NPCs](../definition-loading.md#optional-sources). These
checks run on the raw `NpcEntryConfig` strings; only valid ids are converted with `NpcId.of`, so a
blank id is reported as a configuration error instead of an `IllegalArgumentException`. The loader
keeps the cause of read failures.

## Startup and chunk lifecycle

`Adventara.onEnable` registers listeners before calling `NpcSpawner.initialize`.
Without configured NPCs the spawner ignores all chunks.
Initialization observes currently loaded chunks; subsequent chunk-load events use the
same service entry point. No NPC request forces an unloaded chunk to load.

The service copies definition data into presentation snapshots before calling the port. For each identity,
creation and removal are ordered without blocking a caller. Adjacent equivalent pending
requests share an operation. In particular, load → unload → load preserves creation →
removal → creation instead of incorrectly coalescing the final creation with the first.
Different identities may progress independently.

The application queue defines lifecycle ordering. The adapter has a separate per-ID
guard because its public port contract also permits concurrent direct callers; it protects
the technical association during asynchronous spawning, rather than choosing desired state.
The adapter also protects its per-ID technical association. It adopts a marked villager
already in the chunk rather than creating a duplicate. New and adopted villagers retain
the configured name, yaw, invulnerability and disabled AI. Runtime presentations are
nonpersistent; interaction continues to use `NpcKeys.npcId` and the stable definition ID.
The persistent-data marker stores the raw string; `BukkitNpcPresentationAdapter` keeps its entity
associations keyed by that string and `NpcListener` converts a non-blank marker with `NpcId.of`.

## Execution context and results

Callers may invoke the service and port from any thread. The adapter alone dispatches
creation to the location's region and removal to the entity owner. When the current
context already owns the target, the operation can finish immediately. Live validity
checks are likewise owner-context operations.

`CompletionStage` completion means that work has actually finished, not merely that a
scheduler accepted it. Results distinguish `CREATED`, `ALREADY_PRESENT`, `REMOVED`,
`ALREADY_ABSENT`, `WORLD_UNAVAILABLE` and `FAILED`. The service aggregates immutable,
ID-sorted results, converts exceptional or malformed port results to failures, and does
not automatically retry. A later chunk initialization can retry a failed creation.
Failed removal retains the adapter handle so a subsequent removal can retry safely.
A cleanup handle retained after failed configuration or rollback is not a successful
presentation: further creation requests report failure until it has been cleaned up.

## Shutdown constraints

`NpcSpawner.destroy` only requests service shutdown. The service first calls
`NpcPresentationPort.stopAccepting`, which closes the adapter to new creation requests and settles
queued work that has not begun, and then orders removal after any in-flight operation. Completion is observed and failures logged; shutdown never waits
for region ticks with a blocking `join`.

Paper marks the plugin disabled before calling `onDisable`. New cross-region scheduler
submissions may therefore be unavailable. Removal on the current entity owner can finish,
but cross-region removal during hot-disable is best effort and may return `FAILED` with
the cleanup handle retained. This implementation does not guarantee immediate cleanup
of every live entity on Folia hot-disable. Normal chunk-unload cleanup runs while enabled.
Nonpersistent runtime entities prevent future chunk saves from retaining them; previously
saved legacy NPCs require their chunk to be loaded and saved for that change to take effect.

## Verification

Application tests use controllable in-memory repositories and presentation ports, without
Bukkit mocks. They cover repeated initialization, ordering across load/unload/reload,
creation failure and retry, removal and shutdown, and explicit port failures. Existing
architecture checks keep the application independent of Bukkit/Paper.

Live appearance, NPC interaction, chunk boundaries and Folia shutdown behavior still
require a server test. Server operators configure NPCs as before in
[the NPC guide](../../npcs/overview.md).
