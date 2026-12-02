package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity;

import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.model.DamageContext;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.strategy.DamageEffect;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.strategy.DamageModifier;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class EntityDamageHandlerRegistry {

    private final List<DamageModifier> modifiers;
    private final List<DamageEffect> effects;

    public DamageContext calculate(Player attacker, Entity target, double baseDamage) {
        DamageContext context =
                new DamageContext(attacker, target, baseDamage);

        modifiers.stream()
                .filter(modifier -> modifier.supports(attacker, context))
                .forEach(modifier -> modifier.modify(attacker, context));

        return context;
    }

    public void applyEffects(Player player, DamageContext context) {
        effects.stream()
                .filter(effect -> effect.supports(player, context))
                .forEach(effect -> effect.apply(player, context));
    }
}