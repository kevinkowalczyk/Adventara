package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.DamageFeedbackService;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.model.DamageContext;
import org.bukkit.plugin.java.JavaPlugin;

/** Suppresses the separate text-display effect when testing gameplay listener wiring. */
public final class QuietDamageFeedbackService extends DamageFeedbackService {
    public QuietDamageFeedbackService(JavaPlugin plugin) {
        super(plugin);
    }

    @Override
    public void damage(DamageContext context) {
        // This adapter fake isolates event routing from the skill feedback presentation.
    }
}
