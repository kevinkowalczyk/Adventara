package de.htwsaar.stl.questplugin.ability.cache;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.model.Ability;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface AbilityCache {

    void saveAbility(UUID player, Ability playerAbility);

    void putAll(UUID player, Map<AbilityType, Ability> abilities);

    //sucht eine bestimmte Fähigkeit eines Spielers,
    //Fähigkeit kann vorhanden sein oder noch nicht existieren
    Optional<Ability> getAbility(UUID player, AbilityType abilityType);

    Map<UUID, Map<AbilityType, Ability>> getAllCached();

    Map<AbilityType, Ability> remove(UUID player);
}
