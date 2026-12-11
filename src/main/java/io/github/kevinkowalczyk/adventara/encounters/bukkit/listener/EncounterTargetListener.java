package io.github.kevinkowalczyk.adventara.encounters.bukkit.listener;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionQuery;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSessionState;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Component;

/** Restricts encounter mobs' target changes to the player assigned to their current session. */
@Component
public class EncounterTargetListener implements Listener {
    private final EncounterSessionQuery encounters;
    private final NamespacedKey sessionKey;
    private final NamespacedKey encounterKey;

    public EncounterTargetListener(JavaPlugin plugin, EncounterSessionQuery encounters) {
        this.encounters = encounters;
        sessionKey = new NamespacedKey(plugin, "encounter_session");
        encounterKey = new NamespacedKey(plugin, "encounter_id");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTargetChanged(EntityTargetLivingEntityEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) {
            return;
        }
        var data = mob.getPersistentDataContainer();
        String sessionId = data.get(sessionKey, PersistentDataType.STRING);
        if (sessionId == null) {
            return;
        }
        String storedEncounterId = data.get(encounterKey, PersistentDataType.STRING);
        EncounterSession session = storedEncounterId == null || storedEncounterId.isBlank()
                ? null
                : encounters.findSession(EncounterId.of(storedEncounterId)).filter(current -> current.id().toString().equals(sessionId)).orElse(null);

        if (session == null || session.state() == EncounterSessionState.STOPPING) {
            event.setTarget(null);
            return;
        }
        // Let the AI forget a target, including when that player dies or leaves its range.
        if (event.getTarget() == null) {
            return;
        }
        event.setTarget(availableOwner(mob, session));
    }

    /** Reads player state only when the mob's event context also owns that player on Folia. */
    private Player availableOwner(Mob mob, EncounterSession session) {
        Player player = Bukkit.getPlayer(session.playerId());
        if (player == null || !Bukkit.isOwnedByCurrentRegion(player)) {
            return null;
        }
        return player.isOnline() && !player.isDead() && player.getWorld().equals(mob.getWorld())
                ? player : null;
    }
}
