# Delivery Objective Flow

A `DeliveryObjective` defines a required material, amount, and recipient NPC.
The NPC quest menu asks the delivery service to process active delivery objectives
assigned to the NPC (shift-click "Deliver", offered only while the player carries
matching items, see `DeliveryReadinessQuery`). The service validates quest status and objective ownership,
then records only items that were successfully removed.

```text
NPC menu click
    │
    ▼
NpcQuestMenu → NpcQuestMenuService (questui.bukkit.menu.npc)
    │ QuestDeliveryUseCase.deliver(player, npcId, quest, objective)
    ▼
QuestDeliveryService
    ├─ verify quest is active (QuestStatusQuery; progress exists only while active)
    ├─ verify objective is a DeliveryObjective for this NPC
    ├─ calculate remaining = required - current progress
    ├─ remove min(remaining, inventory count) using PlayerItemGateway
    └─ add removed amount through QuestProgressRecorder.addDeliveryProgress
          ├─ mark player data dirty
          ├─ publish progress / milestone events
          └─ when all objectives are complete: quest moves to READY, then QuestReadyEvent
```

## Inventory boundary

`PlayerItemGateway` hides the Paper inventory API from quest and progress
services. Its removal contract is all-or-nothing: `REMOVED` means the requested
amount was removed; a failed removal leaves the inventory unchanged. Progress
is updated only after that result.

The Bukkit implementation matches material types in the player's storage
inventory. It does not compare item metadata or custom item identity. Delivery
definitions therefore currently name a Bukkit material, for example
`oak_log`, rather than an arbitrary custom item.

## Partial delivery

The service computes the remaining amount from the progress held by the quest log. If an
objective requires 16 items and the player has 4, the gateway removes and the
progress service records 4. On the next interaction, only 12 can be removed.
The objective counter is capped at its required amount, so surplus inventory is
not consumed.

Delivery progress uses the ordinary quest objective counter. It consequently
shares dirty tracking, autosave and logout persistence, milestones, and ready
events with other objectives. There is no second delivery-specific persistence
format.

## Thread and consistency assumptions

The interaction is initiated from a Bukkit inventory callback and is expected
to run on the main thread. Under that assumption, counting inventory, removing
items, and updating the in-memory progress tracker form one uninterrupted
operation with respect to other gameplay callbacks.

Inventory mutation and cache mutation are not a database transaction. The
service checks that the quest is active, which is when its progress exists, before
removing items, and the gateway guarantees exact removal. Unexpected failures
after removal would still require compensation or a transactional inventory
design to recover automatically.

Delivery coordination and its service contract live in `delivery.application.service`.
The `delivery.application.port.outbound.PlayerItemGateway` provides neutral inventory access;
`delivery.bukkit.adapter.BukkitPlayerItemGateway` owns the platform operations.
