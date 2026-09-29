package de.htwsaar.stl.adventara.skills.bukkit.passive;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.AbilityRegistry;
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

        SkillType skill = event.getSkillType();
        int level = event.getNewLevel();

        skillRegistry.abilityTypesFor(skill)
                .forEach(abilityType ->
                    skillRegistry.highestApplicableAbility(skill, abilityType, level)
                            .ifPresent(abilityValue -> {
                                effectRegistry.getEffect(abilityType)
                                        .ifPresent(effect -> {
                                            effect.apply(player, abilityValue);
                                        });
                            })
                );
    }
}