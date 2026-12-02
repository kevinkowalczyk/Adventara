package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.model.DamageContext;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.strategy.DamageModifier;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Player;

/** Applies a fixed damage bonus and records neutral inputs for gameplay adapter tests. */
public final class RecordingDamageModifier implements DamageModifier {
    private final double bonus;
    private final List<Modification> modifications = new ArrayList<>();

    public RecordingDamageModifier(double bonus) {
        this.bonus = bonus;
    }

    @Override
    public boolean supports(Player player, DamageContext context) {
        return true;
    }

    @Override
    public void modify(Player player, DamageContext context) {
        double before = context.getDamage();
        context.addDamage(bonus);
        modifications.add(new Modification(
                player.getUniqueId(), context.getTarget().getUniqueId(), before, context.getDamage()));
    }

    public List<Modification> modifications() {
        return List.copyOf(modifications);
    }

    public record Modification(UUID attacker, UUID target, double before, double after) {}
}
