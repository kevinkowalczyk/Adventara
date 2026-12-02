package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityCheckQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Deterministic ability state for Bukkit gameplay-adapter tests. */
public final class FixedAbilityCheckQuery implements AbilityCheckQuery {
    private final Map<AbilityType, AbilityValue> values = new EnumMap<>(AbilityType.class);
    private final Set<AbilityType> active = new java.util.HashSet<>();
    private boolean chanceSucceeds;

    public FixedAbilityCheckQuery chanceSucceeds(boolean value) {
        chanceSucceeds = value;
        return this;
    }

    public FixedAbilityCheckQuery value(AbilityType ability, double value) {
        values.put(ability, new AbilityValue(value));
        return this;
    }

    public FixedAbilityCheckQuery active(AbilityType ability) {
        active.add(ability);
        return this;
    }

    @Override
    public boolean rollChance(UUID player, SkillType skill, AbilityType ability) {
        return chanceSucceeds;
    }

    @Override
    public Optional<AbilityValue> valueOf(UUID player, SkillType skill, AbilityType ability) {
        return Optional.ofNullable(values.get(ability));
    }

    @Override
    public boolean isActive(UUID player, AbilityType ability) {
        return active.contains(ability);
    }
}
