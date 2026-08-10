package de.htwsaar.stl.questplugin.minecraft.ability.skills;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.skills.AbilitySkillRegistry;
import de.htwsaar.stl.questplugin.ability.skills.model.SkillType;
import de.htwsaar.stl.questplugin.events.abilities.LevelUpEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SkillApplier {

    private final static double HEALTH_BASE_VALUE = 20.0d;
    private final static double ATTACK_DAMAGE_BASE_VALUE = 1.0d;

    private final EventBus eventBus;
    private final AbilitySkillRegistry skillRegistry;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @Subscribe
    private void onLevelUp(LevelUpEvent event) {
        Player player = Bukkit.getPlayer(event.getPlayer());

        if (player == null) {
            return;
        }

        switch (event.getAbilityType()) {
            case COMBAT -> updateCombatSkills(player, event.getNewLevel());
        }
    }

    private void updateCombatSkills(Player player, int level) {
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);

        skillRegistry.highestApplicableSkill(AbilityType.COMBAT, SkillType.MAX_HEALTH, level).ifPresent(value ->
                maxHealth.setBaseValue(HEALTH_BASE_VALUE * value.value())
        );

        AttributeInstance attackDamage = player.getAttribute(Attribute.ATTACK_DAMAGE);

        skillRegistry.highestApplicableSkill(AbilityType.COMBAT, SkillType.ATTACK_DAMAGE, level).ifPresent(value ->
                attackDamage.setBaseValue(ATTACK_DAMAGE_BASE_VALUE * value.value())
        );
    }
}