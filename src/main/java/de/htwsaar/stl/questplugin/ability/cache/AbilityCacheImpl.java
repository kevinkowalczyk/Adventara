package de.htwsaar.stl.questplugin.ability.cache;

import de.htwsaar.stl.questplugin.ability.model.Ability;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
// Cache: Fähigkeit speichern, Fähigkeit suchen
public class AbilityCacheImpl implements AbilityCache {

    private final Map<UUID, Map<AbilityType, Ability>> cache = new ConcurrentHashMap<>();

    @Override
    public void saveAbility(UUID player, Ability playerAbility) {
        cache.computeIfAbsent(player, p -> new ConcurrentHashMap<>())
                .put(playerAbility.getAbilityType(), playerAbility);
    }

    @Override
    public Optional<Ability> getAbility(UUID player, AbilityType abilityType) {
        return Optional.ofNullable(cache.getOrDefault(player, Map.of()).get(abilityType));
    }
}
