package io.github.kevinkowalczyk.adventara.skills.application.service;

import io.github.kevinkowalczyk.adventara.skills.application.model.AbilityUpgradeView;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityCatalogQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillMilestoneQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SkillMilestoneQueryService implements SkillMilestoneQuery {
    private final AbilityCatalogQuery abilities;

    @Override
    public NavigableMap<Integer, List<AbilityUpgradeView>> milestonesOf(SkillType skill) {
        NavigableMap<Integer, List<AbilityUpgradeView>> result = new TreeMap<>();
        for (var type : abilities.abilityTypesFor(skill).stream().sorted().toList()) {
            AbilityValue previous = null;
            for (var entry : abilities.levelsFor(skill, type).entrySet()) {
                if (!entry.getValue().equals(previous)) {
                    result.computeIfAbsent(entry.getKey(), ignored -> new ArrayList<>())
                            .add(new AbilityUpgradeView(type, previous, entry.getValue()));
                }
                previous = entry.getValue();
            }
        }
        result.replaceAll((level, upgrades) -> List.copyOf(upgrades));
        return Collections.unmodifiableNavigableMap(result);
    }
}
