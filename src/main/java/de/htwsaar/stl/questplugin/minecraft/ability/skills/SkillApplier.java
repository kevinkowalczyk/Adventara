package de.htwsaar.stl.questplugin.minecraft.ability.skills;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.skills.AbilitySkillRegistry;
import de.htwsaar.stl.questplugin.events.abilities.LevelUpEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SkillApplier {

    private final AbilitySkillRegistry skillRegistry;
    private final SkillEffectRegistry effectRegistry;
    private final EventBus eventBus;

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

        AbilityType ability = event.getAbilityType();
        int level = event.getNewLevel();

        skillRegistry.skillTypesFor(ability)
                .forEach(skillType ->
                    skillRegistry.highestApplicableSkill(ability, skillType, level)
                            .ifPresent(skill -> {
                                effectRegistry.getEffect(skillType)
                                        .ifPresent(effect -> {
                                            effect.apply(player, skill);
                                        });
                            })
                );
    }
}