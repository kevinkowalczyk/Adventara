package de.htwsaar.stl.questplugin.minecraft.skills.skills;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.skills.model.SkillType;
import de.htwsaar.stl.questplugin.skills.abilities.AbilityRegistry;
import de.htwsaar.stl.questplugin.events.abilities.LevelUpEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AbilityApplier {

    private final AbilityRegistry skillRegistry;
    private final AbilityEffectRegistry effectRegistry;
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

        SkillType ability = event.getSkillType();
        int level = event.getNewLevel();

        skillRegistry.skillTypesFor(ability)
                .forEach(skillType ->
                    skillRegistry.highestApplicableAbility(ability, skillType, level)
                            .ifPresent(skill -> {
                                effectRegistry.getEffect(skillType)
                                        .ifPresent(effect -> {
                                            effect.apply(player, skill);
                                        });
                            })
                );
    }
}