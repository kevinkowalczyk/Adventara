package de.htwsaar.stl.questplugin.ability.service;

import de.htwsaar.stl.questplugin.ability.model.Ability;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.model.XpSource;

import java.util.List;
import java.util.UUID;

public interface AbilityService {

    void addExperience(UUID player, int amount, AbilityType abilityType, XpSource source);

    int getLevel(UUID player, AbilityType abilityType);

    void changeLevel(UUID player, AbilityType abilityType, int level);

    List<Ability> getAbilities(UUID player);

    /**
     * Saves all abilities.
     *
     */
    void saveAll();

    void loadPlayer(UUID player);

    void removePlayerAndSave(UUID player);
}
