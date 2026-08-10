package de.htwsaar.stl.questplugin.ability.service;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.ability.cache.AbilityCache;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.model.Ability;
import de.htwsaar.stl.questplugin.ability.model.LevelUpResult;
import de.htwsaar.stl.questplugin.ability.model.XpSource;
import de.htwsaar.stl.questplugin.events.abilities.ExperienceGainEvent;
import de.htwsaar.stl.questplugin.events.abilities.LevelUpEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AbilityServiceImpl implements AbilityService {

    private final AbilityCache abilityCache;
    private final EventBus eventBus;

    @Override
    public void addExperience(UUID player, int amount, AbilityType abilityType, XpSource source) {

        // vorhandenes Ability Objekt holen und Erfahrung hinzufügen
        Ability ability = abilityCache.getAbility(player, abilityType)
                .orElseGet(() -> {
                    Ability newAbility = new Ability(abilityType);
                    abilityCache.saveAbility(player, newAbility);
                    return newAbility;
                });

        LevelUpResult result = ability.addExperience(amount);

        eventBus.post(
                new ExperienceGainEvent(player, amount ,abilityType, source, result)
        );

        if (result.leveledUp()) {
            eventBus.post(new LevelUpEvent(
                    player,
                    abilityType,
                    result.newLevel() - result.levelsGained(),
                    result.newLevel())
            );
        }
    }

    @Override
    public int getLevel(UUID player, AbilityType abilityType) {
        return abilityCache.getAbility(player, abilityType)
                .orElseGet(() -> new Ability(abilityType))
                .getAbilityLevel();
    }
}