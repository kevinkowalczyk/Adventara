package de.htwsaar.stl.questplugin.ability.service;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.ability.cache.AbilityCache;
import de.htwsaar.stl.questplugin.ability.database.AbilitiesDao;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.model.Ability;
import de.htwsaar.stl.questplugin.ability.model.LevelUpResult;
import de.htwsaar.stl.questplugin.ability.model.XpSource;
import de.htwsaar.stl.questplugin.ability.skills.AbilitySkillService;
import de.htwsaar.stl.questplugin.events.abilities.ExperienceGainEvent;
import de.htwsaar.stl.questplugin.events.abilities.LevelUpEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Map;

import de.htwsaar.stl.questplugin.events.abilities.ExperienceGainEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AbilityServiceImpl implements AbilityService {

    private final AbilitySkillService skillService;
    private final AbilityCache abilityCache;
    private final AbilitiesDao abilitiesDao;
    private final EventBus eventBus;

    // TODO: use doubles for Experience instead of integer.
    @Override
    public void addExperience(UUID player, int amount, AbilityType abilityType, XpSource source) {

        double multiplier = skillService.getXpMultiplier(
                abilityType,
                getLevel(player, abilityType)
        );

        if (multiplier < 1.0) {
            multiplier = 1.0;
        }

        int finalAmount = (int) Math.round(
                amount * multiplier
        );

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

        LevelUpResult result = ability.addExperience(finalAmount);

        eventBus.post(
                new ExperienceGainEvent(player, finalAmount ,abilityType, source, result)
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

    @Override
    public void saveAll() {
        abilityCache.getAllCached().forEach((player, abilityByType) ->
                abilitiesDao.saveAbilities(player, new HashSet<>(abilityByType.values())));
    }

    @Override
    public void loadPlayer(UUID player) {
        Map<AbilityType, Ability> loaded = abilitiesDao.getAbilities(player);
        abilityCache.putAll(player, loaded);
    }

    @Override
    public void removePlayerAndSave(UUID player) {
        Map<AbilityType, Ability> abilities = abilityCache.remove(player);

        if (abilities == null) {
            return;
        }

        abilitiesDao.saveAbilities(player, new  HashSet<>(abilities.values()));
        LevelUpResult result = ability.addExperience(amount);

        eventBus.post(
                new ExperienceGainEvent(player, amount ,abilityType, source, result)
        );
    }
}