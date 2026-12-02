/**
 * Paper and Folia adapters for NPC presentation ports.
 *
 * <p>Live Bukkit entities are accessed only from their owning region. Runtime NPCs use persistent
 * data markers for recovery and are excluded from future entity saves; adopting a marked legacy NPC
 * does not remove an entity already written to a world save.
 */
package io.github.kevinkowalczyk.adventara.npc.bukkit.adapter;
